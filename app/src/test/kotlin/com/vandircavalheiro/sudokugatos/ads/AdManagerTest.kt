package com.vandircavalheiro.sudokugatos.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.FakeTimeSource
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.domain.game.GameEvent
import com.vandircavalheiro.sudokugatos.domain.game.GameEventBus
import com.vandircavalheiro.sudokugatos.fakeTimeGuard
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AdManagerTest {
    private class FakeProvider : AdProvider {
        var autoLoad = true
        var interstitialLoaded = false
        var rewardedLoaded = false
        var interstitialsShown = 0
        var rewardedShown = 0
        var rewardedIsEarned = true

        override fun initialize(context: Context, onDone: () -> Unit) = onDone()
        override val interstitialReady get() = interstitialLoaded
        override fun loadInterstitial(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit) {
            if (autoLoad) {
                interstitialLoaded = true
                onLoaded()
            } else {
                onFailed("sem anuncio")
            }
        }

        override fun showInterstitial(activity: Activity, onClosed: (shown: Boolean) -> Unit) {
            interstitialLoaded = false
            interstitialsShown++
            onClosed(true)
        }

        override val rewardedReady get() = rewardedLoaded
        override fun loadRewarded(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit) {
            if (autoLoad) {
                rewardedLoaded = true
                onLoaded()
            } else {
                onFailed("sem anuncio")
            }
        }

        override fun showRewarded(activity: Activity, onEarned: () -> Unit, onClosed: (shown: Boolean) -> Unit) {
            rewardedLoaded = false
            rewardedShown++
            if (rewardedIsEarned) onEarned()
            onClosed(true)
        }
    }

    private lateinit var context: Application
    private lateinit var provider: FakeProvider
    private lateinit var source: FakeTimeSource
    private lateinit var store: AdsStateStore
    private lateinit var guard: AdGuard
    private lateinit var entitlement: EntitlementManager
    private lateinit var bus: GameEventBus
    private lateinit var activity: Activity
    private lateinit var manager: AdManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        provider = FakeProvider()
        source = FakeTimeSource()
        val timeGuard = fakeTimeGuard(source)
        store = AdsStateStore(context)
        guard = AdGuard(timeGuard)
        entitlement = EntitlementManager()
        bus = GameEventBus()
        activity = mockk(relaxed = true) { every { applicationContext } returns context }
        val consent = mockk<ConsentManager>(relaxed = true)
        every { consent.gatherConsent(any(), any()) } answers { secondArg<(Boolean) -> Unit>().invoke(true) }
        manager = AdManager(
            provider, consent, entitlement, guard, store, timeGuard, bus,
            CoroutineScope(Dispatchers.Unconfined)
        )
        manager.start(activity)
        waitUntil { provider.interstitialReady && provider.rewardedReady }
    }

    private fun waitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "tempo esgotado" }
            Thread.sleep(10)
        }
    }

    private fun completeGames(count: Int) = runBlocking { repeat(count) { store.recordGameCompleted() } }

    /** Pede o interstitial como a tela de resultado faz; retorna se foi exibido e confirma que seguiu. */
    private fun requestInterstitial(event: InterstitialEvent = InterstitialEvent.RESULT_MENU): Boolean {
        val shownBefore = provider.interstitialsShown
        val continued = CompletableDeferred<Unit>()
        manager.showInterstitialIfEligible(activity, event) { continued.complete(Unit) }
        runBlocking { withTimeout(5_000) { continued.await() } }
        return provider.interstitialsShown > shownBefore
    }

    private fun reason() = runBlocking { manager.evaluateInterstitial(InterstitialEvent.RESULT_MENU) }

    private fun passCooldown() {
        source.elapsed += (GameConfig.INTERSTITIAL_MIN_COOLDOWN_SECONDS + 1) * 1000L
        source.wall += (GameConfig.INTERSTITIAL_MIN_COOLDOWN_SECONDS + 1) * 1000L
    }

    @Test
    fun newPlayersSeeNoInterstitialDuringTheGracePeriod() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES)
        assertEquals(SkipReason.NEW_USER_GRACE, reason())
        assertFalse(requestInterstitial())
    }

    @Test
    fun showsAfterTheGracePeriodAndNGames() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        assertNull(reason())
        assertTrue(requestInterstitial())
        assertEquals(1, provider.interstitialsShown)
    }

    @Test
    fun needsNMoreGamesBeforeTheNextOne() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        assertTrue(requestInterstitial())
        passCooldown()
        completeGames(GameConfig.INTERSTITIAL_EVERY_N_GAMES - 1)
        assertEquals(SkipReason.NOT_ENOUGH_GAMES, reason())
        completeGames(1)
        assertNull(reason())
    }

    @Test
    fun cooldownIsASafetyLockNotATrigger() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        assertTrue(requestInterstitial())
        completeGames(GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        assertEquals(SkipReason.COOLDOWN, reason())
        passCooldown()
        assertNull(reason())
    }

    @Test
    fun sessionLimitStopsInterstitials() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        repeat(GameConfig.INTERSTITIAL_MAX_PER_SESSION) {
            assertTrue(requestInterstitial())
            passCooldown()
            completeGames(GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        }
        assertEquals(SkipReason.SESSION_LIMIT, reason())
        assertFalse(requestInterstitial())
    }

    @Test
    fun neverWhenAdsWereRemoved() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        entitlement.debugSetOwnsNoAds(true)
        assertEquals(SkipReason.ADS_REMOVED, reason())
        assertFalse(requestInterstitial())
        entitlement.debugSetOwnsNoAds(false)
        assertNull(reason())
    }

    @Test
    fun neverDuringCeremoniesAndAlbumAndNotRightAfterOne() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        guard.enterProtectedScreen()
        assertEquals(SkipReason.PROTECTED_SCREEN, reason())
        assertFalse(requestInterstitial())

        guard.exitProtectedScreen()
        assertEquals(SkipReason.RECENT_BLOCKING_EVENT, reason())
        source.elapsed += (GameConfig.AD_BLOCK_AFTER_EVENT_SECONDS + 1) * 1000L
        source.wall += (GameConfig.AD_BLOCK_AFTER_EVENT_SECONDS + 1) * 1000L
        assertNull(reason())
    }

    @Test
    fun blockedRightAfterAReveal() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        guard.markReveal()
        assertEquals(SkipReason.RECENT_BLOCKING_EVENT, reason())
        assertFalse(requestInterstitial())
    }

    @Test
    fun blockedRightAfterAPurchase() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        guard.markPurchase()
        assertEquals(SkipReason.RECENT_BLOCKING_EVENT, reason())
    }

    @Test
    fun neverWaitsForAnAdThatIsNotLoaded() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        provider.autoLoad = false
        provider.interstitialLoaded = false
        assertEquals(SkipReason.NOT_LOADED, reason())
        assertFalse(requestInterstitial())
    }

    @Test
    fun anAdFailureNeverBlocksTheGame() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        manager.debugSimulateFailure = true
        assertEquals(SkipReason.FAILED_TO_SHOW, reason())
        assertFalse(requestInterstitial())
    }

    @Test
    fun completedGamesFromTheEventBusAreCounted() {
        repeat(3) {
            bus.emit(
                GameEvent.Completed(
                    boardUid = it.toLong(), difficulty = GameDifficulty.Easy, type = GameType.Default9x9,
                    timeSeconds = 100, mistakes = 0, livesLeft = 3, hintsUsed = 0, advancedHintsUsed = 0,
                    perfectGame = true, isDailyChallenge = false, isCustomPuzzle = false, completedAtMillis = 1L
                )
            )
        }
        waitUntil { runBlocking { store.load().completedGames } == 3 }
    }

    // ---------------- Rewarded ----------------

    @Test
    fun rewardedDeliversOnlyWhenTheAdIsCompleted() {
        var rewarded = 0
        var failure: RewardedFailure? = null
        provider.rewardedIsEarned = false
        manager.showRewarded(activity, RewardedPlacement.FREE_HINT, { rewarded++ }) { failure = it }
        waitUntil { failure != null }
        assertEquals(0, rewarded)
        assertEquals(RewardedFailure.NOT_COMPLETED, failure)
    }

    @Test
    fun rewardedDeliversOnceOnCompletionAndBlocksInterstitialsAfterwards() {
        completeGames(GameConfig.NEW_USER_AD_FREE_GAMES + GameConfig.INTERSTITIAL_EVERY_N_GAMES)
        var rewarded = 0
        manager.showRewarded(activity, RewardedPlacement.DOUBLE_SACHETS, { rewarded++ }) {}
        waitUntil { rewarded == 1 }
        assertEquals(1, rewarded)
        assertEquals(SkipReason.RECENT_BLOCKING_EVENT, reason())
    }

    @Test
    fun rewardedUnavailableGivesAFriendlyFailure() {
        provider.rewardedLoaded = false
        provider.autoLoad = false
        var failure: RewardedFailure? = null
        manager.showRewarded(activity, RewardedPlacement.RECOVER_LIFE, { error("nao deve premiar") }) { failure = it }
        waitUntil { failure != null }
        assertEquals(RewardedFailure.UNAVAILABLE, failure)
    }

    @Test
    fun rewardedHasADailyLimit() {
        repeat(GameConfig.REWARDED_MAX_PER_DAY) {
            var rewarded = 0
            provider.rewardedLoaded = true
            manager.showRewarded(activity, RewardedPlacement.STORE_SACHETS, { rewarded++ }) {}
            waitUntil { rewarded == 1 }
            waitUntil { runBlocking { store.load().rewardedToday } == it + 1 }
        }
        var failure: RewardedFailure? = null
        provider.rewardedLoaded = true
        manager.showRewarded(activity, RewardedPlacement.STORE_SACHETS, { error("limite") }) { failure = it }
        waitUntil { failure != null }
        assertEquals(RewardedFailure.LIMIT_REACHED, failure)
    }

    @Test
    fun rewardedFailureIsSimulatedWithoutShowingAnything() {
        manager.debugSimulateFailure = true
        var failure: RewardedFailure? = null
        manager.showRewarded(activity, RewardedPlacement.FREE_HINT, { error("falha") }) { failure = it }
        waitUntil { failure != null }
        assertEquals(RewardedFailure.FAILED, failure)
        assertEquals(0, provider.rewardedShown)
    }
}
