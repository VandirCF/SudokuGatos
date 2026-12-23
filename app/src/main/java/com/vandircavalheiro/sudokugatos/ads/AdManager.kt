package com.vandircavalheiro.sudokugatos.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.domain.game.GameEvent
import com.vandircavalheiro.sudokugatos.domain.game.GameEventBus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Onde o anúncio recompensado é oferecido. O jogador sempre inicia; nunca é obrigatório. */
enum class RewardedPlacement {
    RECOVER_LIFE,
    DOUBLE_SACHETS,
    FREE_HINT,
    STORE_SACHETS,

    /** Dobra somente os Sachês da missão; nunca as patinhas. */
    DOUBLE_MISSION
}

enum class RewardedFailure { LIMIT_REACHED, UNAVAILABLE, FAILED, NOT_COMPLETED }

/**
 * Política de anúncios por evento (B8): interstitial só em pausas naturais depois do resultado, com
 * carência para novos jogadores, N partidas, cooldown como trava e limites; rewarded sempre opcional,
 * com recompensa entregue só no callback de conclusão. Nada aqui trava a tela esperando anúncio.
 */
@Singleton
class AdManager(
    private val provider: AdProvider,
    private val consent: ConsentManager,
    private val entitlement: EntitlementManager,
    private val guard: AdGuard,
    private val store: AdsStateStore,
    private val timeGuard: TimeGuard,
    gameEvents: GameEventBus,
    private val scope: CoroutineScope,
    private val audience: AdAudience = AdAudience.Unrestricted
) {
    @Inject
    constructor(
        provider: AdProvider,
        consent: ConsentManager,
        entitlement: EntitlementManager,
        guard: AdGuard,
        store: AdsStateStore,
        timeGuard: TimeGuard,
        gameEvents: GameEventBus,
        audience: AdAudience
    ) : this(
        provider, consent, entitlement, guard, store, timeGuard, gameEvents,
        CoroutineScope(SupervisorJob() + Dispatchers.Main), audience
    )

    private val _rewardedAvailable = MutableStateFlow(false)
    val rewardedAvailable: StateFlow<Boolean> = _rewardedAvailable.asStateFlow()

    /** Somente debug: simula falha de anúncio (carregar/exibir). */
    @Volatile
    var debugSimulateFailure = false

    private var appContext: Context? = null
    private var started = false
    private var adsInitialized = false
    private var interstitialLoading = false
    private var rewardedLoading = false
    private var interstitialsThisSession = 0

    init {
        scope.launch {
            gameEvents.events.collect { event ->
                if (event is GameEvent.Completed) store.recordGameCompleted()
            }
        }
    }

    /**
     * Aplica a faixa etária (pergunta de idade), pede o consentimento (UMP) e só então inicializa o SDK e
     * pré-carrega os anúncios. A MainActivity só chama depois que a idade foi respondida.
     */
    fun start(activity: Activity) {
        if (started) return
        started = true
        val context = activity.applicationContext
        appContext = context
        scope.launch {
            val childDirected = audience.awaitChildDirected()
            provider.configureAudience(childDirected)
            consent.underAgeOfConsent = childDirected
            gatherConsentAndInit(activity, context)
        }
    }

    private fun gatherConsentAndInit(activity: Activity, context: Context) {
        consent.gatherConsent(activity) { canRequestAds ->
            if (canRequestAds) {
                scope.launch(Dispatchers.IO) {
                    provider.initialize(context) {
                        adsInitialized = true
                        preloadInterstitial()
                        preloadRewarded()
                    }
                }
            } else {
                Log.i(TAG, "Consent does not allow ad requests; ads stay disabled")
            }
        }
    }

    /** Verdadeiro quando a região exige oferecer a revisão das escolhas de privacidade (UMP). */
    fun privacyOptionsRequired(): Boolean = consent.privacyOptionsRequired()

    fun showPrivacyOptions(activity: Activity) = consent.showPrivacyOptions(activity)

    /** Somente debug: apaga o consentimento salvo para repetir o fluxo do formulário. */
    fun debugResetConsent(context: Context) = consent.debugReset(context)

    // ---------------- Interstitial ----------------

    /** Motivo pelo qual NÃO exibir agora, ou null se elegível e já carregado. */
    suspend fun evaluateInterstitial(event: InterstitialEvent): SkipReason? {
        val counters = store.load().copy(interstitialsThisSession = interstitialsThisSession)
        val context = PolicyContext(
            nowMillis = timeGuard.nowMillis(),
            today = timeGuard.today().toString(),
            adsRemoved = entitlement.adsRemoved.value,
            protectedScreens = guard.protectedScreens,
            lastBlockingEventMillis = guard.lastBlockingEventMillis
        )
        InterstitialPolicy.evaluate(counters, context, event)?.let { return it }
        Analytics.track(AnalyticsEvent.INTERSTITIAL_ELIGIBLE, "event" to event.name.lowercase())
        if (debugSimulateFailure) return SkipReason.FAILED_TO_SHOW
        if (!provider.interstitialReady) return SkipReason.NOT_LOADED
        return null
    }

    /**
     * Chamado nos pontos de pausa natural. Se não for elegível ou não estiver carregado, segue
     * imediatamente; senão exibe e segue quando o jogador fechar.
     */
    fun showInterstitialIfEligible(activity: Activity, event: InterstitialEvent, onContinue: () -> Unit) {
        scope.launch {
            val reason = evaluateInterstitial(event)
            if (reason != null) {
                Log.d(TAG, "interstitial skipped: $reason ($event)")
                Analytics.track(AnalyticsEvent.INTERSTITIAL_SKIPPED, "reason" to reason.name.lowercase())
                if (reason == SkipReason.NOT_LOADED) preloadInterstitial()
                onContinue()
                return@launch
            }
            showLoadedInterstitial(activity, onContinue)
        }
    }

    /** Somente debug: ignora a política (exige anúncio carregado). */
    fun debugForceInterstitial(activity: Activity, onContinue: () -> Unit) {
        scope.launch {
            if (!provider.interstitialReady || debugSimulateFailure) {
                preloadInterstitial()
                onContinue()
            } else {
                showLoadedInterstitial(activity, onContinue)
            }
        }
    }

    private fun showLoadedInterstitial(activity: Activity, onContinue: () -> Unit) {
        provider.showInterstitial(activity) { shown ->
            scope.launch {
                if (shown) {
                    Analytics.track(AnalyticsEvent.INTERSTITIAL_SHOWN)
                    interstitialsThisSession++
                    store.recordInterstitialShown(timeGuard.nowMillis(), timeGuard.today().toString())
                }
                preloadInterstitial()
                onContinue()
            }
        }
    }

    // ---------------- Rewarded ----------------

    suspend fun rewardedRemainingToday(): Int =
        InterstitialPolicy.rewardedRemainingToday(store.load(), timeGuard.today().toString())

    /**
     * Exibe o anúncio recompensado iniciado pelo jogador. `onRewarded` roda somente quando o anúncio
     * foi concluído; qualquer falha chama `onFailure` sem prejudicar a partida.
     */
    fun showRewarded(
        activity: Activity,
        placement: RewardedPlacement,
        onRewarded: () -> Unit,
        onFailure: (RewardedFailure) -> Unit
    ) {
        scope.launch {
            val today = timeGuard.today().toString()
            val placementName = placement.name.lowercase()
            Analytics.track(AnalyticsEvent.REWARDED_AD_OFFERED, "placement" to placementName)
            if (InterstitialPolicy.rewardedRemainingToday(store.load(), today) <= 0) {
                Analytics.track(AnalyticsEvent.REWARDED_AD_FAILED, "placement" to placementName, "reason" to "limit_reached")
                onFailure(RewardedFailure.LIMIT_REACHED)
                return@launch
            }
            if (debugSimulateFailure) {
                Analytics.track(AnalyticsEvent.REWARDED_AD_FAILED, "placement" to placementName, "reason" to "failed")
                onFailure(RewardedFailure.FAILED)
                return@launch
            }
            if (!provider.rewardedReady) {
                preloadRewarded()
                Analytics.track(AnalyticsEvent.REWARDED_AD_FAILED, "placement" to placementName, "reason" to "unavailable")
                onFailure(RewardedFailure.UNAVAILABLE)
                return@launch
            }
            Analytics.track(AnalyticsEvent.REWARDED_AD_STARTED, "placement" to placementName)
            Log.d(TAG, "rewarded shown for $placement")
            var earned = false
            provider.showRewarded(
                activity,
                onEarned = {
                    earned = true
                    Analytics.track(AnalyticsEvent.REWARDED_AD_COMPLETED, "placement" to placementName)
                    scope.launch { store.recordRewardedEarned(today) }
                    onRewarded()
                },
                onClosed = { shown ->
                    if (shown) guard.markRewardedWatched()
                    _rewardedAvailable.value = false
                    preloadRewarded()
                    if (!earned) {
                        Analytics.track(AnalyticsEvent.REWARDED_AD_FAILED, "placement" to placementName, "reason" to if (shown) "not_completed" else "failed")
                        onFailure(if (shown) RewardedFailure.NOT_COMPLETED else RewardedFailure.FAILED)
                    }
                }
            )
        }
    }

    // ---------------- Pré-carregamento ----------------

    private fun preloadInterstitial() {
        val context = appContext ?: return
        if (!adsInitialized || interstitialLoading || provider.interstitialReady) return
        interstitialLoading = true
        provider.loadInterstitial(
            context,
            onLoaded = { interstitialLoading = false },
            onFailed = {
                interstitialLoading = false
                Log.w(TAG, "interstitial failed to load: $it")
            }
        )
    }

    private fun preloadRewarded() {
        val context = appContext ?: return
        if (!adsInitialized || rewardedLoading) return
        if (provider.rewardedReady) {
            _rewardedAvailable.value = true
            return
        }
        rewardedLoading = true
        provider.loadRewarded(
            context,
            onLoaded = {
                rewardedLoading = false
                _rewardedAvailable.value = true
            },
            onFailed = {
                rewardedLoading = false
                _rewardedAvailable.value = false
                Log.w(TAG, "rewarded failed to load: $it")
            }
        )
    }

    // ---------------- Debug ----------------

    suspend fun debugSnapshot(): String {
        val c = store.load()
        return "partidas=${c.completedGames} desdeUltimo=${c.gamesSinceLastInterstitial} " +
                "hoje=${c.interstitialsToday} sessao=$interstitialsThisSession rewardedHoje=${c.rewardedToday} " +
                "interstitialPronto=${provider.interstitialReady} rewardedPronto=${provider.rewardedReady} " +
                "protegidas=${guard.protectedScreens}"
    }

    suspend fun debugResetCounters() {
        store.reset()
        interstitialsThisSession = 0
        guard.debugReset()
    }

    private companion object {
        const val TAG = "AdManager"
    }
}
