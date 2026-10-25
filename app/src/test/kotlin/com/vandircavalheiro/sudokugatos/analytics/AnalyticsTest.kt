package com.vandircavalheiro.sudokugatos.analytics

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.FakeTimeSource
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.core.qqwing.QQWingControllerV2
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.database.model.SudokuBoard
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.domain.game.GameEvent
import com.vandircavalheiro.sudokugatos.domain.game.GameEventBus
import com.vandircavalheiro.sudokugatos.domain.repository.BoardRepository
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.economy.RewardManager
import com.vandircavalheiro.sudokugatos.retention.AchievementManager
import com.vandircavalheiro.sudokugatos.retention.DailyChallengeManager
import com.vandircavalheiro.sudokugatos.retention.MissionManager
import com.vandircavalheiro.sudokugatos.retention.PawSealManager
import com.vandircavalheiro.sudokugatos.retention.RetentionCoordinator
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.retention.StickerManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.random.Random

private class Recorder : AnalyticsBackend {
    val sent = mutableListOf<Pair<String, Map<String, String>>>()
    override fun log(event: String, params: Map<String, String>) {
        sent += event to params
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AnalyticsTest {
    private lateinit var db: AppDatabase
    private lateinit var clock: FakeTimeSource
    private lateinit var timeGuard: TimeGuard
    private lateinit var economy: EconomyManager
    private lateinit var storage: StorageManager
    private lateinit var store: RetentionStore
    private lateinit var stickers: StickerManager
    private lateinit var paws: PawSealManager
    private lateinit var missions: MissionManager
    private lateinit var daily: DailyChallengeManager
    private lateinit var coordinator: RetentionCoordinator
    private lateinit var analyticsCoordinator: AnalyticsCoordinator
    private lateinit var bus: GameEventBus
    private val recorder = Recorder()
    private val savedBoards = mutableMapOf<Long, SudokuBoard>()

    private fun epoch(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 12 * 3_600_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        clock = FakeTimeSource(wall = epoch(LocalDate.of(2026, 11, 1)))
        timeGuard = TimeGuard(clock)
        economy = EconomyManager(db, db.economyDao(), timeGuard)
        storage = StorageManager(db.retentionDao(), timeGuard)
        store = RetentionStore(context)
        stickers = StickerManager(storage, economy, store, timeGuard)
        paws = PawSealManager(storage, economy, store, timeGuard, stickers)
        missions = MissionManager(store, economy, RewardManager(economy), paws)
        val boards = mockk<BoardRepository>()
        var next = 1L
        coEvery { boards.insert(any<SudokuBoard>()) } answers {
            val id = next++
            savedBoards[id] = firstArg<SudokuBoard>().copy(uid = id)
            id
        }
        coEvery { boards.get(any()) } answers { savedBoards[firstArg()] ?: error("no board") }
        daily = DailyChallengeManager(boards, store, economy, timeGuard) { seed -> QQWingControllerV2(random = Random(seed)) }
        bus = GameEventBus()
        coordinator = RetentionCoordinator(
            bus, daily, missions, paws, AchievementManager(store, storage, ThemeManager(context), timeGuard),
            store, timeGuard, CoroutineScope(Dispatchers.Unconfined)
        )
        analyticsCoordinator = AnalyticsCoordinator(bus, economy, CoroutineScope(Dispatchers.Unconfined))
        Analytics.manager = AnalyticsManager({ timeGuard.nowMillis() }, { true }, listOf(recorder))
        analyticsCoordinator.start()
    }

    @After
    fun tearDown() {
        Analytics.manager = AnalyticsManager.disabled()
        db.close()
    }

    private fun events() = recorder.sent.map { it.first }
    private fun goToDay(day: LocalDate) {
        timeGuard.debugOffsetDays = day.toEpochDay() - LocalDate.of(2026, 11, 1).toEpochDay()
    }

    private fun completed(uid: Long, mistakes: Int = 0) = GameEvent.Completed(
        boardUid = uid, difficulty = GameDifficulty.Moderate, type = GameType.Default9x9, timeSeconds = 100,
        mistakes = mistakes, livesLeft = 3 - mistakes, hintsUsed = 0, advancedHintsUsed = 0,
        perfectGame = mistakes == 0, isDailyChallenge = false, isCustomPuzzle = false, completedAtMillis = 0
    )

    // ---- a camada

    @Test
    fun everyEventOfTheCatalogueExistsWithAUniqueId() {
        val required = listOf(
            "game_started", "game_completed", "game_abandoned", "life_lost", "life_recovered",
            "rewarded_ad_offered", "rewarded_ad_started", "rewarded_ad_completed", "rewarded_ad_failed",
            "interstitial_eligible", "interstitial_shown", "interstitial_skipped",
            "sachets_earned", "sachets_spent", "golden_sachets_purchased", "golden_sachets_spent",
            "theme_previewed", "theme_unlocked", "theme_selected", "collection_completed",
            "no_ads_viewed", "no_ads_purchased", "no_ads_refunded", "premium_offer_viewed", "premium_purchased",
            "premium_trial_started", "premium_trial_converted", "premium_trial_ended_unpaid",
            "premium_first_cycle_confirmed", "premium_renewed", "premium_plan_changed", "premium_on_hold",
            "premium_expired", "premium_refunded", "premium_reversal_applied", "starter_pack_viewed",
            "starter_pack_purchased", "daily_challenge_started", "daily_challenge_completed", "streak_updated",
            "streak_protected", "mission_completed", "achievement_unlocked", "paw_seal_earned",
            "monthly_milestone_reached", "sticker_earned", "sticker_month_missed", "album_viewed", "sticker_shared",
            "album_reward_unlocked", "sticker_missing_for_month", "suspicious_date_change"
        )
        val ids = AnalyticsEvent.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("faltam: ${required - ids.toSet()}", ids.containsAll(required))
    }

    @Test
    fun theManagerDropsEmptyValuesAndKeepsNoPersonalData() {
        val backend = Recorder()
        val manager = AnalyticsManager({ 5L }, { true }, listOf(backend))
        manager.track(AnalyticsEvent.GAME_STARTED, "difficulty" to "easy", "empty" to "", "none" to null, "long" to "x".repeat(200))
        val (name, params) = backend.sent.single()
        assertEquals("game_started", name)
        assertEquals(setOf("difficulty", "long"), params.keys)
        assertEquals(40, params.getValue("long").length)
        assertEquals(1, manager.recent.value.size)
    }

    @Test
    fun nothingIsSentWhenThePlayerTurnsItOff() {
        val backend = Recorder()
        var on = false
        val manager = AnalyticsManager({ 0L }, { on }, listOf(backend))
        manager.track(AnalyticsEvent.ALBUM_VIEWED)
        assertTrue(backend.sent.isEmpty())
        on = true
        manager.track(AnalyticsEvent.ALBUM_VIEWED)
        assertEquals(1, backend.sent.size)
    }

    @Test
    fun aFailingBackendNeverBreaksTheApp() {
        val manager = AnalyticsManager({ 0L }, { true }, listOf(object : AnalyticsBackend {
            override fun log(event: String, params: Map<String, String>) = error("boom")
        }))
        manager.track(AnalyticsEvent.ALBUM_VIEWED)
        assertEquals(1, manager.recent.value.size)
    }

    // ---- eventos do jogo e da economia

    @Test
    fun gameEventsBecomeAnalyticsEvents() {
        bus.emit(GameEvent.Started(1, GameDifficulty.Easy, GameType.Default9x9))
        bus.emit(GameEvent.Mistake(1, 2))
        bus.emit(GameEvent.LifeRecovered(1, "sachets"))
        bus.emit(GameEvent.Completed(1, GameDifficulty.Easy, GameType.Default9x9, 90, 1, 2, 0, 0, false, false, false, 0))
        assertEquals(listOf("game_started", "life_lost", "life_recovered", "game_completed"), events())
        assertEquals("sachets", recorder.sent[2].second["origin"])
    }

    @Test
    fun economyEntriesBecomeEarnedAndSpentEvents() {
        runBlocking {
            economy.earn(Currency.SACHET, 50, EconomySource.GAMEPLAY)
            economy.spend(Currency.SACHET, 20, EconomySource.SPEND_THEME)
            economy.earn(Currency.GOLDEN, 100, EconomySource.GOLDEN_PURCHASE)
            economy.spend(Currency.GOLDEN, 30, EconomySource.SPEND_THEME)
            economy.earn(Currency.SACHET, 50, EconomySource.GAMEPLAY, idempotencyKey = "k")
            economy.earn(Currency.SACHET, 50, EconomySource.GAMEPLAY, idempotencyKey = "k")
        }
        assertEquals(
            listOf("sachets_earned", "sachets_spent", "golden_sachets_purchased", "golden_sachets_spent", "sachets_earned"),
            events()
        )
    }

    // ---- eventos de patinhas e figurinhas (D3)

    @Test
    fun theStickerJourneyShowsUpInTheAnalytics() {
        val day = LocalDate.of(2026, 11, 1)
        runBlocking {
            paws.noteAppOpen(day)
            var i = 0
            while (storage.pawCount(YearMonth.of(2026, 11)) < 60) paws.award("t_${i++}", day)
        }
        val seen = events().toSet()
        assertTrue(seen.containsAll(listOf("paw_seal_earned", "monthly_milestone_reached", "sticker_earned")))
        val milestones = recorder.sent.filter { it.first == "monthly_milestone_reached" }.map { it.second["percent"] }
        assertEquals(listOf("25", "50", "60", "100"), milestones)
        assertEquals(listOf("normal", "shiny"), recorder.sent.filter { it.first == "sticker_earned" }.map { it.second["kind"] })
    }

    @Test
    fun theAlbumRewardsAreTracked() {
        runBlocking {
            com.vandircavalheiro.sudokugatos.stickers.StickerCatalog.collection1.stickers.take(6).forEach { storage.awardSticker(it.id, false) }
            stickers.evaluateAlbum()
        }
        assertEquals(listOf("six_stickers"), recorder.sent.filter { it.first == "album_reward_unlocked" }.map { it.second["reward"] })
    }

    @Test
    fun missionsStreakAndAchievementsAreTracked() {
        val uid = runBlocking { daily.ensureTodayBoard() }
        runBlocking { coordinator.onCompleted(completed(uid)) }
        val seen = events().toSet()
        assertTrue(seen.containsAll(listOf("daily_challenge_completed", "streak_updated", "mission_completed", "achievement_unlocked")))
    }

    @Test
    fun aMonthWithoutAStickerAndASuspiciousClockAreTracked() {
        runBlocking {
            val oct = YearMonth.of(2026, 10)
            val day = LocalDate.of(2026, 10, 1)
            paws.noteAppOpen(day)
            val goals = paws.goals(oct)
            var i = 0
            while (storage.pawCount(oct) < goals.stickerGoal) paws.award("m_${i++}", day)
        }
        assertTrue("sticker_missing_for_month" in events())

        clock.wall += 24L * 3_600_000L
        runBlocking { paws.award("x", LocalDate.of(2026, 11, 2)) }
        assertTrue("suspicious_date_change" in events())
    }

    @Test
    fun missedMonthsAreLoggedOnceAndTheCalendarAlertFires() {
        val day = LocalDate.of(2027, 9, 5)
        runBlocking { paws.housekeeping(day) }
        // de nov/26 a ago/27 terminaram sem figurinha (10 meses), e faltam menos de 60 dias para out/27
        assertEquals(10, recorder.sent.count { it.first == "sticker_month_missed" })
        assertEquals(1, recorder.sent.count { it.first == "collection_calendar_alert" })
        runBlocking { paws.housekeeping(day) }
        assertEquals(10, recorder.sent.count { it.first == "sticker_month_missed" })
        assertEquals(1, recorder.sent.count { it.first == "collection_calendar_alert" })
    }

    @Test
    fun noCalendarAlertWhileTheCollectionIsFarFromTheEnd() {
        runBlocking { paws.housekeeping(LocalDate.of(2026, 12, 1)) }
        assertFalse("collection_calendar_alert" in events())
        assertNull(null)
        assertEquals(GameConfig.STICKER_COLLECTIONS.size, 1)
    }
}
