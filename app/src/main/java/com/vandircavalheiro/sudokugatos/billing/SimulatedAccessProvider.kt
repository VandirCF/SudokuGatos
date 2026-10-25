package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loja simulada de Sem Anúncios e Premium para o modo de teste e para os testes automatizados.
 * Reproduz teste grátis, cobrança, renovação, cancelamento, carência, conta em espera, expiração e
 * reembolsos, com o estado exato (algo que o aparelho sozinho não consegue saber no Play real).
 */
@Singleton
class SimulatedAccessProvider @Inject constructor(private val timeGuard: TimeGuard) : AccessBillingProvider {
    private val _events = MutableSharedFlow<AccessEvent>(extraBufferCapacity = 16)
    override val events: Flow<AccessEvent> = _events

    /** Próximo resultado de compra: usado para simular cancelamento, pendência e erro. */
    enum class Outcome { SUCCESS, PENDING, CANCELED, ERROR }

    @Volatile
    var nextOutcome: Outcome = Outcome.SUCCESS

    /** Quem já assinou alguma vez não tem direito ao teste grátis (como no Play). */
    @Volatile
    var everSubscribed: Boolean = false
        private set

    private var noAdsToken: String? = null
    private var starterToken: String? = null
    private var noAdsAcked = false
    private var counter = 0
    private var sub: SimSub? = null
    private val acknowledged = mutableSetOf<String>()

    private class SimSub(
        val token: String,
        val plan: PremiumPlan,
        val startMillis: Long,
        val trialEndMillis: Long?,
        var state: StoreSubState = StoreSubState.ACTIVE,
        var firstChargeMillis: Long? = null,
        val cycleStarts: MutableList<Long> = mutableListOf(),
        val refunded: MutableSet<Int> = mutableSetOf()
    )

    override suspend fun products(): Map<String, AccessProduct> = mapOf(
        GameConfig.PRODUCT_NO_ADS to AccessProduct(GameConfig.PRODUCT_NO_ADS, "R$ 14,99"),
        GameConfig.PRODUCT_STARTER_PACK to AccessProduct(GameConfig.PRODUCT_STARTER_PACK, "R$ 19,99"),
        GameConfig.BASE_PLAN_MONTHLY to AccessProduct(
            GameConfig.BASE_PLAN_MONTHLY, "R$ 9,99",
            discountPriceText = if (noAdsToken != null) "R$ 7,99" else null
        ),
        GameConfig.BASE_PLAN_YEARLY to AccessProduct(
            GameConfig.BASE_PLAN_YEARLY, "R$ 69,99", trialAvailable = !everSubscribed, perMonthText = "R$ 5,83",
            discountPriceText = if (noAdsToken != null) "R$ 55,99" else null
        )
    )

    override suspend fun launchNoAds(activity: Activity) = launchNoAdsSimulated()

    override suspend fun launchStarterPack(activity: Activity) = launchStarterPackSimulated()

    override suspend fun launchSubscription(activity: Activity, plan: PremiumPlan, useNoAdsDiscount: Boolean) =
        subscribe(plan)

    /** Variantes sem Activity, usadas pelos testes e pelo menu de debug. */
    fun launchNoAdsSimulated() {
        when (nextOutcome) {
            Outcome.SUCCESS -> {
                noAdsToken = "sim-noads-${++counter}"
                noAdsAcked = false
                _events.tryEmit(AccessEvent.Changed)
            }
            Outcome.PENDING -> _events.tryEmit(AccessEvent.Pending)
            Outcome.CANCELED -> _events.tryEmit(AccessEvent.Canceled)
            Outcome.ERROR -> _events.tryEmit(AccessEvent.Failed("simulated error"))
        }
    }

    fun launchStarterPackSimulated() {
        when (nextOutcome) {
            Outcome.SUCCESS -> {
                if (starterToken == null) starterToken = "sim-starter-${++counter}"
                _events.tryEmit(AccessEvent.Changed)
            }
            Outcome.PENDING -> _events.tryEmit(AccessEvent.Pending)
            Outcome.CANCELED -> _events.tryEmit(AccessEvent.Canceled)
            Outcome.ERROR -> _events.tryEmit(AccessEvent.Failed("simulated error"))
        }
    }

    fun refundStarterPack() {
        starterToken = null
        _events.tryEmit(AccessEvent.Changed)
    }

    fun subscribe(plan: PremiumPlan) {
        when (nextOutcome) {
            Outcome.SUCCESS -> {
                val now = timeGuard.nowMillis()
                val withTrial = plan == PremiumPlan.YEARLY && !everSubscribed
                val trialEnd = if (withTrial) now + GameConfig.YEARLY_TRIAL_DAYS * DAY else null
                everSubscribed = true
                sub = SimSub(
                    token = "sim-sub-${++counter}", plan = plan, startMillis = now, trialEndMillis = trialEnd,
                    firstChargeMillis = if (withTrial) null else now
                ).also { it.cycleStarts += now }
                _events.tryEmit(AccessEvent.Changed)
            }
            Outcome.PENDING -> _events.tryEmit(AccessEvent.Pending)
            Outcome.CANCELED -> _events.tryEmit(AccessEvent.Canceled)
            Outcome.ERROR -> _events.tryEmit(AccessEvent.Failed("simulated error"))
        }
    }

    // ---- controles de cenário (debug e testes)

    /** O teste grátis termina com cobrança bem-sucedida. */
    fun endTrialPaid() = mutate { s ->
        val end = s.trialEndMillis ?: return@mutate
        s.firstChargeMillis = end
    }

    /** O teste grátis termina sem cobrança (cancelado ou cartão recusado): a assinatura acaba. */
    fun endTrialUnpaid() = mutate { s -> s.state = StoreSubState.ENDED }

    /** Uma renovação cobrada com sucesso: inicia o próximo ciclo. */
    fun renew() = mutate { s ->
        if (s.firstChargeMillis == null) s.firstChargeMillis = timeGuard.nowMillis()
        s.cycleStarts += timeGuard.nowMillis()
        if (s.state == StoreSubState.GRACE_PERIOD || s.state == StoreSubState.ON_HOLD) s.state = StoreSubState.ACTIVE
    }

    fun cancelRenewal() = mutate { s -> s.state = StoreSubState.CANCELED_ACTIVE }
    fun enterGrace() = mutate { s -> s.state = StoreSubState.GRACE_PERIOD }
    fun enterHold() = mutate { s -> s.state = StoreSubState.ON_HOLD }
    fun recover() = mutate { s -> s.state = StoreSubState.ACTIVE }

    /** O período pago terminou sem renovar (cancelou antes): a assinatura acaba. */
    fun expire() = mutate { s -> s.state = StoreSubState.ENDED }

    /** Reembolso do ciclo [cycle] (1 = a primeira cobrança); reembolso revoga a assinatura. */
    fun refundCycle(cycle: Int = 1) = mutate { s ->
        s.refunded += cycle
        if (cycle == 1 || cycle == s.cycleStarts.size) s.state = StoreSubState.ENDED
    }

    fun refundNoAds() {
        noAdsToken = null
        _events.tryEmit(AccessEvent.Changed)
    }

    fun reset() {
        sub = null
        noAdsToken = null
        starterToken = null
        noAdsAcked = false
        everSubscribed = false
        acknowledged.clear()
        nextOutcome = Outcome.SUCCESS
        _events.tryEmit(AccessEvent.Changed)
    }

    private fun mutate(block: (SimSub) -> Unit) {
        val s = sub ?: return
        block(s)
        _events.tryEmit(AccessEvent.Changed)
    }

    override suspend fun snapshot(): AccessSnapshot {
        val s = sub
        val noAds = noAdsToken?.let { NoAdsSnapshot(it, it in acknowledged) }
        val subscription = s?.let {
            val now = timeGuard.nowMillis()
            SubscriptionSnapshot(
                token = it.token, plan = it.plan, state = it.state, startMillis = it.startMillis,
                inTrial = it.trialEndMillis != null && it.firstChargeMillis == null && now < it.trialEndMillis,
                trialEndMillis = it.trialEndMillis, firstChargeMillis = it.firstChargeMillis,
                cycleCount = it.cycleStarts.size, refundedCycles = it.refunded.toSet(),
                cycleStartMillis = it.cycleStarts.toList()
            )
        }
        return AccessSnapshot(noAds, subscription, starterPack = starterToken?.let { NoAdsSnapshot(it, it in acknowledged) })
    }

    override suspend fun acknowledge(token: String): Boolean {
        acknowledged += token
        return true
    }

    override fun manageSubscriptionUrl() = "https://play.google.com/store/account/subscriptions"

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
    }
}
