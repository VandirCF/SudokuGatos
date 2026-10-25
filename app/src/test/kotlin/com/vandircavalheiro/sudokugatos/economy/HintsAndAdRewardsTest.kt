package com.vandircavalheiro.sudokugatos.economy

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.fakeTimeGuard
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
class HintsAndAdRewardsTest {
    private lateinit var db: AppDatabase
    private lateinit var economy: EconomyManager
    private lateinit var hints: HintsManager
    private lateinit var rewards: RewardManager
    private lateinit var storage: StorageManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val timeGuard = fakeTimeGuard()
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        hints = HintsManager(economy)
        rewards = RewardManager(economy)
        storage = StorageManager(db.retentionDao(), timeGuard)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun initialHintStockIsGrantedOnlyOnce() = runBlocking {
        hints.grantInitialStockOnce()
        hints.grantInitialStockOnce()
        assertEquals(GameConfig.INITIAL_HINT_STOCK, economy.balance(Currency.HINT))
    }

    @Test
    fun usingAHintConsumesTheStockAndNeverGoesNegative() = runBlocking {
        economy.earn(Currency.HINT, 1, EconomySource.GAMEPLAY)
        assertTrue(hints.useOne() is SpendResult.Success)
        assertTrue(hints.useOne() is SpendResult.Insufficient)
        assertEquals(0, economy.balance(Currency.HINT))
    }

    @Test
    fun buyingAHintSpendsSachetsAndCreditsOneHint() = runBlocking {
        economy.earn(Currency.SACHET, GameConfig.HINT_COST_SACHETS, EconomySource.GAMEPLAY)
        assertTrue(hints.buyOneWithSachets() is SpendResult.Success)
        assertEquals(0, economy.balance(Currency.SACHET))
        assertEquals(1, economy.balance(Currency.HINT))
        assertTrue(hints.buyOneWithSachets() is SpendResult.Insufficient)
        assertEquals(1, economy.balance(Currency.HINT))
    }

    @Test
    fun aRewardedAdGrantsOneHintWithItsSource() = runBlocking {
        hints.grantFromRewardedAd()
        assertEquals(GameConfig.HINT_REWARD_AMOUNT, economy.balance(Currency.HINT))
        assertEquals("reward_ad", db.economyDao().entries(Currency.HINT.id).single().source)
    }

    @Test
    fun doublingTheGameRewardGrantsTheDifferenceOnce() = runBlocking {
        val reward = rewards.calculate(GameDifficulty.Moderate, livesLeft = 3)
        rewards.grant(gameUid = 5, breakdown = reward)
        assertTrue(rewards.grantDouble(5, reward))
        assertFalse(rewards.grantDouble(5, reward))
        assertEquals(reward.total * GameConfig.REWARDED_MULTIPLIER, economy.balance(Currency.SACHET))
    }

    @Test
    fun missionDoublingGrantsOnlySachetsAndNeverPaws() = runBlocking {
        assertTrue(rewards.grantMissionDouble("mission_2", "2026-11-10", GameConfig.MISSION_SACHET_REWARD))
        assertFalse(rewards.grantMissionDouble("mission_2", "2026-11-10", GameConfig.MISSION_SACHET_REWARD))
        assertEquals(GameConfig.MISSION_SACHET_REWARD, economy.balance(Currency.SACHET))
        // nenhum caminho de anúncio mexe nas patinhas
        assertEquals(0, storage.pawCount(YearMonth.of(2026, 11)))
        assertEquals(0, storage.pawHistory().size)
    }

    @Test
    fun storeRewardedAdGrantsASmallAmountOfSachets() = runBlocking {
        assertTrue(rewards.grantStoreSachets())
        assertEquals(GameConfig.REWARDED_STORE_SACHETS, economy.balance(Currency.SACHET))
    }
}
