package com.vandircavalheiro.sudokugatos.retention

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
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import io.mockk.coEvery
import io.mockk.mockk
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
import java.time.ZoneOffset
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RetentionFlowTest {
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
    private lateinit var achievements: AchievementManager
    private lateinit var themes: ThemeManager
    private lateinit var coordinator: RetentionCoordinator
    private val savedBoards = mutableMapOf<Long, SudokuBoard>()

    private val nov = YearMonth.of(2026, 11)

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
        themes = ThemeManager(context)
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
        achievements = AchievementManager(store, storage, themes, timeGuard)
        coordinator = RetentionCoordinator(
            GameEventBus(), daily, missions, paws, achievements, store, timeGuard,
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun today(): LocalDate = timeGuard.today()
    private fun goToDay(day: LocalDate) {
        timeGuard.debugOffsetDays = day.toEpochDay() - LocalDate.of(2026, 11, 1).toEpochDay()
    }

    private fun sachets() = runBlocking { economy.balance(Currency.SACHET) }
    private fun pawCount(month: YearMonth = nov) = runBlocking { storage.pawCount(month) }
    private fun state() = runBlocking { store.read() }

    private fun completed(
        uid: Long,
        difficulty: GameDifficulty = GameDifficulty.Moderate,
        mistakes: Int = 0,
        hints: Int = 0,
        seconds: Long = 120,
        custom: Boolean = false
    ) = GameEvent.Completed(
        boardUid = uid, difficulty = difficulty, type = GameType.Default9x9, timeSeconds = seconds, mistakes = mistakes,
        livesLeft = 3 - mistakes, hintsUsed = hints, advancedHintsUsed = 0, perfectGame = mistakes == 0,
        isDailyChallenge = false, isCustomPuzzle = custom, completedAtMillis = timeGuard.nowMillis()
    )

    /** Dá patinhas distintas (uma por missão fictícia) até chegar ao total pedido no mês de [day]. */
    private fun fillPaws(day: LocalDate, target: Int) = runBlocking {
        val month = YearMonth.from(day)
        paws.noteAppOpen(day)
        var i = 0
        while (storage.pawCount(month) < target) paws.award("test_${month}_${i++}", day)
    }

    // ---- Desafio Diário

    @Test
    fun theDailyChallengeIsTheSameForTheSameDateAndStoredForTheDay() {
        val first = runBlocking { daily.ensureTodayBoard() }
        val again = runBlocking { daily.ensureTodayBoard() }
        assertEquals(first, again)
        assertEquals(1, savedBoards.size)

        // outro aparelho (estado vazio) gera exatamente o mesmo tabuleiro da mesma data
        val other = QQWingControllerV2(random = Random(DailyRules.seedFor(today(), daily.difficultyFor(today()))))
        val expected = runBlocking { other.generate(GameType.Default9x9, daily.difficultyFor(today())) }
        val saved = savedBoards.getValue(first)
        assertEquals(com.vandircavalheiro.sudokugatos.core.utils.SudokuParser().boardToString(expected.puzzle), saved.initialBoard)
        assertEquals(daily.difficultyFor(today()), saved.difficulty)
    }

    @Test
    fun aNewDayBringsANewChallenge() {
        val day1 = runBlocking { daily.ensureTodayBoard() }
        goToDay(LocalDate.of(2026, 11, 2))
        val day2 = runBlocking { daily.ensureTodayBoard() }
        assertTrue(day1 != day2)
        assertEquals(2, savedBoards.size)
    }

    @Test
    fun completingTheDailyAwardsTheMissionTheStreakAndOnePaw() {
        val uid = runBlocking { daily.ensureTodayBoard() }
        runBlocking { coordinator.onCompleted(completed(uid, difficulty = GameDifficulty.Easy)) }

        val s = state()
        assertTrue(s.m1Done)
        assertEquals(1, s.streakCount)
        // 1 patinha do desafio e, se a partida também cumpriu a missão 2 do dia, mais 1 (nunca mais que 2)
        assertEquals(1, runBlocking { storage.pawHistory() }.count { it.missionId == MissionKind.DAILY_CHALLENGE.id })
        assertTrue(pawCount() in 1..2)
        // missão 1 (15) + prêmio de sequência do dia 1 (10) + possível missão 2 desta partida (15)
        assertTrue(sachets() >= GameConfig.MISSION_SACHET_REWARD + GameConfig.STREAK_REWARDS.getValue(1))
        val summary = coordinator.summary.value!!
        assertEquals(uid, summary.boardUid)
        assertTrue(summary.missions.any { it.kind == MissionKind.DAILY_CHALLENGE })
    }

    @Test
    fun theSameCompletionNeverAwardsTwice() {
        val uid = runBlocking { daily.ensureTodayBoard() }
        runBlocking { coordinator.onCompleted(completed(uid)) }
        val sachetsAfter = sachets()
        val pawsAfter = pawCount()
        runBlocking { coordinator.onCompleted(completed(uid)) }

        assertEquals(1, state().streakCount)
        assertTrue(pawCount() <= 2)
        assertTrue(sachets() >= sachetsAfter)
        assertEquals(1, runBlocking { storage.pawHistory() }.count { it.missionId == MissionKind.DAILY_CHALLENGE.id })
    }

    @Test
    fun aNormalGameGivesNothingFromTheDailyButCountsForTheSecondMission() {
        runBlocking { missions.ensureDay(today()) }
        val kind = MissionKind.fromId(state().mission2Id)!!
        runBlocking {
            repeat(2) { coordinator.onCompleted(completed(-1L - it, GameDifficulty.Challenge, 0, 0, 60)) }
        }
        assertFalse(state().m1Done)
        assertEquals(0, state().streakCount)
        // com partidas perfeitas, rápidas e difíceis, qualquer missão 2 do pool fica cumprida
        assertTrue("missão $kind", state().m2Done)
        assertEquals(1, pawCount())
        assertEquals(1, runBlocking { storage.pawHistory() }.count { it.missionId == "mission_2" })
    }

    @Test
    fun customPuzzlesDoNotCount() {
        runBlocking { coordinator.onCompleted(completed(-5L, custom = true)) }
        assertEquals(0, state().completedTotal)
        assertEquals(0, pawCount())
    }

    @Test
    fun eachMissionGrantsAtMostOnePawPerDay() {
        runBlocking { missions.ensureDay(today()) }
        val uid = runBlocking { daily.ensureTodayBoard() }
        runBlocking {
            repeat(3) { coordinator.onCompleted(completed(uid)) }
            repeat(3) { coordinator.onCompleted(completed(-10L - it, GameDifficulty.Challenge, 0, 0, 30)) }
        }
        val history = runBlocking { storage.pawHistory() }
        assertTrue(history.size <= 2)
        assertEquals(history.size, history.map { it.day to it.missionId }.toSet().size)
    }

    @Test
    fun rewardedDoublingOnlyTouchesTheSachetsNeverThePaws() {
        val uid = runBlocking { daily.ensureTodayBoard() }
        runBlocking { coordinator.onCompleted(completed(uid)) }
        val pawsBefore = pawCount()
        val sachetsBefore = sachets()

        assertTrue(runBlocking { missions.doubleSachets(MissionKind.DAILY_CHALLENGE, today()) })
        assertEquals(sachetsBefore + GameConfig.MISSION_SACHET_REWARD, sachets())
        assertEquals(pawsBefore, pawCount())
        // não dobra duas vezes
        assertFalse(runBlocking { missions.doubleSachets(MissionKind.DAILY_CHALLENGE, today()) })
        assertEquals(sachetsBefore + GameConfig.MISSION_SACHET_REWARD, sachets())
        val doubleEntry = runBlocking { db.economyDao().entries(Currency.SACHET.id) }.single { it.source == "reward_ad" }
        assertEquals(GameConfig.MISSION_SACHET_REWARD, doubleEntry.amount)
    }

    @Test
    fun theStreakRewardsAndTheProtectionWorkThroughTheDaily() {
        val rewards = GameConfig.STREAK_REWARDS
        val start = LocalDate.of(2026, 11, 1)
        for (i in 0 until 3) {
            runBlocking { daily.onCompleted(start.plusDays(i.toLong())) }
        }
        assertEquals(3, state().streakCount)
        val streakSachets = runBlocking { db.economyDao().entries(Currency.SACHET.id) }.filter { it.source == "streak_reward" }
        assertEquals(rewards.getValue(1) + rewards.getValue(3), streakSachets.sumOf { it.amount })

        // perde um dia com proteção: continua; sem proteção: reinicia
        runBlocking { economy.earn(Currency.SACHET, 500, EconomySource.DEBUG) }
        goToDay(start.plusDays(3))
        val bought = runBlocking { daily.buyProtection(Currency.SACHET) }
        assertNotNull(bought)
        assertEquals(1, state().protections)
        val saved = runBlocking { daily.onCompleted(start.plusDays(4)) }!!
        assertEquals(4, saved.streak)
        assertTrue(saved.usedProtection)
        assertEquals(0, state().protections)
        val restarted = runBlocking { daily.onCompleted(start.plusDays(8)) }!!
        assertEquals(1, restarted.streak)
        assertEquals(4, state().streakMax)
    }

    @Test
    fun theProtectionHasALimitAndCanUseGoldenSachets() {
        runBlocking {
            economy.earn(Currency.GOLDEN, 100, EconomySource.GOLDEN_PURCHASE)
            assertNotNull(daily.buyProtection(Currency.GOLDEN))
            assertEquals(100 - GameConfig.STREAK_PROTECTION_COST_GOLDEN, economy.balance(Currency.GOLDEN))
            assertNotNull(daily.buyProtection(Currency.GOLDEN))
            assertNull(daily.buyProtection(Currency.GOLDEN))
        }
        assertEquals(DailyChallengeManager.MAX_PROTECTIONS, state().protections)
    }

    // ---- Patinhas, marcos e figurinhas

    @Test
    fun theStickerArrivesExactlyAtSixtyPercentAndTheShinyAtOneHundred() {
        val day = LocalDate.of(2026, 11, 1)
        val sticker = StickerCatalog.forMonth(nov)!!
        fillPaws(day, 35)
        assertTrue(runBlocking { storage.stickers() }.isEmpty())

        fillPaws(day, 36)
        val normal = runBlocking { storage.stickers() }.single()
        assertEquals(sticker.id, normal.stickerId)
        assertFalse(normal.shiny)
        assertEquals("monthly_challenge", normal.source)
        assertFalse(normal.provisional)

        fillPaws(day, 59)
        assertFalse(runBlocking { storage.stickers() }.single().shiny)
        fillPaws(day, 60)
        val shiny = runBlocking { storage.stickers() }.single()
        assertTrue(shiny.shiny)
        assertEquals(1, runBlocking { storage.stickers() }.size)
    }

    @Test
    fun milestonesGrantTheirSachetsOnlyOnce() {
        val day = LocalDate.of(2026, 11, 1)
        fillPaws(day, 36)
        val total = GameConfig.MILESTONE_25_SACHETS + GameConfig.MILESTONE_50_SACHETS + GameConfig.MILESTONE_60_SACHETS
        assertEquals(total, sachets())
        runBlocking { paws.evaluate(nov) }
        runBlocking { paws.evaluate(nov) }
        assertEquals(total, sachets())
    }

    @Test
    fun aMidMonthStarterGetsAProportionalSticker() {
        goToDay(LocalDate.of(2026, 11, 20))
        val day = today()
        fillPaws(day, 13)
        assertTrue(runBlocking { storage.stickers() }.isEmpty())
        fillPaws(day, 14)
        assertEquals(1, runBlocking { storage.stickers() }.size)
    }

    @Test
    fun aWarmUpMonthGivesSachetsButNoSticker() {
        goToDay(LocalDate.of(2026, 11, 28))
        val day = today()
        fillPaws(day, 6)
        assertTrue(runBlocking { storage.stickers() }.isEmpty())
        assertTrue(sachets() >= GameConfig.MILESTONE_25_SACHETS)
        assertTrue(runBlocking { paws.goals(nov) }.warmUp)
    }

    @Test
    fun aMonthWithoutAStickerNeverBreaksTheApp() {
        val oct = YearMonth.of(2026, 10)
        val day = LocalDate.of(2026, 10, 1)
        assertNull(StickerCatalog.forMonth(oct))
        val goals = runBlocking { paws.noteAppOpen(day); paws.goals(oct) }
        fillPaws(day, goals.stickerGoal)
        assertTrue(runBlocking { storage.stickers() }.isEmpty())
        assertTrue(sachets() >= GameConfig.MILESTONE_60_SACHETS)
    }

    @Test
    fun theMonthlyProgressResetsAtTheTurnOfTheMonth() {
        fillPaws(LocalDate.of(2026, 11, 1), 10)
        assertEquals(10, pawCount(nov))
        assertEquals(0, pawCount(YearMonth.of(2026, 12)))
        goToDay(LocalDate.of(2026, 12, 1))
        runBlocking { paws.noteAppOpen(today()) }
        val goals = runBlocking { paws.goals(YearMonth.of(2026, 12)) }
        assertEquals(62, goals.possible)
    }

    @Test
    fun aSuspiciousClockGrantsNoPaw() {
        // o relógio do aparelho salta um dia para frente depois da âncora do TimeGuard
        clock.wall += 24L * 3_600_000L
        assertTrue(timeGuard.isClockSuspicious())
        val result = runBlocking { paws.award("daily_challenge", today()) }
        assertNull(result)
        assertEquals(0, pawCount())
    }

    // ---- Álbum

    @Test
    fun theAlbumRewardsAreGrantedOnceAndPermanent() {
        val collection = StickerCatalog.collection1.stickers
        runBlocking {
            collection.take(5).forEach { storage.awardSticker(it.id, false) }
            assertTrue(stickers.evaluateAlbum().isEmpty())
            storage.awardSticker(collection[5].id, false)
            assertEquals(listOf(GameConfig.ALBUM_REWARD_SIX), stickers.evaluateAlbum())
            assertTrue(stickers.evaluateAlbum().isEmpty())
            assertEquals(GameConfig.ALBUM_6_STICKERS_REWARD_SACHETS, economy.balance(Currency.SACHET))

            collection.drop(6).forEach { storage.awardSticker(it.id, false) }
            assertEquals(listOf(GameConfig.ALBUM_REWARD_TWELVE), stickers.evaluateAlbum())
            collection.forEach { storage.awardSticker(it.id, true) }
            assertEquals(listOf(GameConfig.ALBUM_REWARD_TWELVE_SHINY), stickers.evaluateAlbum())
            assertTrue(stickers.evaluateAlbum().isEmpty())
        }
        val rewards = runBlocking { storage.albumRewards() }
        assertEquals(3, rewards.size)
        assertTrue(rewards.all { !it.provisional && it.source == "album_reward" && it.isValid() })
    }

    @Test
    fun theAlbumSlotsShowEveryState() {
        val collection = StickerCatalog.collection1.stickers
        goToDay(LocalDate.of(2027, 2, 10))
        runBlocking {
            storage.awardSticker(collection[0].id, false) // nov: normal
            storage.awardSticker(collection[1].id, true) // dez: brilhante
        }
        val album = runBlocking { stickers.albumFlow().first() }
        assertTrue(album.slots[0] is StickerSlot.Normal)
        assertTrue(album.slots[1] is StickerSlot.Shiny)
        assertTrue(album.slots[2] is StickerSlot.Empty) // jan: encerrado sem figurinha
        assertTrue(album.slots[3] is StickerSlot.Current) // fev: mês atual
        assertTrue(album.slots[4] is StickerSlot.Future)
        assertEquals(2, album.owned)
        assertEquals(1, album.shiny)
        assertEquals(12, collection.size)
    }

    @Test
    fun theCeremonyShowsTheShinyInsteadOfTheNormal() {
        val sticker = StickerCatalog.collection1.stickers.first()
        runBlocking {
            stickers.markUnseen(sticker.id, shiny = false)
            stickers.markUnseen(sticker.id, shiny = true)
        }
        val pending = stickers.pendingCeremony(state().unseenStickers)!!
        assertEquals(sticker.id, pending.first.id)
        assertTrue(pending.second)
        runBlocking { stickers.markCeremonySeen(sticker.id) }
        assertNull(stickers.pendingCeremony(state().unseenStickers))
    }

    @Test
    fun theWholeFirstYearJourneyFillsTheAlbumAndGrantsEveryReward() {
        // Nov/26 a Out/27: cada mês concluído com 100% das patinhas
        var month = nov
        repeat(12) {
            val first = month.atDay(1)
            goToDay(first)
            val goals = runBlocking { paws.noteAppOpen(first); paws.goals(month) }
            assertEquals(month.lengthOfMonth() * 2, goals.possible)
            fillPaws(first, goals.stickerGoal)
            val id = StickerCatalog.forMonth(month)!!.id
            assertTrue("figurinha de $month", runBlocking { storage.stickers() }.any { it.stickerId == id })
            fillPaws(first, goals.shinyGoal)
            assertTrue("brilhante de $month", runBlocking { storage.stickers() }.first { it.stickerId == StickerCatalog.forMonth(month)!!.id }.shiny)
            month = month.plusMonths(1)
        }
        val owned = runBlocking { storage.stickers() }
        assertEquals(12, owned.size)
        assertTrue(owned.all { it.shiny })
        val rewards = runBlocking { storage.albumRewards() }.map { it.rewardId }.toSet()
        assertEquals(
            setOf(GameConfig.ALBUM_REWARD_SIX, GameConfig.ALBUM_REWARD_TWELVE, GameConfig.ALBUM_REWARD_TWELVE_SHINY), rewards
        )
        val granted = runBlocking { achievements.evaluate() }
        assertTrue(Achievement.ALBUM_COMPLETE in granted && Achievement.FIRST_SHINY in granted)
    }

    // ---- Conquistas e estatísticas

    @Test
    fun achievementsUnlockOnceAndMestreDoGatilFollowsThePretinho() {
        runBlocking { coordinator.onCompleted(completed(-1L)) }
        val first = runBlocking { state().achievements.keys }
        assertTrue(Achievement.FIRST_MEOW.id in first)
        assertTrue(Achievement.PERFECT_PAWS.id in first)
        assertTrue(runBlocking { achievements.evaluate() }.isEmpty())

        val withoutPretinho = achievements.items(state(), pretinhoOwned = false)
        assertFalse(withoutPretinho.first { it.achievement == Achievement.GATIL_MASTER }.unlocked)
        val withPretinho = achievements.items(state(), pretinhoOwned = true)
        assertTrue(withPretinho.first { it.achievement == Achievement.GATIL_MASTER }.unlocked)
        assertEquals(13, Achievement.entries.size)
    }

    @Test
    fun theCollectorAchievementCountsFourThemes() {
        runBlocking {
            assertFalse(Achievement.COLLECTOR in achievements.evaluate())
            themes.unlock(ThemeCatalog.WHITE)
            themes.unlock(ThemeCatalog.SIAMESE)
            assertTrue(Achievement.COLLECTOR in achievements.evaluate())
        }
    }

    @Test
    fun statsAreDerivedAndPreservedWithoutPremium() {
        runBlocking {
            coordinator.onCompleted(completed(-1L, mistakes = 0))
            coordinator.onCompleted(completed(-2L, mistakes = 1))
            store.update { it.copy(abandonedTotal = 2) }
            storage.awardPaw("daily_challenge", LocalDate.of(2026, 11, 3))
            storage.awardSticker("2026-11", false)
        }
        val summary = StatsManager().build(emptyList(), state(), visibleStreak = 0, runBlocking { storage.pawHistory() }, runBlocking { storage.stickers() })
        assertEquals(2, summary.completed)
        assertEquals(2, summary.abandoned)
        assertEquals(0.5, summary.completionRate!!, 0.0001)
        assertEquals(1, summary.perfectGames)
        assertEquals(1, summary.stickers)
        assertEquals(listOf(YearMonth.of(2026, 11) to pawCount()), summary.pawsByMonth)
    }

    // ---- Paridade e independência do Premium

    @Test
    fun missionsPawsAndStickersDoNotDependOnPurchasesAtAll() {
        // nenhum caminho da retenção consulta direitos de compra: o mesmo fluxo vale para Free, Sem Anúncios e Premium
        val uid = runBlocking { daily.ensureTodayBoard() }
        runBlocking { coordinator.onCompleted(completed(uid)) }
        val a = pawCount()
        assertTrue(a >= 1)
        assertNotNull(coordinator.summary.value)
    }
}
