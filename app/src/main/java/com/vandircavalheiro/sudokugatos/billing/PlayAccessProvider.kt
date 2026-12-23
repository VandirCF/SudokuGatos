package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import android.content.Context
import androidx.core.content.edit
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.vandircavalheiro.sudokugatos.config.GameConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Sem Anúncios (in-app não consumível) e Premium (assinatura `premium` com os base plans
 * `premium-monthly` e `premium-yearly`) no Google Play Billing.
 *
 * Convenção das ofertas na Play Console (tags de oferta): `trial` = 7 dias grátis (oferta de
 * introdução do anual) e `noads-discount` = oferta de desenvolvedor para quem tem Sem Anúncios.
 *
 * Limitação sem servidor: o Play Billing no aparelho não informa o base plan, o ciclo cobrado nem
 * reembolsos de uma assinatura. O plano e se houve teste grátis são lembrados no momento da compra;
 * o resto é inferido pelo tempo desde a compra. A verificação exata exige a Google Play Developer
 * API (assinaturas e Voided Purchases) em um servidor — ver PROGRESSO.md.
 */
@Singleton
class PlayAccessProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : AccessBillingProvider {
    private val _events = MutableSharedFlow<AccessEvent>(extraBufferCapacity = 16)
    override val events: Flow<AccessEvent> = _events

    private val prefs by lazy { context.getSharedPreferences("access_billing", Context.MODE_PRIVATE) }
    private var details: Map<String, ProductDetails> = emptyMap()
    private var pendingPlan: PremiumPlan? = null
    private var pendingTrial = false

    private val client: BillingClient by lazy {
        BillingClient.newBuilder(context)
            .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .build()
    }

    private suspend fun ensureConnected(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) {
                        continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    private suspend fun loadDetails(): Boolean {
        if (!ensureConnected()) return false
        fun query(id: String, type: String) = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(id).setProductType(type).build()
        val inapp = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(
                    listOf(
                        query(GameConfig.PRODUCT_NO_ADS, BillingClient.ProductType.INAPP),
                        query(GameConfig.PRODUCT_STARTER_PACK, BillingClient.ProductType.INAPP)
                    )
                ).build()
        )
        val subs = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(listOf(query(GameConfig.PRODUCT_PREMIUM, BillingClient.ProductType.SUBS))).build()
        )
        details = (inapp.productDetailsList.orEmpty() + subs.productDetailsList.orEmpty()).associateBy { it.productId }
        return details.isNotEmpty()
    }

    override suspend fun products(): Map<String, AccessProduct> {
        if (!loadDetails()) return emptyMap()
        val result = mutableMapOf<String, AccessProduct>()
        details[GameConfig.PRODUCT_NO_ADS]?.oneTimePurchaseOfferDetails?.let {
            result[GameConfig.PRODUCT_NO_ADS] = AccessProduct(GameConfig.PRODUCT_NO_ADS, it.formattedPrice)
        }
        details[GameConfig.PRODUCT_STARTER_PACK]?.oneTimePurchaseOfferDetails?.let {
            result[GameConfig.PRODUCT_STARTER_PACK] = AccessProduct(GameConfig.PRODUCT_STARTER_PACK, it.formattedPrice)
        }
        val premium = details[GameConfig.PRODUCT_PREMIUM]
        premium?.subscriptionOfferDetails.orEmpty().groupBy { it.basePlanId }.forEach { (basePlan, offers) ->
            val regular = offers.firstOrNull { it.offerTags.isEmpty() } ?: offers.first()
            val trial = offers.firstOrNull { "trial" in it.offerTags }
            val discount = offers.firstOrNull { "noads-discount" in it.offerTags }
            fun price(o: ProductDetails.SubscriptionOfferDetails) =
                o.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice.orEmpty()
            val yearlyMicros = regular.pricingPhases.pricingPhaseList.lastOrNull()?.priceAmountMicros ?: 0L
            val currency = regular.pricingPhases.pricingPhaseList.lastOrNull()?.priceCurrencyCode.orEmpty()
            result[basePlan] = AccessProduct(
                id = basePlan, priceText = price(regular), trialAvailable = trial != null,
                perMonthText = if (basePlan == GameConfig.BASE_PLAN_YEARLY && yearlyMicros > 0) {
                    java.text.NumberFormat.getCurrencyInstance().apply {
                        if (currency.isNotEmpty()) this.currency = java.util.Currency.getInstance(currency)
                    }.format(yearlyMicros / 12_000_000.0)
                } else null,
                // a oferta de desconto tem duas fases (desconto, depois o preço normal): o desconto é a primeira
                discountPriceText = discount?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
            )
        }
        return result
    }

    override suspend fun launchNoAds(activity: Activity) {
        if (!loadDetails()) return fail("billing unavailable")
        val product = details[GameConfig.PRODUCT_NO_ADS] ?: return fail("product not found")
        launch(
            activity,
            BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()
        )
    }

    override suspend fun launchStarterPack(activity: Activity) {
        if (!loadDetails()) return fail("billing unavailable")
        val product = details[GameConfig.PRODUCT_STARTER_PACK] ?: return fail("product not found")
        launch(
            activity,
            BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()
        )
    }

    override suspend fun launchSubscription(activity: Activity, plan: PremiumPlan, useNoAdsDiscount: Boolean) {
        if (!loadDetails()) return fail("billing unavailable")
        val product = details[GameConfig.PRODUCT_PREMIUM] ?: return fail("product not found")
        val offers = product.subscriptionOfferDetails.orEmpty().filter { it.basePlanId == plan.basePlanId }
        val offer = (if (useNoAdsDiscount) offers.firstOrNull { "noads-discount" in it.offerTags } else null)
            ?: offers.firstOrNull { "trial" in it.offerTags }
            ?: offers.firstOrNull { it.offerTags.isEmpty() }
            ?: offers.firstOrNull()
            ?: return fail("base plan not found: ${plan.basePlanId}")
        pendingPlan = plan
        pendingTrial = "trial" in offer.offerTags
        launch(
            activity,
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(product).setOfferToken(offer.offerToken).build()
        )
    }

    private fun launch(activity: Activity, params: BillingFlowParams.ProductDetailsParams) {
        val result = client.launchBillingFlow(
            activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params)).build()
        )
        if (result.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _events.tryEmit(AccessEvent.Canceled)
        } else if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            fail(result.debugMessage)
        }
    }

    private fun fail(message: String) {
        _events.tryEmit(AccessEvent.Failed(message))
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    if (GameConfig.PRODUCT_PREMIUM in purchase.products) {
                        prefs.edit {
                            putString("plan_${purchase.purchaseToken}", (pendingPlan ?: PremiumPlan.MONTHLY).name)
                            putBoolean("trial_${purchase.purchaseToken}", pendingTrial)
                        }
                    }
                }
                val anyPending = purchases.orEmpty().any { it.purchaseState == Purchase.PurchaseState.PENDING }
                _events.tryEmit(if (anyPending) AccessEvent.Pending else AccessEvent.Changed)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> _events.tryEmit(AccessEvent.Canceled)
            else -> _events.tryEmit(AccessEvent.Failed(result.debugMessage))
        }
    }

    override suspend fun snapshot(): AccessSnapshot {
        if (!ensureConnected()) return AccessSnapshot(null, null, storeAvailable = false)
        val inapp = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        val subs = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        )
        if (inapp.billingResult.responseCode != BillingClient.BillingResponseCode.OK ||
            subs.billingResult.responseCode != BillingClient.BillingResponseCode.OK
        ) {
            return AccessSnapshot(null, null, storeAvailable = false)
        }
        val noAds = inapp.purchasesList.firstOrNull {
            GameConfig.PRODUCT_NO_ADS in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }?.let { NoAdsSnapshot(it.purchaseToken, it.isAcknowledged) }
        val starter = inapp.purchasesList.firstOrNull {
            GameConfig.PRODUCT_STARTER_PACK in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }?.let { NoAdsSnapshot(it.purchaseToken, it.isAcknowledged) }
        val sub = subs.purchasesList.firstOrNull {
            GameConfig.PRODUCT_PREMIUM in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED
        }?.let(::toSubscription)
        return AccessSnapshot(noAds, sub, starterPack = starter)
    }

    /** Estimativa no aparelho: ver a limitação descrita na classe. */
    private fun toSubscription(purchase: Purchase): SubscriptionSnapshot {
        val token = purchase.purchaseToken
        val plan = prefs.getString("plan_$token", null)?.let { runCatching { PremiumPlan.valueOf(it) }.getOrNull() }
            ?: PremiumPlan.MONTHLY
        val hadTrial = prefs.getBoolean("trial_$token", false)
        val start = purchase.purchaseTime
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000
        val trialEnd = if (hadTrial) start + GameConfig.YEARLY_TRIAL_DAYS * day else null
        val inTrial = trialEnd != null && now < trialEnd
        val firstCharge = if (hadTrial) trialEnd?.takeIf { now >= it } else start
        val elapsed = now - (trialEnd ?: start).coerceAtMost(now)
        val cycles = 1 + (elapsed / (plan.periodDays * day)).toInt().coerceAtLeast(0)
        return SubscriptionSnapshot(
            token = token, plan = plan,
            state = if (purchase.isAutoRenewing) StoreSubState.ACTIVE else StoreSubState.CANCELED_ACTIVE,
            startMillis = start, inTrial = inTrial, trialEndMillis = trialEnd, firstChargeMillis = firstCharge,
            cycleCount = cycles,
            cycleStartMillis = List(cycles) { (trialEnd ?: start) + it * plan.periodDays * day }
        )
    }

    override suspend fun acknowledge(token: String): Boolean {
        if (!ensureConnected()) return false
        val result = client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build())
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun manageSubscriptionUrl() =
        "https://play.google.com/store/account/subscriptions?sku=${GameConfig.PRODUCT_PREMIUM}&package=${context.packageName}"
}
