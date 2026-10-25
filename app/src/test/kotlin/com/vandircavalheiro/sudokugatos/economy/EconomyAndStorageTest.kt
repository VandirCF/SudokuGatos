package com.vandircavalheiro.sudokugatos.economy

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.database.model.EconomyEntry
import com.vandircavalheiro.sudokugatos.data.database.model.PawSeal
import com.vandircavalheiro.sudokugatos.data.storage.StickerGrant
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.fakeTimeGuard
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class EconomyAndStorageTest {
    private lateinit var db: AppDatabase
    private lateinit var economy: EconomyManager
    private lateinit var storage: StorageManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val timeGuard = fakeTimeGuard()
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        storage = StorageManager(db.retentionDao(), timeGuard)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun earningAndSpendingKeepsTheBalanceConsistent() = runBlocking {
        assertEquals(0, economy.balance(Currency.SACHET))
        economy.earn(Currency.SACHET, 120, EconomySource.GAMEPLAY)
        economy.earn(Currency.SACHET, 30, EconomySource.MONTHLY_CHALLENGE)
        economy.earn(Currency.GOLDEN, 5, EconomySource.GOLDEN_PURCHASE)

        val result = economy.spend(Currency.SACHET, 100, EconomySource.SPEND_LIFE)
        assertEquals(SpendResult.Success(50), result)
        assertEquals(50, economy.balance(Currency.SACHET))
        assertEquals(5, economy.balance(Currency.GOLDEN))
    }

    @Test
    fun balanceNeverGoesNegative() = runBlocking {
        economy.earn(Currency.SACHET, 40, EconomySource.GAMEPLAY)
        val result = economy.spend(Currency.SACHET, 100, EconomySource.SPEND_LIFE)
        assertEquals(SpendResult.Insufficient(balance = 40, missing = 60), result)
        assertEquals(40, economy.balance(Currency.SACHET))
        assertEquals(SpendResult.Invalid, economy.spend(Currency.SACHET, 0, EconomySource.SPEND_LIFE))
        assertEquals(EarnResult.Invalid, economy.earn(Currency.SACHET, -5, EconomySource.GAMEPLAY))
    }

    @Test
    fun concurrentSpendsCannotOverdraw() = runBlocking {
        economy.earn(Currency.SACHET, 100, EconomySource.GAMEPLAY)
        val results = (1..5).map { async { economy.spend(Currency.SACHET, 60, EconomySource.SPEND_LIFE) } }.awaitAll()
        assertEquals(1, results.count { it is SpendResult.Success })
        assertEquals(40, economy.balance(Currency.SACHET))
    }

    @Test
    fun idempotencyKeyGrantsOnlyOnce() = runBlocking {
        val first = economy.earn(Currency.SACHET, 25, EconomySource.GAMEPLAY, idempotencyKey = "game_reward:7")
        val second = economy.earn(Currency.SACHET, 25, EconomySource.GAMEPLAY, idempotencyKey = "game_reward:7")
        assertTrue(first is EarnResult.Granted)
        assertEquals(EarnResult.Duplicate, second)
        assertEquals(25, economy.balance(Currency.SACHET))
    }

    @Test
    fun entriesRecordSourceProvisionalAndPurchaseToken() = runBlocking {
        economy.earn(
            Currency.GOLDEN, 50, EconomySource.PREMIUM_BONUS,
            provisional = true, relatedPurchaseToken = "token-123"
        )
        val entry = db.economyDao().entries(Currency.GOLDEN.id).single()
        assertEquals("premium_bonus", entry.source)
        assertTrue(entry.provisional)
        assertEquals("token-123", entry.relatedPurchaseToken)
        assertTrue(entry.grantedAt > 0)
        assertTrue(entry.isValid())
    }

    @Test
    fun tamperedEntriesAreIgnored() = runBlocking {
        economy.earn(Currency.SACHET, 10, EconomySource.GAMEPLAY)
        val real = db.economyDao().entries(Currency.SACHET.id).single()
        db.economyDao().insert(real.copy(id = 0, amount = 999_999, idempotencyKey = "forged"))

        assertEquals(10, economy.balance(Currency.SACHET))
        assertEquals(1, economy.invalidEntryCount(Currency.SACHET))
        assertFalse(EconomyEntry.create("sachet", 1, "gameplay", false, null, 1L, null).copy(amount = 2).isValid())
    }

    @Test
    fun rewardIsGrantedOncePerGameWithPremiumPartSeparate() = runBlocking {
        val rewards = RewardManager(economy)
        val breakdown = rewards.calculate(
            com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty.Moderate, livesLeft = 3, premiumActive = true
        )
        assertEquals(25, breakdown.subtotal)
        assertEquals(6, breakdown.premiumPart)

        assertTrue(rewards.grant(gameUid = 9, breakdown = breakdown, premiumProvisional = true))
        assertFalse(rewards.grant(gameUid = 9, breakdown = breakdown, premiumProvisional = true))

        assertEquals(31, economy.balance(Currency.SACHET))
        val premium = db.economyDao().entries(Currency.SACHET.id).single { it.source == "premium_bonus" }
        assertEquals(6, premium.amount)
        assertTrue(premium.provisional)
    }

    @Test
    fun pawsAreGrantedOncePerDayAndMission() = runBlocking {
        val day = LocalDate.of(2026, 11, 3)
        assertTrue(storage.awardPaw("daily_challenge", day))
        assertFalse(storage.awardPaw("daily_challenge", day))
        assertTrue(storage.awardPaw("mission_2", day))
        assertTrue(storage.awardPaw("daily_challenge", day.plusDays(1)))
        assertTrue(storage.awardPaw("daily_challenge", LocalDate.of(2026, 12, 1)))

        assertEquals(3, storage.pawCount(YearMonth.of(2026, 11)))
        assertEquals(1, storage.pawCount(YearMonth.of(2026, 12)))
        assertTrue(storage.pawHistory().all { !it.provisional && it.source == "monthly_challenge" })
    }

    @Test
    fun tamperedPawsAreIgnored() = runBlocking {
        storage.awardPaw("daily_challenge", LocalDate.of(2026, 11, 3))
        val forged = PawSeal(day = "2026-11-04", month = "2026-11", missionId = "x", grantedAt = 1L, checksum = "bad")
        db.retentionDao().insertPaw(forged)
        assertEquals(1, storage.pawCount(YearMonth.of(2026, 11)))
    }

    @Test
    fun shinyStickerReplacesNormalAndNeverDuplicates() = runBlocking {
        assertEquals(StickerGrant.NEW, storage.awardSticker("2026-11", shiny = false))
        assertEquals(StickerGrant.ALREADY_OWNED, storage.awardSticker("2026-11", shiny = false))
        assertEquals(StickerGrant.UPGRADED_TO_SHINY, storage.awardSticker("2026-11", shiny = true))
        assertEquals(StickerGrant.ALREADY_OWNED, storage.awardSticker("2026-11", shiny = true))
        assertEquals(StickerGrant.ALREADY_OWNED, storage.awardSticker("2026-11", shiny = false))

        val owned = storage.stickers().single()
        assertTrue(owned.shiny)
        assertTrue(owned.isValid())
        assertFalse(owned.provisional)
        assertEquals("monthly_challenge", owned.source)
    }

    @Test
    fun albumRewardsAreClaimedOnce() = runBlocking {
        assertTrue(storage.claimAlbumReward("six_stickers"))
        assertFalse(storage.claimAlbumReward("six_stickers"))
        assertEquals(1, storage.albumRewards().size)
    }

    @Test
    fun debugResetClearsRetentionData() = runBlocking {
        storage.awardPaw("daily_challenge", LocalDate.of(2026, 11, 3))
        storage.awardSticker("2026-11", false)
        storage.claimAlbumReward("six_stickers")
        storage.resetAll()
        assertEquals(0, storage.pawHistory().size)
        assertEquals(0, storage.stickers().size)
        assertEquals(0, storage.albumRewards().size)
    }

    @Test
    fun anIdempotentSpendChargesOnlyOnce() = runBlocking {
        economy.earn(Currency.SACHET, 1_000, EconomySource.GAMEPLAY)
        val first = economy.spend(Currency.SACHET, 300, EconomySource.SPEND_THEME, idempotencyKey = "theme_purchase:x")
        val second = economy.spend(Currency.SACHET, 300, EconomySource.SPEND_THEME, idempotencyKey = "theme_purchase:x")
        assertTrue(first is SpendResult.Success)
        assertTrue(second is SpendResult.Success)
        assertEquals(700, economy.balance(Currency.SACHET))
        assertTrue(economy.hasEntry("theme_purchase:x"))
    }

    @Test
    fun revokeUpToNeverCreatesDebtAndIsIdempotent() = runBlocking {
        economy.earn(Currency.GOLDEN, 100, EconomySource.GOLDEN_PURCHASE)
        assertEquals(100, economy.revokeUpTo(Currency.GOLDEN, 250, "golden_refund:a"))
        assertEquals(0, economy.balance(Currency.GOLDEN))
        // sem saldo e repetido: nada acontece e nada fica negativo
        economy.earn(Currency.GOLDEN, 40, EconomySource.GOLDEN_PURCHASE)
        assertEquals(0, economy.revokeUpTo(Currency.GOLDEN, 250, "golden_refund:a"))
        assertEquals(40, economy.balance(Currency.GOLDEN))
        assertEquals(0, economy.revokeUpTo(Currency.GOLDEN, 0, "golden_refund:b"))
    }
}
