package com.vandircavalheiro.sudokugatos.ads

import com.vandircavalheiro.sudokugatos.config.GameConfig

/**
 * Únicos pontos em que um interstitial pode ser pedido (B8.1): pausas naturais depois do resultado.
 * Não existe evento para partida em andamento, pausa, abertura do app, compra, rewarded, cerimônia,
 * tutorial: por construção, o resto do app não consegue pedir um anúncio nesses momentos.
 */
enum class InterstitialEvent {
    RESULT_NEW_GAME,
    RESULT_MENU,
    DAILY_CHALLENGE_EXIT
}

enum class SkipReason {
    ADS_REMOVED,
    PROTECTED_SCREEN,
    RECENT_BLOCKING_EVENT,
    NEW_USER_GRACE,
    NOT_ENOUGH_GAMES,
    COOLDOWN,
    SESSION_LIMIT,
    DAILY_LIMIT,
    NOT_LOADED,
    FAILED_TO_SHOW
}

/** Contadores persistidos e de sessão usados pela política. */
data class AdsCounters(
    val completedGames: Int = 0,
    val gamesSinceLastInterstitial: Int = 0,
    val lastInterstitialMillis: Long? = null,
    val interstitialsToday: Int = 0,
    val interstitialsTodayDate: String? = null,
    val interstitialsThisSession: Int = 0,
    val rewardedToday: Int = 0,
    val rewardedTodayDate: String? = null
)

data class PolicyContext(
    val nowMillis: Long,
    val today: String,
    val adsRemoved: Boolean,
    /** Telas protegidas abertas (cerimônias de revelação, Álbum). */
    val protectedScreens: Int,
    /** Momento da última revelação, compra ou rewarded. */
    val lastBlockingEventMillis: Long?
)

/**
 * Elegibilidade do interstitial, sem acesso ao SDK. Retorna o motivo da recusa ou null se elegível.
 * O tempo (`cooldown`) é apenas uma trava de segurança; o gatilho é sempre o número de partidas.
 */
object InterstitialPolicy {
    fun evaluate(counters: AdsCounters, context: PolicyContext, @Suppress("UNUSED_PARAMETER") event: InterstitialEvent): SkipReason? {
        if (context.adsRemoved) return SkipReason.ADS_REMOVED
        if (context.protectedScreens > 0) return SkipReason.PROTECTED_SCREEN
        val blocking = context.lastBlockingEventMillis
        if (blocking != null && context.nowMillis - blocking < GameConfig.AD_BLOCK_AFTER_EVENT_SECONDS * 1000L) {
            return SkipReason.RECENT_BLOCKING_EVENT
        }
        if (counters.completedGames <= GameConfig.NEW_USER_AD_FREE_GAMES) return SkipReason.NEW_USER_GRACE
        if (counters.gamesSinceLastInterstitial < GameConfig.INTERSTITIAL_EVERY_N_GAMES) return SkipReason.NOT_ENOUGH_GAMES
        val last = counters.lastInterstitialMillis
        if (last != null && context.nowMillis - last < GameConfig.INTERSTITIAL_MIN_COOLDOWN_SECONDS * 1000L) {
            return SkipReason.COOLDOWN
        }
        if (counters.interstitialsThisSession >= GameConfig.INTERSTITIAL_MAX_PER_SESSION) return SkipReason.SESSION_LIMIT
        val shownToday = if (counters.interstitialsTodayDate == context.today) counters.interstitialsToday else 0
        if (shownToday >= GameConfig.INTERSTITIAL_MAX_PER_DAY) return SkipReason.DAILY_LIMIT
        return null
    }

    fun rewardedRemainingToday(counters: AdsCounters, today: String): Int {
        val used = if (counters.rewardedTodayDate == today) counters.rewardedToday else 0
        return (GameConfig.REWARDED_MAX_PER_DAY - used).coerceAtLeast(0)
    }
}
