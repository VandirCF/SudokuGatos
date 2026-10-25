package com.vandircavalheiro.sudokugatos.gatil

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.FakeTimeSource
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.billing.AccessManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementStore
import com.vandircavalheiro.sudokugatos.billing.PremiumPlan
import com.vandircavalheiro.sudokugatos.billing.SimulatedAccessProvider
import com.vandircavalheiro.sudokugatos.billing.StarterPackManager
import com.vandircavalheiro.sudokugatos.billing.StarterPackRules
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.config.GameSettings
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.retention.RetentionState
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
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
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class StarterPackTest {
    private lateinit var db: AppDatabase
    private lateinit var economy: EconomyManager
    private lateinit var themes: ThemeManager
    private lateinit var provider: SimulatedAccessProvider
    private lateinit var entitlement: EntitlementManager
    private lateinit var manager: AccessManager
    private lateinit var storage: StorageManager
    private lateinit var retention: RetentionStore
    private lateinit var settings: GameSettings
    private lateinit var starter: StarterPackManager
    private lateinit var timeGuard: TimeGuard

    private val pack get() = settings.value.starterPack

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        timeGuard = TimeGuard(FakeTimeSource())
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        themes = ThemeManager(context)
        provider = SimulatedAccessProvider(timeGuard)
        entitlement = EntitlementManager()
        storage = StorageManager(db.retentionDao(), timeGuard)
        retention = RetentionStore(context)
        settings = GameSettings()
        manager = AccessManager(
            provider, EntitlementStore(context), entitlement, themes, economy, timeGuard, AdGuard(timeGuard),
            CoroutineScope(Dispatchers.Unconfined), settings
        )
        starter = StarterPackManager(retention, entitlement, manager, settings, timeGuard)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun refresh() = runBlocking { manager.refresh() }
    private fun sachets() = runBlocking { economy.balance(Currency.SACHET) }
    private fun golden() = runBlocking { economy.balance(Currency.GOLDEN) }
    private fun owned() = runBlocking { themes.ownedIds.first() }
    private fun buy() {
        provider.launchStarterPackSimulated()
        refresh()
    }

    @Test
    fun thePackDeliversEverythingOnceAndNeverPawsOrStickers() {
        buy()

        assertTrue(entitlement.ownsStarterPack.value)
        assertTrue(entitlement.ownsNoAds.value)
        assertTrue(entitlement.adsRemoved.value)
        assertFalse(entitlement.isPremiumActive.value)
        assertEquals(pack.sachets, sachets())
        assertEquals(pack.goldenSachets, golden())
        assertTrue(pack.themeId in owned())
        assertEquals(ThemeCatalog.WHITE, pack.themeId)
        // nada de patinhas, figurinhas ou recompensas do Álbum
        assertEquals(0, runBlocking { storage.pawCount(YearMonth.of(2026, 11)) })
        assertEquals(0, runBlocking { storage.pawHistory().size })
        assertEquals(0, runBlocking { storage.stickers().size })
        assertEquals(0, runBlocking { storage.albumRewards().size })
        // não concede +25% nem épicos (isso é do Premium)
        assertFalse(ThemeCatalog.BENGAL in owned())
    }

    @Test
    fun checkingAgainNeverGrantsTwice() {
        buy()
        refresh()
        refresh()
        assertEquals(pack.sachets, sachets())
        assertEquals(pack.goldenSachets, golden())
        val entries = runBlocking { db.economyDao().entries(Currency.GOLDEN.id) }.filter { it.source == "starter_pack" }
        assertEquals(1, entries.size)
        assertFalse(entries.single().provisional)
        assertNotNull(entries.single().relatedPurchaseToken)
    }

    @Test
    fun aRefundTakesBackOnlyWhatIsLeftAndTurnsAdsOnAgain() {
        buy()
        runBlocking { economy.spend(Currency.SACHET, 500, EconomySource.SPEND_THEME) }
        runBlocking { economy.earn(Currency.SACHET, 40, EconomySource.GAMEPLAY) }
        assertEquals(pack.sachets - 500 + 40, sachets())

        provider.refundStarterPack()
        refresh()

        assertFalse(entitlement.ownsStarterPack.value)
        assertFalse(entitlement.ownsNoAds.value)
        assertFalse(entitlement.adsRemoved.value)
        // o pacote inteiro volta, limitado ao saldo existente (nunca negativo)
        assertEquals(0, golden())
        assertEquals(0, sachets())
        // o tema comprado no pacote fica com o jogador (na dúvida, favorece o jogador)
        assertTrue(pack.themeId in owned())
        refresh()
        assertTrue(sachets() >= 0)
    }

    @Test
    fun aRefundNeverCreatesDebt() {
        buy()
        runBlocking {
            economy.spend(Currency.SACHET, pack.sachets, EconomySource.SPEND_THEME)
            economy.spend(Currency.GOLDEN, pack.goldenSachets, EconomySource.SPEND_THEME)
        }
        provider.refundStarterPack()
        refresh()
        assertEquals(0, sachets())
        assertEquals(0, golden())
    }

    @Test
    fun theNoAdsStateSurvivesWhenThePlayerAlsoOwnsNoAds() {
        provider.launchNoAdsSimulated()
        buy()
        provider.refundStarterPack()
        refresh()
        assertTrue(entitlement.ownsNoAds.value)
        assertTrue(entitlement.adsRemoved.value)
    }

    @Test
    fun thePremiumPathIsUntouchedByTheStarterPack() {
        buy()
        provider.subscribe(PremiumPlan.MONTHLY)
        refresh()
        assertTrue(entitlement.isPremiumActive.value)
        assertTrue(ThemeCatalog.BENGAL in owned())
        provider.refundStarterPack()
        refresh()
        // o Premium continua sem anúncios
        assertTrue(entitlement.adsRemoved.value)
        assertTrue(ThemeCatalog.BENGAL in owned())
    }

    // ---- quando a oferta aparece

    private val today = LocalDate.of(2026, 11, 3)
    private val ready = RetentionState(completedTotal = GameConfig.STARTER_PACK_MIN_GAMES)

    private fun eligible(
        state: RetentionState = ready, noAds: Boolean = false, premium: Boolean = false,
        owns: Boolean = false, day: LocalDate = today
    ) = StarterPackRules.isEligible(state, pack, noAds, premium, owns, day)

    @Test
    fun theOfferNeedsAFewCompletedGames() {
        assertFalse(eligible(RetentionState(completedTotal = GameConfig.STARTER_PACK_MIN_GAMES - 1)))
        assertTrue(eligible())
    }

    @Test
    fun theOfferHidesForOwnersOfNoAdsPremiumOrThePackItself() {
        assertFalse(eligible(noAds = true))
        assertFalse(eligible(premium = true))
        assertFalse(eligible(owns = true))
    }

    @Test
    fun theOfferWindowIsRealAndEndsAfterTheConfiguredDays() {
        val viewed = ready.copy(starterPackFirstViewDay = today.toString(), starterPackViews = 1)
        assertTrue(eligible(viewed, day = today.plusDays(pack.windowDays.toLong())))
        assertFalse(eligible(viewed, day = today.plusDays(pack.windowDays + 1L)))
    }

    @Test
    fun theDialogOpensAtMostOncePerDayAndAFewTimesInTotal() {
        assertTrue(StarterPackRules.shouldAutoShow(ready, pack, today))
        val seenToday = ready.copy(starterPackLastViewDay = today.toString(), starterPackViews = 1)
        assertFalse(StarterPackRules.shouldAutoShow(seenToday, pack, today))
        assertTrue(StarterPackRules.shouldAutoShow(seenToday, pack, today.plusDays(1)))
        val exhausted = ready.copy(starterPackViews = pack.maxViews)
        assertFalse(StarterPackRules.shouldAutoShow(exhausted, pack, today.plusDays(5)))
    }

    @Test
    fun theManagerOffersOnlyWhenEligibleAndTracksViews() {
        assertNull(runBlocking { starter.offer.first() })
        runBlocking { retention.update { it.copy(completedTotal = GameConfig.STARTER_PACK_MIN_GAMES) } }
        runBlocking { manager.refreshProducts() }
        val offer = runBlocking { starter.offer.first() }!!
        assertEquals(pack.sachets, offer.sachets)
        assertEquals("R$ 19,99", offer.priceText)
        assertTrue(offer.autoShow)

        runBlocking { starter.markViewed() }
        val after = runBlocking { starter.offer.first() }!!
        assertFalse(after.autoShow)
        assertEquals(1, runBlocking { retention.read().starterPackViews })

        buy()
        assertNull(runBlocking { starter.offer.first() })
    }
}
