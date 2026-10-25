package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Implementação com o Google Play Billing (consumíveis). Exige os produtos criados na Play Console. */
@Singleton
class PlayBillingProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : BillingProvider {
    private val _events = MutableSharedFlow<PurchaseEvent>(extraBufferCapacity = 16)
    override val events: Flow<PurchaseEvent> = _events

    private var details: Map<String, ProductDetails> = emptyMap()

    private val client: BillingClient by lazy {
        BillingClient.newBuilder(context)
            .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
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

    override suspend fun products(ids: List<String>): List<ProductInfo> {
        if (!ensureConnected()) return emptyList()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                ids.map {
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(it)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            ).build()
        val result = client.queryProductDetails(params)
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()
        val list = result.productDetailsList.orEmpty()
        details = details + list.associateBy { it.productId }
        return list.map {
            ProductInfo(it.productId, it.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty())
        }
    }

    override suspend fun launchPurchase(activity: Activity, productId: String) {
        if (!ensureConnected()) {
            _events.tryEmit(PurchaseEvent.Failed("billing unavailable"))
            return
        }
        if (details[productId] == null) products(listOf(productId))
        val product = details[productId]
        if (product == null) {
            _events.tryEmit(PurchaseEvent.Failed("product not found: $productId"))
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build())
            ).build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _events.tryEmit(
                if (result.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) PurchaseEvent.Canceled
                else PurchaseEvent.Failed(result.debugMessage)
            )
        }
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK ->
                purchases.orEmpty().forEach { purchase ->
                    val info = purchase.toInfo()
                    _events.tryEmit(
                        if (info.pending) PurchaseEvent.Pending(info) else PurchaseEvent.Purchased(info)
                    )
                }
            BillingClient.BillingResponseCode.USER_CANCELED -> _events.tryEmit(PurchaseEvent.Canceled)
            else -> _events.tryEmit(PurchaseEvent.Failed(result.debugMessage))
        }
    }

    override suspend fun unconsumedPurchases(): List<PurchaseInfo> {
        if (!ensureConnected()) return emptyList()
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return emptyList()
        return result.purchasesList.map { it.toInfo() }
    }

    override suspend fun consume(token: String): Boolean {
        if (!ensureConnected()) return false
        val result = client.consumePurchase(ConsumeParams.newBuilder().setPurchaseToken(token).build())
        return result.billingResult.responseCode == BillingClient.BillingResponseCode.OK
    }

    private fun Purchase.toInfo() = PurchaseInfo(
        token = purchaseToken,
        productId = products.firstOrNull().orEmpty(),
        pending = purchaseState == Purchase.PurchaseState.PENDING
    )
}
