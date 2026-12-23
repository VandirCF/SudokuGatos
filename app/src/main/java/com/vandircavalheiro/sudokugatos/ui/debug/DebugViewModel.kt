package com.vandircavalheiro.sudokugatos.ui.debug

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.ads.AdManager
import com.vandircavalheiro.sudokugatos.ads.InterstitialEvent
import com.vandircavalheiro.sudokugatos.ads.RewardedPlacement
import com.vandircavalheiro.sudokugatos.ads.watchRewarded
import com.vandircavalheiro.sudokugatos.billing.AccessManager
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.domain.game.GameEvent
import com.vandircavalheiro.sudokugatos.retention.DailyChallengeManager
import com.vandircavalheiro.sudokugatos.retention.MissionManager
import com.vandircavalheiro.sudokugatos.retention.PawSealManager
import com.vandircavalheiro.sudokugatos.retention.RetentionCoordinator
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementStore
import com.vandircavalheiro.sudokugatos.billing.PremiumPlan
import com.vandircavalheiro.sudokugatos.billing.RoutingAccessProvider
import com.vandircavalheiro.sudokugatos.billing.GoldenPacks
import com.vandircavalheiro.sudokugatos.billing.PurchaseManager
import com.vandircavalheiro.sudokugatos.billing.RoutingBillingProvider
import com.vandircavalheiro.sudokugatos.billing.SimulatedBillingProvider
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.storage.StickerGrant
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebugViewModel @Inject constructor(
    private val themeManager: ThemeManager,
    private val themeStore: com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeStore,
    private val economy: EconomyManager,
    private val storage: StorageManager,
    val timeGuard: TimeGuard,
    private val adManager: AdManager,
    private val ageGateStore: com.vandircavalheiro.sudokugatos.ads.AgeGateStore,
    private val adGuard: AdGuard,
    private val entitlement: EntitlementManager,
    private val billing: RoutingBillingProvider,
    private val purchases: PurchaseManager,
    private val access: AccessManager,
    private val accessProvider: RoutingAccessProvider,
    private val entitlementStore: EntitlementStore,
    private val retention: RetentionCoordinator,
    private val dailyChallenge: DailyChallengeManager,
    private val pawSeals: PawSealManager,
    private val retentionStore: RetentionStore,
    private val missionManager: MissionManager,
    private val remoteConfig: com.vandircavalheiro.sudokugatos.config.RemoteConfigManager,
    private val analytics: com.vandircavalheiro.sudokugatos.analytics.AnalyticsManager
) : ViewModel() {
    val ownedIds = themeManager.ownedIds
    val activeTheme = themeManager.activeTheme
    val sachets = economy.balanceFlow(Currency.SACHET)
    val goldenSachets = economy.balanceFlow(Currency.GOLDEN)

    private val _log = MutableStateFlow("")
    val log: StateFlow<String> = _log.asStateFlow()

    fun unlockAllThemes() = viewModelScope.launch { themeManager.unlockAll() }
    fun resetThemes() = viewModelScope.launch {
        themeStore.resetPurchases() // antes dos desbloqueios: senão o reconcile() religa os temas comprados
        themeManager.resetUnlocks()
    }
    fun toggleTheme(id: String, owned: Boolean) = viewModelScope.launch {
        if (owned) themeManager.removeUnlock(id) else themeManager.unlock(id)
    }

    fun shiftDays(days: Long) {
        timeGuard.debugOffsetDays += days
    }

    fun resetDate() {
        timeGuard.debugOffsetDays = 0
    }

    fun addCurrency(currency: Currency, amount: Int) = viewModelScope.launch {
        economy.earn(currency, amount, EconomySource.DEBUG)
        _log.value = "+$amount ${currency.id}"
    }

    fun spendCurrency(currency: Currency, amount: Int) = viewModelScope.launch {
        _log.value = "gastar $amount ${currency.id}: ${economy.spend(currency, amount, EconomySource.SPEND_DEBUG)}"
    }

    fun resetEconomy() = viewModelScope.launch {
        economy.resetAll()
        _log.value = "economia zerada"
    }

    fun awardPaw(missionId: String) = viewModelScope.launch {
        val month = timeGuard.currentMonth()
        val granted = storage.awardPaw(missionId)
        _log.value = "patinha $missionId em ${timeGuard.today()}: ${if (granted) "concedida" else "ja existia"}; " +
                "mes $month = ${storage.pawCount(month)}"
    }

    fun awardSticker(shiny: Boolean) = viewModelScope.launch {
        val sticker = StickerCatalog.forMonth(timeGuard.currentMonth()) ?: StickerCatalog.collection1.stickers.first()
        val result: StickerGrant = storage.awardSticker(sticker.id, shiny)
        _log.value = "figurinha ${sticker.id} (${if (shiny) "brilhante" else "normal"}): $result"
    }

    fun resetRetention() = viewModelScope.launch {
        storage.resetAll()
        _log.value = "patinhas e figurinhas zeradas"
    }

    // ---- Anúncios (somente debug)
    fun adsSnapshot() = viewModelScope.launch { _log.value = adManager.debugSnapshot() }

    fun tryInterstitial(activity: Activity?) = viewModelScope.launch {
        val reason = adManager.evaluateInterstitial(InterstitialEvent.RESULT_MENU)
        _log.value = "interstitial agora: ${reason ?: "ELEGIVEL"}"
        if (reason == null && activity != null) {
            adManager.showInterstitialIfEligible(activity, InterstitialEvent.RESULT_MENU) {}
        }
    }

    fun forceInterstitial(activity: Activity?) {
        if (activity != null) adManager.debugForceInterstitial(activity) { _log.value = "interstitial fechado" }
    }

    fun testRewarded(activity: Activity?) {
        if (activity == null) return
        adManager.watchRewarded(activity, RewardedPlacement.STORE_SACHETS) { _log.value = "recompensa entregue" }
    }

    fun toggleAdFailure() {
        adManager.debugSimulateFailure = !adManager.debugSimulateFailure
        _log.value = "falha simulada: ${adManager.debugSimulateFailure}"
    }

    fun resetAdCounters() = viewModelScope.launch {
        adManager.debugResetCounters()
        _log.value = "contadores de anuncios zerados"
    }

    private var ceremonyOpen = false

    fun toggleCeremony() {
        ceremonyOpen = !ceremonyOpen
        if (ceremonyOpen) adGuard.enterProtectedScreen() else adGuard.exitProtectedScreen()
        _log.value = "cerimonia/Album aberto: $ceremonyOpen"
    }

    fun markReveal() {
        adGuard.markReveal()
        _log.value = "revelacao registrada (interstitial bloqueado por ${GameConfig.AD_BLOCK_AFTER_EVENT_SECONDS}s)"
    }

    private var noAds = false

    fun toggleNoAds() {
        noAds = !noAds
        entitlement.debugSetOwnsNoAds(noAds)
        _log.value = "Sem Anuncios: $noAds"
    }

    fun resetConsent(context: Context) {
        adManager.debugResetConsent(context)
        _log.value = "consentimento UMP apagado; reabra o app"
    }

    fun resetAgeGate() {
        viewModelScope.launch { ageGateStore.debugReset() }
        _log.value = "pergunta de idade apagada; reabra o app"
    }

    // ---- Compras simuladas (somente debug)
    fun setBillingOutcome(outcome: SimulatedBillingProvider.Outcome) {
        billing.simulated.nextOutcome = outcome
        _log.value = "proxima compra: $outcome"
    }

    fun buySmallPack(activity: Activity?) {
        if (activity != null) purchases.buy(activity, GoldenPacks.all.first())
    }

    fun completePendingPurchase() {
        billing.simulated.completePending()
        _log.value = "pendentes aprovadas"
    }

    fun refundLastPurchase() {
        _log.value = if (billing.simulated.refundLast()) "reembolso simulado" else "nenhuma compra para reembolsar"
    }

    fun toggleConsumeFailure() {
        billing.simulated.failConsume = !billing.simulated.failConsume
        _log.value = "falha ao consumir: ${billing.simulated.failConsume}"
    }

    fun recoverPurchases() = viewModelScope.launch {
        purchases.recoverPurchases()
        _log.value = "recuperacao executada"
    }

    fun toggleRealBilling() {
        billing.useSimulated = !billing.useSimulated
        _log.value = "loja: ${if (billing.useSimulated) "simulada" else "Google Play real"}"
    }

    fun resetBilling() {
        billing.simulated.reset()
        _log.value = "loja simulada zerada"
    }

    // ---- Premium e Sem Anúncios simulados (somente debug)
    private val sim get() = accessProvider.simulated

    fun accessSubscribe(plan: PremiumPlan) {
        sim.subscribe(plan)
        _log.value = "assinatura simulada: $plan"
    }

    fun accessBuyNoAds() {
        sim.launchNoAdsSimulated()
        _log.value = "Sem An\u00fancios simulado"
    }

    fun accessScenario(name: String) {
        when (name) {
            "trial_paid" -> sim.endTrialPaid()
            "trial_unpaid" -> sim.endTrialUnpaid()
            "renew" -> sim.renew()
            "cancel" -> sim.cancelRenewal()
            "grace" -> sim.enterGrace()
            "hold" -> sim.enterHold()
            "recover" -> sim.recover()
            "expire" -> sim.expire()
            "refund1" -> sim.refundCycle(1)
            "refund2" -> sim.refundCycle(2)
            "refund_noads" -> sim.refundNoAds()
        }
        _log.value = "cen\u00e1rio: $name"
    }

    fun accessRefresh() = viewModelScope.launch {
        access.refresh()
        _log.value = accessSummary()
    }

    fun accessReset() = viewModelScope.launch {
        sim.reset()
        entitlementStore.reset()
        themeManager.revokeProvisional()
        access.refresh()
        _log.value = "acesso zerado"
    }

    fun accessSummary(): String =
        "estado=${entitlement.premiumState.value} semAnuncios=${entitlement.ownsNoAds.value} " +
            "anunciosRemovidos=${entitlement.adsRemoved.value} provisorio=${entitlement.premiumProvisional.value}"

    fun showAccessState() {
        _log.value = accessSummary()
    }

    // ---- Retenção (Fase 6): Desafio Diário, missões, patinhas e sequência
    private fun fakeCompleted(
        uid: Long, difficulty: GameDifficulty, mistakes: Int = 0, hints: Int = 0, seconds: Long = 120
    ) = GameEvent.Completed(
        boardUid = uid, difficulty = difficulty, type = GameType.Default9x9, timeSeconds = seconds,
        mistakes = mistakes, livesLeft = GameConfig.STARTING_LIVES - mistakes, hintsUsed = hints,
        advancedHintsUsed = 0, perfectGame = mistakes == 0, isDailyChallenge = false, isCustomPuzzle = false,
        completedAtMillis = timeGuard.nowMillis()
    )

    fun completeDailyNow() = viewModelScope.launch {
        val uid = dailyChallenge.ensureTodayBoard()
        retention.onCompleted(fakeCompleted(uid, dailyChallenge.difficultyFor(timeGuard.today())))
        _log.value = "desafio de hoje concluido (simulado)"
    }

    fun completeGameNow() = viewModelScope.launch {
        retention.onCompleted(fakeCompleted(-System.nanoTime(), GameDifficulty.Moderate))
        _log.value = "partida simulada concluida (perfeita, media, 2 min)"
    }

    /** Concede as patinhas que faltam para a meta de figurinha (60%) ou para a brilhante (100%). */
    fun fillPawsTo(shiny: Boolean) = viewModelScope.launch {
        val day = timeGuard.today()
        val month = java.time.YearMonth.from(day)
        pawSeals.noteAppOpen(day)
        val goals = pawSeals.goals(month)
        val target = if (shiny) goals.shinyGoal else goals.stickerGoal
        var current = storage.pawCount(month)
        var i = 0
        while (current < target && i < 200) {
            if (pawSeals.award("debug_${month}_${i++}", day) != null) current++
        }
        _log.value = "patinhas do mes: $current/$target (meta ${if (shiny) "brilhante" else "figurinha"})"
    }

    fun showRetentionState() = viewModelScope.launch {
        val s = retentionStore.read()
        val day = timeGuard.today()
        val goals = pawSeals.goals(java.time.YearMonth.from(day))
        _log.value = "dia=$day sequencia=${s.streakCount}/max ${s.streakMax} protecoes=${s.protections} " +
            "missao2=${s.mission2Id} m1=${s.m1Done} m2=${s.m2Done} partidasHoje=${s.gamesToday} " +
            "patinhas=${storage.pawCount(java.time.YearMonth.from(day))}/${goals.stickerGoal} " +
            "(possiveis ${goals.possible}, dias ${goals.eligibleDays}, aquecimento=${goals.warmUp})"
    }

    fun resetRetentionAll() = viewModelScope.launch {
        retentionStore.reset()
        storage.resetAll()
        _log.value = "retencao zerada (estado, patinhas, figurinhas, recompensas do album)"
    }

    // ---- Fase 7: Remote Config, Starter Pack e analytics
    fun applyTestCollection() = viewModelScope.launch {
        val result = remoteConfig.apply(
            com.vandircavalheiro.sudokugatos.config.RemoteConfigManager.DEBUG_TEST_COLLECTION_JSON, persist = false
        )
        _log.value = "colecao de teste: $result"
    }

    fun resetRemoteConfig() = viewModelScope.launch {
        remoteConfig.debugReset()
        _log.value = "configuracao remota: valores locais"
    }

    fun applyBrokenConfig() = viewModelScope.launch {
        val result = remoteConfig.apply("{\"stickerThreshold\": 5.0}", persist = false)
        _log.value = "config invalida: $result"
    }

    fun starterPurchase() {
        sim.launchStarterPackSimulated()
        _log.value = "Starter Pack simulado"
    }

    fun starterRefund() {
        sim.refundStarterPack()
        _log.value = "Starter Pack reembolsado (simulado)"
    }

    /** Libera a oferta do Starter Pack: partidas suficientes e exibicoes zeradas. */
    fun unlockStarterOffer() = viewModelScope.launch {
        retentionStore.update {
            it.copy(
                completedTotal = maxOf(it.completedTotal, GameConfig.STARTER_PACK_MIN_GAMES),
                starterPackFirstViewDay = null, starterPackLastViewDay = null, starterPackViews = 0
            )
        }
        _log.value = "oferta do Starter Pack liberada"
    }

    fun showAnalytics() {
        val last = analytics.recent.value.takeLast(12)
        _log.value = if (last.isEmpty()) "nenhum evento ainda"
        else last.joinToString("\n") { it.event.id + " " + it.params }
    }

    fun showRetentionSummary() = viewModelScope.launch {
        val month = timeGuard.currentMonth()
        val stickers = storage.stickers().joinToString { "${it.stickerId}${if (it.shiny) "*" else ""}" }
        _log.value = "patinhas $month=${storage.pawCount(month)}; figurinhas=[$stickers]; " +
                "recompensas album=${storage.albumRewards().size}; " +
                "lancamentos invalidos=${economy.invalidEntryCount(Currency.SACHET)}"
    }
}
