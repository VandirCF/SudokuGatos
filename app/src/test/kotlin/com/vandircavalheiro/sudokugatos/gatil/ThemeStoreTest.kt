package com.vandircavalheiro.sudokugatos.gatil

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.economy.SpendResult
import com.vandircavalheiro.sudokugatos.fakeTimeGuard
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemePurchaseResult
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ThemeStoreTest {
    private lateinit var db: AppDatabase
    private lateinit var economy: EconomyManager
    private lateinit var themes: ThemeManager
    private lateinit var store: ThemeStore
    private lateinit var storage: StorageManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val timeGuard = fakeTimeGuard()
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        themes = ThemeManager(context)
        store = ThemeStore(economy, themes, AdGuard(timeGuard))
        storage = StorageManager(db.retentionDao(), timeGuard)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun owned() = runBlocking { themes.ownedIds.first() }

    @Test
    fun aGateiroThemeIsBoughtWithSachetsAndPersists() = runBlocking {
        economy.earn(Currency.SACHET, GameConfig.THEME_PRICE_GATEIRO_SACHETS + 50, EconomySource.GAMEPLAY)

        assertEquals(ThemePurchaseResult.Success, store.purchase(ThemeCatalog.WHITE))

        assertTrue(ThemeCatalog.WHITE in owned())
        assertEquals(50, economy.balance(Currency.SACHET))
        themes.select(ThemeCatalog.WHITE)
        assertEquals(ThemeCatalog.WHITE, themes.activeTheme.first().id)
    }

    @Test
    fun aSpecialThemeIsBoughtOnlyWithGoldenSachets() = runBlocking {
        economy.earn(Currency.SACHET, 100_000, EconomySource.GAMEPLAY)
        val withSachets = store.purchase(ThemeCatalog.TUXEDO)
        assertEquals(
            ThemePurchaseResult.Insufficient(Currency.GOLDEN, GameConfig.THEME_PRICE_ESPECIAL_GOLDEN),
            withSachets
        )
        assertFalse(ThemeCatalog.TUXEDO in owned())

        economy.earn(Currency.GOLDEN, GameConfig.THEME_PRICE_ESPECIAL_GOLDEN, EconomySource.GOLDEN_PURCHASE)
        assertEquals(ThemePurchaseResult.Success, store.purchase(ThemeCatalog.TUXEDO))
        assertTrue(ThemeCatalog.TUXEDO in owned())
        assertEquals(0, economy.balance(Currency.GOLDEN))
        assertEquals(100_000, economy.balance(Currency.SACHET))
    }

    @Test
    fun aGateiroThemeCannotBeBoughtWithGoldenSachets() = runBlocking {
        economy.earn(Currency.GOLDEN, 100_000, EconomySource.GOLDEN_PURCHASE)
        val result = store.purchase(ThemeCatalog.SIAMESE)
        assertTrue(result is ThemePurchaseResult.Insufficient && result.currency == Currency.SACHET)
        assertFalse(ThemeCatalog.SIAMESE in owned())
        assertEquals(100_000, economy.balance(Currency.GOLDEN))
    }

    @Test
    fun insufficientBalanceReportsHowMuchIsMissingAndChargesNothing() = runBlocking {
        economy.earn(Currency.SACHET, 800, EconomySource.GAMEPLAY)
        val result = store.purchase(ThemeCatalog.WHITE)
        assertEquals(
            ThemePurchaseResult.Insufficient(Currency.SACHET, GameConfig.THEME_PRICE_GATEIRO_SACHETS - 800),
            result
        )
        assertEquals(800, economy.balance(Currency.SACHET))
        assertFalse(ThemeCatalog.WHITE in owned())
    }

    @Test
    fun collectionAndFreeThemesCannotBeBought() = runBlocking {
        economy.earn(Currency.SACHET, 100_000, EconomySource.GAMEPLAY)
        economy.earn(Currency.GOLDEN, 100_000, EconomySource.GOLDEN_PURCHASE)
        assertEquals(ThemePurchaseResult.NotPurchasable, store.purchase(ThemeCatalog.PRETINHO))
        assertEquals(ThemePurchaseResult.NotPurchasable, store.purchase(ThemeCatalog.ORANGE))
        assertEquals(ThemePurchaseResult.NotPurchasable, store.purchase("tema_inexistente"))
    }

    @Test
    fun buyingTwiceNeverChargesTwice() = runBlocking {
        economy.earn(Currency.SACHET, GameConfig.THEME_PRICE_GATEIRO_SACHETS * 2, EconomySource.GAMEPLAY)
        assertEquals(ThemePurchaseResult.Success, store.purchase(ThemeCatalog.SIAMESE))
        assertEquals(ThemePurchaseResult.AlreadyOwned, store.purchase(ThemeCatalog.SIAMESE))
        assertEquals(GameConfig.THEME_PRICE_GATEIRO_SACHETS, economy.balance(Currency.SACHET))
    }

    @Test
    fun aPaidButUnlockedThemeIsReleasedWithoutChargingAgain() = runBlocking {
        // simula o app fechando entre cobrar e liberar o tema
        economy.earn(Currency.SACHET, GameConfig.THEME_PRICE_GATEIRO_SACHETS, EconomySource.GAMEPLAY)
        val charged = economy.spend(
            Currency.SACHET, GameConfig.THEME_PRICE_GATEIRO_SACHETS, EconomySource.SPEND_THEME,
            idempotencyKey = "theme_purchase:${ThemeCatalog.WHITE}"
        )
        assertTrue(charged is SpendResult.Success)
        assertFalse(ThemeCatalog.WHITE in owned())

        store.reconcile()

        assertTrue(ThemeCatalog.WHITE in owned())
        assertEquals(0, economy.balance(Currency.SACHET))
        // comprar de novo também não cobra nada
        assertEquals(ThemePurchaseResult.AlreadyOwned, store.purchase(ThemeCatalog.WHITE))
        assertEquals(0, economy.balance(Currency.SACHET))
    }

    @Test
    fun pretinhoProgressCountsTheAdoptedCatsAndUnlocksAtEight() = runBlocking {
        assertEquals(2 to 8, store.adoptedProgress(owned()))
        ThemeCatalog.collectable.drop(2).forEach { themes.unlock(it.id) }
        assertEquals(8 to 8, store.adoptedProgress(owned()))
        assertTrue(ThemeCatalog.PRETINHO in owned())
    }

    @Test
    fun noPurchaseTouchesPawsOrStickers() = runBlocking {
        economy.earn(Currency.SACHET, 5_000, EconomySource.GAMEPLAY)
        economy.earn(Currency.GOLDEN, 5_000, EconomySource.GOLDEN_PURCHASE)
        store.purchase(ThemeCatalog.WHITE)
        store.purchase(ThemeCatalog.TUXEDO)

        assertEquals(0, storage.pawCount(YearMonth.of(2026, 11)))
        assertEquals(0, storage.pawHistory().size)
        assertEquals(0, storage.stickers().size)
        assertEquals(0, storage.albumRewards().size)
    }

    @Test
    fun epicThemesCostMoreThanSpecialAndAreBoughtWithGoldenSachets() = runBlocking {
        assertEquals(350, GameConfig.THEME_PRICE_ESPECIAL_GOLDEN)
        assertEquals(500, GameConfig.THEME_PRICE_EPICO_GOLDEN)
        economy.earn(Currency.SACHET, 100_000, EconomySource.GAMEPLAY)
        economy.earn(Currency.GOLDEN, GameConfig.THEME_PRICE_EPICO_GOLDEN - 1, EconomySource.GOLDEN_PURCHASE)
        assertEquals(ThemePurchaseResult.Insufficient(Currency.GOLDEN, 1), store.purchase(ThemeCatalog.NALA))
        economy.earn(Currency.GOLDEN, 1, EconomySource.GOLDEN_PURCHASE)
        assertEquals(ThemePurchaseResult.Success, store.purchase(ThemeCatalog.NALA))
        assertEquals(ThemePurchaseResult.AlreadyOwned, store.purchase(ThemeCatalog.NALA))
        assertEquals(0, economy.balance(Currency.GOLDEN))
    }
}
