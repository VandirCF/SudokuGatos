package com.vandircavalheiro.sudokugatos.gatil

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.FakeTimeSource
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.billing.AccessManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementMessageKind
import com.vandircavalheiro.sudokugatos.billing.EntitlementStore
import com.vandircavalheiro.sudokugatos.billing.PremiumPlan
import com.vandircavalheiro.sudokugatos.billing.PremiumState
import com.vandircavalheiro.sudokugatos.billing.SimulatedAccessProvider
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.ComparisonCounter
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.economy.RewardManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AccessManagerTest {
    private lateinit var db: AppDatabase
    private lateinit var economy: EconomyManager
    private lateinit var themes: ThemeManager
    private lateinit var store: EntitlementStore
    private lateinit var provider: SimulatedAccessProvider
    private lateinit var entitlement: EntitlementManager
    private lateinit var manager: AccessManager
    private lateinit var storage: StorageManager
    private lateinit var clock: FakeTimeSource

    private val epics = listOf(ThemeCatalog.BENGAL, ThemeCatalog.RUSSIAN_BLUE)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        clock = FakeTimeSource()
        val timeGuard = TimeGuard(clock)
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        themes = ThemeManager(context)
        store = EntitlementStore(context)
        provider = SimulatedAccessProvider(timeGuard)
        entitlement = EntitlementManager()
        storage = StorageManager(db.retentionDao(), timeGuard)
        manager = AccessManager(
            provider, store, entitlement, themes, economy, timeGuard, AdGuard(timeGuard),
            CoroutineScope(Dispatchers.Unconfined)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun refresh() = runBlocking { manager.refresh() }
    private fun owned() = runBlocking { themes.ownedIds.first() }
    private fun provisionalThemes() = runBlocking { themes.provisionalIds.first() }
    private fun golden() = runBlocking { economy.balance(Currency.GOLDEN) }
    private fun sachets() = runBlocking { economy.balance(Currency.SACHET) }
    private fun advanceDays(days: Long) {
        clock.elapsed += days * 24L * 60 * 60 * 1000
    }

    private fun subscribe(plan: PremiumPlan) {
        provider.subscribe(plan)
        refresh()
    }

    private fun message() = entitlement.pendingMessage.value

    @Test
    fun noAdsRemovesAdsButGivesNothingElse() {
        provider.launchNoAdsSimulated()
        refresh()

        assertTrue(entitlement.ownsNoAds.value)
        assertTrue(entitlement.adsRemoved.value)
        assertFalse(entitlement.isPremiumActive.value)
        assertEquals(PremiumState.NEVER_SUBSCRIBED, entitlement.premiumState.value)
        assertTrue(epics.none { it in owned() })
        assertEquals(0, golden())
        assertFalse(entitlement.premiumProvisional.value)
    }

    @Test
    fun theYearlyTrialGrantsProvisionalEpicsAndBonus() {
        subscribe(PremiumPlan.YEARLY)

        assertEquals(PremiumState.TRIAL, entitlement.premiumState.value)
        assertTrue(entitlement.isPremiumActive.value)
        assertTrue(entitlement.adsRemoved.value)
        assertTrue(entitlement.premiumProvisional.value)
        assertTrue(epics.all { it in owned() })
        assertEquals(epics.toSet(), provisionalThemes())
        assertEquals(PremiumPlan.YEARLY.goldenBonus, golden())
        val entry = runBlocking { db.economyDao().entries(Currency.GOLDEN.id) }.single()
        assertEquals("premium_cycle_bonus", entry.source)
        assertTrue(entry.provisional)
        assertNotNull(entry.relatedPurchaseToken)
    }

    @Test
    fun onlyTheYearlyPlanOffersTheTrialAndOnlyOnce() {
        val products = runBlocking { provider.products() }
        assertTrue(products.getValue(GameConfig.BASE_PLAN_YEARLY).trialAvailable)
        assertFalse(products.getValue(GameConfig.BASE_PLAN_MONTHLY).trialAvailable)

        subscribe(PremiumPlan.YEARLY)
        provider.endTrialUnpaid()
        refresh()
        assertFalse(runBlocking { provider.products() }.getValue(GameConfig.BASE_PLAN_YEARLY).trialAvailable)
    }

    @Test
    fun aTrialEndingWithoutChargeRevertsEverythingFromPremiumAndOnlyThat() {
        runBlocking {
            economy.earn(Currency.GOLDEN, 100, EconomySource.GOLDEN_PURCHASE)
            economy.earn(Currency.SACHET, 300, EconomySource.GAMEPLAY)
            storage.awardPaw("daily_challenge", java.time.LocalDate.of(2026, 11, 3))
            storage.awardSticker("2026-11", shiny = false)
            storage.claimAlbumReward("six_stickers")
            themes.unlock(ThemeCatalog.WHITE)
        }
        subscribe(PremiumPlan.YEARLY)
        // durante o teste, uma figurinha ganha jogando
        runBlocking { storage.awardSticker("2026-12", shiny = true) }
        assertEquals(100 + PremiumPlan.YEARLY.goldenBonus, golden())

        provider.endTrialUnpaid()
        refresh()

        assertEquals(PremiumState.TRIAL_ENDED_UNPAID, entitlement.premiumState.value)
        assertFalse(entitlement.isPremiumActive.value)
        assertFalse(entitlement.adsRemoved.value)
        assertTrue(epics.none { it in owned() })
        assertTrue(ThemeCatalog.WHITE in owned())
        assertEquals(100, golden())
        assertEquals(300, sachets())
        // patinhas, figurinhas e recompensas do Álbum permanecem
        assertEquals(1, runBlocking { storage.pawCount(YearMonth.of(2026, 11)) })
        assertEquals(2, runBlocking { storage.stickers().size })
        assertEquals(1, runBlocking { storage.albumRewards().size })

        val msg = message()!!
        assertEquals(EntitlementMessageKind.TRIAL_ENDED, msg.kind)
        assertEquals(epics.toSet(), msg.removedThemeIds.toSet())
        assertEquals(PremiumPlan.YEARLY.goldenBonus, msg.removedGolden)
    }

    @Test
    fun theReversalIsIdempotentAndTheMessageAppearsOnce() {
        subscribe(PremiumPlan.YEARLY)
        provider.endTrialUnpaid()
        refresh()
        runBlocking { economy.earn(Currency.GOLDEN, 40, EconomySource.GOLDEN_PURCHASE) }
        runBlocking { manager.dismissMessage() }
        refresh()
        refresh()

        assertEquals(40, golden())
        assertNull(message())
    }

    @Test
    fun theReversalNeverCreatesDebt() {
        subscribe(PremiumPlan.YEARLY)
        // o jogador gastou quase todo o bônus antes do fim do teste
        runBlocking { economy.spend(Currency.GOLDEN, 600, EconomySource.SPEND_THEME) }
        assertEquals(100, golden())

        provider.endTrialUnpaid()
        refresh()

        assertEquals(0, golden())
        assertEquals(100, message()!!.removedGolden)
    }

    @Test
    fun theFirstPaidMonthMakesEverythingPermanent() {
        subscribe(PremiumPlan.YEARLY)
        provider.endTrialPaid()
        refresh()
        assertTrue(entitlement.premiumProvisional.value)

        advanceDays((GameConfig.YEARLY_TRIAL_DAYS + GameConfig.PREMIUM_PROMOTION_DELAY_DAYS + 1).toLong())
        refresh()

        assertFalse(entitlement.premiumProvisional.value)
        assertTrue(provisionalThemes().isEmpty())
        assertTrue(epics.all { it in owned() })
        val entry = runBlocking { db.economyDao().entries(Currency.GOLDEN.id) }.single()
        assertFalse(entry.provisional)
        assertTrue(entry.isValid())
    }

    @Test
    fun expiringAfterAPaidCycleKeepsEverything() {
        runBlocking { storage.awardSticker("2026-11", shiny = false) }
        subscribe(PremiumPlan.MONTHLY)
        advanceDays(31)
        refresh()
        provider.expire()
        refresh()

        assertEquals(PremiumState.EXPIRED, entitlement.premiumState.value)
        assertFalse(entitlement.isPremiumActive.value)
        assertFalse(entitlement.adsRemoved.value)
        assertTrue(epics.all { it in owned() })
        assertEquals(PremiumPlan.MONTHLY.goldenBonus, golden())
        assertEquals(1, runBlocking { storage.stickers().size })
        assertEquals(EntitlementMessageKind.EXPIRED, message()!!.kind)
        assertFalse(message()!!.hasNoAds)
    }

    @Test
    fun expiringKeepsTheAdFreeStateForNoAdsOwners() {
        provider.launchNoAdsSimulated()
        subscribe(PremiumPlan.MONTHLY)
        advanceDays(31)
        refresh()
        provider.expire()
        refresh()

        assertEquals(PremiumState.EXPIRED, entitlement.premiumState.value)
        assertTrue(entitlement.adsRemoved.value)
        assertTrue(message()!!.hasNoAds)
    }

    @Test
    fun aRefundedFirstPaymentRevertsLikeATrialWithoutCharge() {
        subscribe(PremiumPlan.MONTHLY)
        provider.refundCycle(1)
        refresh()

        assertEquals(PremiumState.REFUNDED, entitlement.premiumState.value)
        assertTrue(epics.none { it in owned() })
        assertEquals(0, golden())
        assertEquals(EntitlementMessageKind.REFUNDED, message()!!.kind)
        assertEquals(PremiumPlan.MONTHLY.goldenBonus, message()!!.removedGolden)
    }

    @Test
    fun aRefundedLaterCycleRevertsOnlyThatCyclesGains() {
        subscribe(PremiumPlan.MONTHLY)
        advanceDays(31)
        provider.renew()
        refresh()
        assertEquals(PremiumPlan.MONTHLY.goldenBonus * 2, golden())

        provider.refundCycle(2)
        refresh()

        assertEquals(PremiumPlan.MONTHLY.goldenBonus, golden())
        assertTrue(epics.all { it in owned() })
        assertEquals(EntitlementMessageKind.REFUNDED, message()!!.kind)
        // repetir não debita de novo
        refresh()
        assertEquals(PremiumPlan.MONTHLY.goldenBonus, golden())
    }

    @Test
    fun theCycleBonusIsGrantedOncePerCycle() {
        subscribe(PremiumPlan.MONTHLY)
        refresh()
        refresh()
        assertEquals(PremiumPlan.MONTHLY.goldenBonus, golden())

        advanceDays(31)
        provider.renew()
        refresh()
        refresh()
        assertEquals(PremiumPlan.MONTHLY.goldenBonus * 2, golden())
    }

    @Test
    fun onHoldSuspendsBenefitsButRevertsNothing() {
        subscribe(PremiumPlan.MONTHLY)
        provider.enterHold()
        refresh()

        assertEquals(PremiumState.ON_HOLD, entitlement.premiumState.value)
        assertFalse(entitlement.isPremiumActive.value)
        assertFalse(entitlement.adsRemoved.value)
        assertTrue(epics.all { it in owned() })
        assertEquals(PremiumPlan.MONTHLY.goldenBonus, golden())
        assertNull(message())

        provider.recover()
        refresh()
        assertEquals(PremiumState.ACTIVE, entitlement.premiumState.value)
        assertTrue(entitlement.adsRemoved.value)
    }

    @Test
    fun gracePeriodAndCanceledRenewalKeepBenefits() {
        subscribe(PremiumPlan.MONTHLY)
        provider.enterGrace()
        refresh()
        assertEquals(PremiumState.GRACE_PERIOD, entitlement.premiumState.value)
        assertTrue(entitlement.isPremiumActive.value)

        provider.cancelRenewal()
        refresh()
        assertEquals(PremiumState.CANCELED_ACTIVE, entitlement.premiumState.value)
        assertTrue(entitlement.adsRemoved.value)
    }

    @Test
    fun cancelingDuringTheTrialStillEndsWithTheReversal() {
        subscribe(PremiumPlan.YEARLY)
        provider.cancelRenewal()
        refresh()
        assertEquals(PremiumState.CANCELED_ACTIVE, entitlement.premiumState.value)
        assertTrue(epics.all { it in owned() })

        provider.endTrialUnpaid()
        refresh()
        assertEquals(PremiumState.TRIAL_ENDED_UNPAID, entitlement.premiumState.value)
        assertTrue(epics.none { it in owned() })
    }

    @Test
    fun resubscribingAfterAReversalGrantsAgain() {
        subscribe(PremiumPlan.YEARLY)
        provider.endTrialUnpaid()
        refresh()
        assertEquals(0, golden())

        subscribe(PremiumPlan.MONTHLY)

        assertEquals(PremiumState.ACTIVE, entitlement.premiumState.value)
        assertTrue(epics.all { it in owned() })
        assertEquals(PremiumPlan.MONTHLY.goldenBonus, golden())
    }

    @Test
    fun aRefundedNoAdsOnlyBringsInterstitialsBack() {
        provider.launchNoAdsSimulated()
        subscribe(PremiumPlan.MONTHLY)
        provider.refundNoAds()
        refresh()

        assertFalse(entitlement.ownsNoAds.value)
        assertTrue(entitlement.adsRemoved.value) // Premium ativo continua sem anúncios
        assertTrue(epics.all { it in owned() })
        assertNull(message())
    }

    @Test
    fun theStateSurvivesRestartingTheApp() {
        subscribe(PremiumPlan.YEARLY)
        val context = ApplicationProvider.getApplicationContext<Application>()
        val record = runBlocking { store.load() }
        assertEquals(PremiumState.TRIAL, record.lastState)
        assertTrue(record.everSubscribed)
        assertFalse(record.promoted)
        assertNotNull(record.token)
        assertNotNull(context)
    }

    @Test
    fun thePretinhoFollowsTheProvisionalStateOfItsCats() {
        runBlocking {
            listOf(ThemeCatalog.WHITE, ThemeCatalog.SIAMESE, ThemeCatalog.TUXEDO, ThemeCatalog.CALICO).forEach { themes.unlock(it) }
        }
        assertFalse(ThemeCatalog.PRETINHO in owned())

        subscribe(PremiumPlan.YEARLY)
        assertTrue(ThemeCatalog.PRETINHO in owned())
        assertTrue(ThemeCatalog.PRETINHO in provisionalThemes())

        provider.endTrialUnpaid()
        refresh()
        assertFalse(ThemeCatalog.PRETINHO in owned())
        assertTrue(ThemeCatalog.PRETINHO in message()!!.removedThemeIds)
    }

    @Test
    fun thePretinhoStaysWhenAllItsCatsArePermanent() {
        runBlocking {
            listOf(ThemeCatalog.WHITE, ThemeCatalog.SIAMESE, ThemeCatalog.TUXEDO, ThemeCatalog.CALICO).forEach { themes.unlock(it) }
        }
        subscribe(PremiumPlan.MONTHLY)
        advanceDays(31)
        refresh()
        provider.expire()
        refresh()

        assertTrue(ThemeCatalog.PRETINHO in owned())
        assertTrue(provisionalThemes().isEmpty())
    }

    @Test
    fun theActiveThemeFallsBackToTheLastUsedOneWhenItIsRemoved() {
        runBlocking { themes.unlock(ThemeCatalog.WHITE) }
        runBlocking { themes.select(ThemeCatalog.WHITE) }
        subscribe(PremiumPlan.YEARLY)
        runBlocking { themes.select(ThemeCatalog.BENGAL) }
        assertEquals(ThemeCatalog.BENGAL, runBlocking { themes.activeTheme.first() }.id)

        provider.endTrialUnpaid()
        refresh()

        assertEquals(ThemeCatalog.WHITE, runBlocking { themes.activeTheme.first() }.id)
    }

    @Test
    fun thePlusTwentyFivePercentPartIsProvisionalAndRevertedWithTheTrial() {
        val rewards = RewardManager(economy, entitlement, object : ComparisonCounter {
            override suspend fun shouldShowComparison(frequency: Int) = false
        })
        subscribe(PremiumPlan.YEARLY)
        val breakdown = rewards.calculate(GameDifficulty.Moderate, livesLeft = 3)
        assertEquals(6, breakdown.premiumPart)
        runBlocking { rewards.grant(gameUid = 1, breakdown = breakdown) }
        assertEquals(breakdown.total, sachets())
        val parcel = runBlocking { db.economyDao().entries(Currency.SACHET.id) }.single { it.source == "premium_bonus" }
        assertTrue(parcel.provisional)

        provider.endTrialUnpaid()
        refresh()

        assertEquals(breakdown.commonPart, sachets())
        assertEquals(6, message()!!.removedSachets)
    }

    @Test
    fun noAdsDoesNotGiveThePlusTwentyFivePercent() {
        val rewards = RewardManager(economy, entitlement, object : ComparisonCounter {
            override suspend fun shouldShowComparison(frequency: Int) = true
        })
        provider.launchNoAdsSimulated()
        refresh()
        assertEquals(0, rewards.calculate(GameDifficulty.Moderate, livesLeft = 3).premiumPart)
    }

    @Test
    fun theComparisonShowsOnlyWithoutPremiumAndEveryThirdGame() {
        val rewards = RewardManager(economy, entitlement, store)
        val breakdown = rewards.calculate(GameDifficulty.Hard, livesLeft = 3)
        val shown = (1..6).map { runBlocking { rewards.premiumComparison(breakdown) } }
        assertEquals(listOf(false, false, true, false, false, true), shown.map { it != null })
        val comparison = shown[2]!!
        assertEquals(breakdown.subtotal + Math.round(breakdown.subtotal * GameConfig.PREMIUM_SACHET_BONUS).toInt(), comparison.sachetsWithPremium)
        assertFalse(comparison.hasNoAds)

        subscribe(PremiumPlan.MONTHLY)
        assertNull(runBlocking { rewards.premiumComparison(breakdown) })
    }

    @Test
    fun theComparisonMentionsTheEpicCatsForNoAdsOwners() {
        val rewards = RewardManager(economy, entitlement, object : ComparisonCounter {
            override suspend fun shouldShowComparison(frequency: Int) = true
        })
        provider.launchNoAdsSimulated()
        refresh()
        val comparison = runBlocking { rewards.premiumComparison(rewards.calculate(GameDifficulty.Easy, livesLeft = 3)) }!!
        assertTrue(comparison.hasNoAds)
    }

    @Test
    fun purchasingNeverTouchesPawsStickersOrTheAlbum() {
        runBlocking { storage.awardSticker("2026-11", shiny = false) }
        provider.launchNoAdsSimulated()
        subscribe(PremiumPlan.YEARLY)
        provider.endTrialUnpaid()
        refresh()
        provider.refundNoAds()
        refresh()

        assertEquals(1, runBlocking { storage.stickers().size })
        assertEquals(0, runBlocking { storage.pawHistory().size })
        assertEquals(0, runBlocking { storage.albumRewards().size })
    }
}
