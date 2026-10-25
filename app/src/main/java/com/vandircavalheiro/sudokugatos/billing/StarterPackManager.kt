package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.config.GameSettings
import com.vandircavalheiro.sudokugatos.config.StarterPackSettings
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.retention.RetentionState
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** A oferta que a Home mostra. [autoShow] diz se o diálogo deve abrir sozinho (no máximo 1 vez por dia). */
data class StarterPackOffer(
    val sachets: Int,
    val goldenSachets: Int,
    val themeId: String,
    val priceText: String?,
    val autoShow: Boolean
)

/**
 * Regras do Starter Pack (7.3): oferta única para jogadores novos, depois de algumas partidas
 * concluídas, dentro de uma janela de dias que é real (sem contagem regressiva falsa). Some ao
 * comprar, para quem já tem Sem Anúncios ou Premium e depois de [StarterPackSettings.windowDays].
 */
object StarterPackRules {
    fun isEligible(
        state: RetentionState,
        pack: StarterPackSettings,
        ownsNoAds: Boolean,
        premiumActive: Boolean,
        ownsStarterPack: Boolean,
        today: LocalDate
    ): Boolean {
        if (!pack.enabled || ownsStarterPack || ownsNoAds || premiumActive) return false
        if (state.completedTotal < pack.minGames) return false
        val first = state.starterPackFirstViewDay?.let(LocalDate::parse) ?: return true
        return !today.isAfter(first.plusDays(pack.windowDays.toLong()))
    }

    fun shouldAutoShow(state: RetentionState, pack: StarterPackSettings, today: LocalDate): Boolean =
        state.starterPackViews < pack.maxViews && state.starterPackLastViewDay != today.toString()
}

@Singleton
class StarterPackManager @Inject constructor(
    private val store: RetentionStore,
    private val entitlement: EntitlementManager,
    private val access: AccessManager,
    private val settings: GameSettings,
    private val timeGuard: TimeGuard
) {
    val offer: Flow<StarterPackOffer?> = combine(
        store.flow, entitlement.ownsNoAds, entitlement.isPremiumActive, entitlement.ownsStarterPack,
        access.products
    ) { state, ownsNoAds, premium, owns, products ->
        val pack = settings.value.starterPack
        val today = timeGuard.today()
        if (!StarterPackRules.isEligible(state, pack, ownsNoAds, premium, owns, today)) return@combine null
        StarterPackOffer(
            sachets = pack.sachets, goldenSachets = pack.goldenSachets, themeId = pack.themeId,
            priceText = products[GameConfig.PRODUCT_STARTER_PACK]?.priceText,
            autoShow = StarterPackRules.shouldAutoShow(state, pack, today)
        )
    }

    /** Registra uma exibição (abre a janela da oferta na primeira vez). */
    suspend fun markViewed() {
        val today = timeGuard.today().toString()
        store.update {
            it.copy(
                starterPackFirstViewDay = it.starterPackFirstViewDay ?: today,
                starterPackLastViewDay = today,
                starterPackViews = it.starterPackViews + 1
            )
        }
        Analytics.track(AnalyticsEvent.STARTER_PACK_VIEWED)
    }

    suspend fun refreshProducts() = access.refreshProducts()

    fun buy(activity: Activity) = access.buyStarterPack(activity)
}
