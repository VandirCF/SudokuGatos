package com.kaajjo.libresudoku.billing

import android.app.Activity
import com.kaajjo.libresudoku.ads.AdGuard
import com.kaajjo.libresudoku.config.GameConfig
import com.kaajjo.libresudoku.core.time.TimeGuard
import com.kaajjo.libresudoku.economy.Currency
import com.kaajjo.libresudoku.economy.EconomyManager
import com.kaajjo.libresudoku.economy.EconomySource
import com.kaajjo.libresudoku.ui.theme.cats.ThemeCatalog
import com.kaajjo.libresudoku.ui.theme.cats.ThemeManager
import com.kaajjo.libresudoku.ui.theme.cats.ThemeUnlock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

enum class AccessMessageType { PENDING, CANCELED, FAILED, STORE_UNAVAILABLE, NO_ADS_ACTIVE, PREMIUM_ACTIVE, TRIAL_ACTIVE }

/**
 * Orquestra Sem Anúncios e Premium (B3 a B7): lê o estado na loja ao abrir o app, ao voltar do segundo
 * plano e após cada compra, calcula o [PremiumState], concede os ganhos Premium (épicos, bônus de
 * Sachês Dourados por ciclo) como provisórios até o 1º ciclo pago, promove a permanentes, e aplica a
 * reversão (B6) ou a expiração (B5). Tudo é idempotente: repetir [refresh] não credita nem debita de novo.
 *
 * Patinhas, figurinhas e recompensas do Álbum nunca passam por aqui: reversão e expiração só tocam
 * temas épicos, Sachês Dourados de bônus e a parcela de +25% dos Sachês.
 */
@Singleton
class AccessManager(
    private val provider: AccessBillingProvider,
    private val store: EntitlementStore,
    private val entitlement: EntitlementManager,
    private val themes: ThemeManager,
    private val economy: EconomyManager,
    private val timeGuard: TimeGuard,
    private val adGuard: AdGuard,
    private val scope: CoroutineScope
) {
    @Inject
    constructor(
        provider: AccessBillingProvider,
        store: EntitlementStore,
        entitlement: EntitlementManager,
        themes: ThemeManager,
        economy: EconomyManager,
        timeGuard: TimeGuard,
        adGuard: AdGuard
    ) : this(
        provider, store, entitlement, themes, economy, timeGuard, adGuard,
        CoroutineScope(SupervisorJob() + Dispatchers.Main)
    )

    private val mutex = Mutex()
    private var started = false

    private val _products = MutableStateFlow<Map<String, AccessProduct>>(emptyMap())
    val products: StateFlow<Map<String, AccessProduct>> = _products.asStateFlow()

    private val _messages = MutableSharedFlow<AccessMessageType>(extraBufferCapacity = 8)
    val messages: SharedFlow<AccessMessageType> = _messages.asSharedFlow()

    fun manageSubscriptionUrl() = provider.manageSubscriptionUrl()

    /** Carrega o estado salvo (para abrir offline com os anúncios certos), escuta a loja e consulta. */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            val record = store.load()
            publish(record, record.lastState)
            entitlement.setPendingMessage(record.pendingMessage)
        }
        scope.launch { provider.events.collect { handle(it) } }
        scope.launch {
            refreshProducts()
            refresh()
        }
    }

    suspend fun refreshProducts() {
        _products.value = provider.products()
    }

    fun buyNoAds(activity: Activity) {
        scope.launch {
            if (_products.value.isEmpty()) refreshProducts()
            if (_products.value.isEmpty()) {
                _messages.tryEmit(AccessMessageType.STORE_UNAVAILABLE)
                return@launch
            }
            provider.launchNoAds(activity)
        }
    }

    fun subscribe(activity: Activity, plan: PremiumPlan) {
        scope.launch {
            if (_products.value.isEmpty()) refreshProducts()
            if (_products.value.isEmpty()) {
                _messages.tryEmit(AccessMessageType.STORE_UNAVAILABLE)
                return@launch
            }
            provider.launchSubscription(activity, plan, useNoAdsDiscount = entitlement.ownsNoAds.value)
        }
    }

    /** O jogador tocou em "Entendi": a mensagem não volta. */
    fun dismissMessage() {
        scope.launch {
            mutex.withLock {
                store.save(store.load().copy(pendingMessage = null))
                entitlement.setPendingMessage(null)
            }
        }
    }

    private suspend fun handle(event: AccessEvent) {
        when (event) {
            AccessEvent.Changed -> {
                val before = entitlement.premiumState.value
                val hadNoAds = entitlement.ownsNoAds.value
                refresh()
                adGuard.markPurchase()
                when {
                    !hadNoAds && entitlement.ownsNoAds.value -> _messages.tryEmit(AccessMessageType.NO_ADS_ACTIVE)
                    before != entitlement.premiumState.value && entitlement.premiumState.value == PremiumState.TRIAL ->
                        _messages.tryEmit(AccessMessageType.TRIAL_ACTIVE)
                    before != entitlement.premiumState.value && entitlement.isPremiumActive.value ->
                        _messages.tryEmit(AccessMessageType.PREMIUM_ACTIVE)
                }
            }
            AccessEvent.Pending -> _messages.tryEmit(AccessMessageType.PENDING)
            AccessEvent.Canceled -> _messages.tryEmit(AccessMessageType.CANCELED)
            is AccessEvent.Failed -> _messages.tryEmit(AccessMessageType.FAILED)
        }
    }

    /** Reconsulta a loja e aplica tudo o que mudou. Também é a "restauração de compras". */
    suspend fun refresh() = mutex.withLock {
        val snapshot = provider.snapshot()
        if (!snapshot.storeAvailable) return@withLock
        var record = store.load()
        record = applyNoAds(snapshot.noAds, record)
        record = applySubscription(snapshot.subscription, record)
        store.save(record)
        entitlement.setPendingMessage(record.pendingMessage)
    }

    private suspend fun applyNoAds(noAds: NoAdsSnapshot?, record: AccessRecord): AccessRecord {
        if (noAds != null && !noAds.acknowledged) provider.acknowledge(noAds.token)
        // Reembolso do Sem Anúncios: só os interstitials voltam (se não houver Premium ativo).
        return record.copy(ownsNoAds = noAds != null)
    }

    private suspend fun applySubscription(sub: SubscriptionSnapshot?, start: AccessRecord): AccessRecord {
        var record = start
        if (sub == null) {
            if (!record.everSubscribed) return publishAndKeep(record, PremiumState.NEVER_SUBSCRIBED)
            val last = record.lastState
            if (last == PremiumState.EXPIRED || last == PremiumState.TRIAL_ENDED_UNPAID || last == PremiumState.REFUNDED) {
                return publishAndKeep(record, last)
            }
            // a assinatura sumiu da loja: sem ter cobrado, o teste acabou sem pagamento; cobrando, expirou
            val kind = if (record.charged) PremiumState.EXPIRED else PremiumState.TRIAL_ENDED_UNPAID
            return applyTerminal(record.token.orEmpty(), kind, record)
        }
        if (sub.token != record.token) {
            record = record.copy(
                token = sub.token, plan = sub.plan, everSubscribed = true, promoted = false,
                charged = false, handledTerminal = null, handledCycleRefunds = emptySet()
            )
        }
        record = record.copy(plan = sub.plan, everSubscribed = true, charged = record.charged || sub.firstChargeMillis != null)

        if (sub.firstChargeRefunded) return applyTerminal(sub.token, PremiumState.REFUNDED, record)
        if (sub.state == StoreSubState.ENDED) {
            val kind = if (sub.firstChargeMillis == null) PremiumState.TRIAL_ENDED_UNPAID else PremiumState.EXPIRED
            // um reembolso de ciclo posterior reverte só os ganhos daquele ciclo, mesmo com a assinatura encerrada
            if (kind == PremiumState.EXPIRED) record = reverseRefundedCycles(sub, record)
            return applyTerminal(sub.token, kind, record)
        }

        val state = when (sub.state) {
            StoreSubState.ON_HOLD -> PremiumState.ON_HOLD
            StoreSubState.GRACE_PERIOD -> PremiumState.GRACE_PERIOD
            StoreSubState.CANCELED_ACTIVE -> PremiumState.CANCELED_ACTIVE
            else -> if (sub.inTrial) PremiumState.TRIAL else PremiumState.ACTIVE
        }
        if (state != PremiumState.ON_HOLD) {
            provider.acknowledge(sub.token)
            record = grant(sub, record)
        }
        record = reverseRefundedCycles(sub, record)
        return publishAndKeep(record, state)
    }

    /** Concede épicos e bônus de ciclo; promove a permanentes quando o 1º ciclo pago foi confirmado. */
    private suspend fun grant(sub: SubscriptionSnapshot, start: AccessRecord): AccessRecord {
        var record = start
        val now = timeGuard.nowMillis()
        val firstCharge = sub.firstChargeMillis
        val settled = firstCharge != null && !sub.firstChargeRefunded &&
            now >= firstCharge + GameConfig.PREMIUM_PROMOTION_DELAY_DAYS * DAY
        if (!record.promoted && settled) record = promote(sub.token, record)

        val epics = ThemeCatalog.all.filter { it.unlock == ThemeUnlock.PREMIUM }.map { it.id }
        if (record.promoted) epics.forEach { themes.unlock(it) } else themes.grantProvisional(epics)

        for (cycle in 1..sub.cycleCount) {
            if (cycle in sub.refundedCycles) continue
            economy.earn(
                Currency.GOLDEN, sub.plan.goldenBonus, EconomySource.PREMIUM_CYCLE_BONUS,
                provisional = !record.promoted, relatedPurchaseToken = sub.token,
                idempotencyKey = cycleKey(sub.token, cycle)
            )
        }
        return record
    }

    private suspend fun promote(token: String, record: AccessRecord): AccessRecord {
        themes.promoteProvisional()
        economy.promoteProvisional(token)
        return record.copy(promoted = true)
    }

    /** Reembolso de um ciclo posterior ao 1º: reverte só os ganhos Premium daquele ciclo (B6.1). */
    private suspend fun reverseRefundedCycles(sub: SubscriptionSnapshot, start: AccessRecord): AccessRecord {
        var record = start
        for (cycle in sub.refundedCycles.filter { it > 1 }.sorted()) {
            val key = "${sub.token}:$cycle"
            if (key in record.handledCycleRefunds) continue
            val from = sub.cycleStartMillis.getOrNull(cycle - 1) ?: 0L
            val to = sub.cycleStartMillis.getOrNull(cycle) ?: Long.MAX_VALUE
            val golden = economy.revokeMatching(Currency.GOLDEN, "premium_cycle_refund:$key") {
                it.idempotencyKey == cycleKey(sub.token, cycle)
            }
            val sachets = economy.revokeMatching(Currency.SACHET, "premium_cycle_refund_sachets:$key") {
                it.source == EconomySource.PREMIUM_BONUS.id && it.relatedPurchaseToken == sub.token &&
                    it.grantedAt in from until to
            }
            record = record.copy(
                handledCycleRefunds = record.handledCycleRefunds + key,
                pendingMessage = EntitlementMessage(
                    EntitlementMessageKind.REFUNDED, emptyList(), golden, sachets, record.ownsNoAds
                )
            )
        }
        return record
    }

    private suspend fun applyTerminal(
        token: String,
        kind: PremiumState,
        start: AccessRecord
    ): AccessRecord {
        var record = start
        val handledKey = "$token:$kind"
        if (record.handledTerminal == handledKey) return publishAndKeep(record, kind)

        when (kind) {
            PremiumState.EXPIRED -> {
                // Ao menos um ciclo pago e sem reembolso: nada é retirado (B5). O que ainda era
                // provisório passa a ser do jogador.
                if (!record.promoted) record = promote(token, record)
                // se um reembolso de ciclo já gerou aviso, ele vem primeiro (uma mensagem por vez)
                if (record.pendingMessage == null) {
                    record = record.copy(
                        pendingMessage = EntitlementMessage(
                            EntitlementMessageKind.EXPIRED, hasNoAds = record.ownsNoAds
                        )
                    )
                }
            }
            PremiumState.TRIAL_ENDED_UNPAID, PremiumState.REFUNDED -> {
                val refunded = kind == PremiumState.REFUNDED
                val before = themes.ownedIds.first()
                if (refunded) {
                    ThemeCatalog.all.filter { it.unlock == ThemeUnlock.PREMIUM }.forEach { themes.removeUnlock(it.id) }
                } else {
                    themes.revokeProvisional()
                }
                val removedThemes = ThemeCatalog.all.map { it.id }.filter { it in before && it !in themes.ownedIds.first() }
                if (refunded) themes.revokeProvisional()
                val golden = economy.revokeMatching(Currency.GOLDEN, "premium_revert:$token") {
                    it.relatedPurchaseToken == token && (it.provisional || refunded)
                }
                val sachets = economy.revokeMatching(Currency.SACHET, "premium_revert_sachets:$token") {
                    it.source == EconomySource.PREMIUM_BONUS.id && it.relatedPurchaseToken == token &&
                        (it.provisional || refunded)
                }
                record = record.copy(
                    promoted = false,
                    pendingMessage = EntitlementMessage(
                        if (refunded) EntitlementMessageKind.REFUNDED else EntitlementMessageKind.TRIAL_ENDED,
                        removedThemes, golden, sachets, record.ownsNoAds
                    )
                )
            }
            else -> Unit
        }
        record = record.copy(handledTerminal = handledKey)
        return publishAndKeep(record, kind)
    }

    private fun publishAndKeep(record: AccessRecord, state: PremiumState): AccessRecord {
        val updated = record.copy(lastState = state)
        publish(updated, state)
        return updated
    }

    private fun publish(record: AccessRecord, state: PremiumState) {
        entitlement.publish(
            ownsNoAds = record.ownsNoAds, state = state, provisional = !record.promoted,
            token = record.token, plan = record.plan, everSubscribed = record.everSubscribed
        )
    }

    private fun cycleKey(token: String, cycle: Int) = "premium_cycle:$token:$cycle"

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
    }
}
