package com.vandircavalheiro.sudokugatos.ads

import com.vandircavalheiro.sudokugatos.config.GameConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InterstitialPolicyTest {
    private val event = InterstitialEvent.RESULT_NEW_GAME
    private val now = 1_000_000_000L

    private val eligibleCounters = AdsCounters(
        completedGames = GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES,
        gamesSinceLastInterstitial = GameConfig.INTERSTITIAL_EVERY_N_GAMES
    )

    private fun context(
        adsRemoved: Boolean = false,
        protectedScreens: Int = 0,
        lastBlocking: Long? = null
    ) = PolicyContext(now, "2026-11-10", adsRemoved, protectedScreens, lastBlocking)

    @Test
    fun eligibleWhenEveryConditionIsMet() {
        assertNull(InterstitialPolicy.evaluate(eligibleCounters, context(), event))
    }

    @Test
    fun neverForPlayersWhoRemovedAds() {
        assertEquals(SkipReason.ADS_REMOVED, InterstitialPolicy.evaluate(eligibleCounters, context(adsRemoved = true), event))
    }

    @Test
    fun neverDuringCeremoniesOrTheAlbum() {
        assertEquals(SkipReason.PROTECTED_SCREEN, InterstitialPolicy.evaluate(eligibleCounters, context(protectedScreens = 1), event))
    }

    @Test
    fun blockedRightAfterARevealPurchaseOrRewarded() {
        val recent = now - (GameConfig.AD_BLOCK_AFTER_EVENT_SECONDS - 1) * 1000L
        val old = now - (GameConfig.AD_BLOCK_AFTER_EVENT_SECONDS + 1) * 1000L
        assertEquals(SkipReason.RECENT_BLOCKING_EVENT, InterstitialPolicy.evaluate(eligibleCounters, context(lastBlocking = recent), event))
        assertNull(InterstitialPolicy.evaluate(eligibleCounters, context(lastBlocking = old), event))
    }

    @Test
    fun newPlayersGetAGracePeriod() {
        val counters = eligibleCounters.copy(completedGames = GameConfig.NEW_USER_AD_FREE_GAMES)
        assertEquals(SkipReason.NEW_USER_GRACE, InterstitialPolicy.evaluate(counters, context(), event))
    }

    @Test
    fun triggeredByGamesNotByTime() {
        val counters = eligibleCounters.copy(gamesSinceLastInterstitial = GameConfig.INTERSTITIAL_EVERY_N_GAMES - 1)
        assertEquals(SkipReason.NOT_ENOUGH_GAMES, InterstitialPolicy.evaluate(counters, context(), event))
        // sem partidas novas, o tempo sozinho nunca libera um anúncio
        val longAgo = counters.copy(lastInterstitialMillis = now - 10L * 60 * 60 * 1000)
        assertEquals(SkipReason.NOT_ENOUGH_GAMES, InterstitialPolicy.evaluate(longAgo, context(), event))
    }

    @Test
    fun cooldownIsOnlyASafetyLock() {
        val tooSoon = eligibleCounters.copy(
            lastInterstitialMillis = now - (GameConfig.INTERSTITIAL_MIN_COOLDOWN_SECONDS - 1) * 1000L
        )
        val later = eligibleCounters.copy(
            lastInterstitialMillis = now - (GameConfig.INTERSTITIAL_MIN_COOLDOWN_SECONDS + 1) * 1000L
        )
        assertEquals(SkipReason.COOLDOWN, InterstitialPolicy.evaluate(tooSoon, context(), event))
        assertNull(InterstitialPolicy.evaluate(later, context(), event))
    }

    @Test
    fun sessionAndDailyLimits() {
        val session = eligibleCounters.copy(interstitialsThisSession = GameConfig.INTERSTITIAL_MAX_PER_SESSION)
        assertEquals(SkipReason.SESSION_LIMIT, InterstitialPolicy.evaluate(session, context(), event))

        val daily = eligibleCounters.copy(
            interstitialsToday = GameConfig.INTERSTITIAL_MAX_PER_DAY, interstitialsTodayDate = "2026-11-10"
        )
        assertEquals(SkipReason.DAILY_LIMIT, InterstitialPolicy.evaluate(daily, context(), event))

        val yesterday = daily.copy(interstitialsTodayDate = "2026-11-09")
        assertNull(InterstitialPolicy.evaluate(yesterday, context(), event))
    }

    @Test
    fun rewardedHasADailyLimitThatResetsEachDay() {
        val counters = AdsCounters(rewardedToday = GameConfig.REWARDED_MAX_PER_DAY, rewardedTodayDate = "2026-11-10")
        assertEquals(0, InterstitialPolicy.rewardedRemainingToday(counters, "2026-11-10"))
        assertEquals(GameConfig.REWARDED_MAX_PER_DAY, InterstitialPolicy.rewardedRemainingToday(counters, "2026-11-11"))
    }
}
