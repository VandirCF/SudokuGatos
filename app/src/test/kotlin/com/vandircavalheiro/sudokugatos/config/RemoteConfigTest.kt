package com.vandircavalheiro.sudokugatos.config

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vandircavalheiro.sudokugatos.FakeTimeSource
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.retention.MissionKind
import com.vandircavalheiro.sudokugatos.retention.MonthGoals
import com.vandircavalheiro.sudokugatos.retention.PawSealManager
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.retention.StickerManager
import com.vandircavalheiro.sudokugatos.retention.StickerSlot
import com.vandircavalheiro.sudokugatos.stickers.CollectionCalendar
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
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
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RemoteConfigTest {
    private lateinit var db: AppDatabase
    private lateinit var timeGuard: TimeGuard
    private lateinit var settings: GameSettings
    private lateinit var configStore: RemoteConfigStore
    private lateinit var manager: RemoteConfigManager
    private var fetched: String? = null

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val clock = FakeTimeSource(wall = LocalDate.of(2027, 11, 3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 12 * 3_600_000L)
        timeGuard = TimeGuard(clock)
        settings = GameSettings()
        configStore = RemoteConfigStore(context)
        manager = RemoteConfigManager(settings, configStore, { fetched }, timeGuard, CoroutineScope(Dispatchers.Unconfined))
    }

    @After
    fun tearDown() {
        settings.reset()
        db.close()
    }

    private fun apply(json: String, persist: Boolean = true) = runBlocking { manager.apply(json, persist) }

    private fun collectionJson(
        id: String = "colecao_2",
        month: String = "2027-11",
        pt: String = "Nome",
        es: String = "Nombre",
        en: String = "Name",
        base: String? = null
    ) = """
        {"collections": [{"id": "$id", ${base?.let { "\"assetBaseUrl\": \"$it\"," } ?: ""} "stickers": [
          {"id": "$month", "name": {"pt": "$pt", "es": "$es", "en": "$en"},
           "description": {"pt": "Desc", "es": "Desc es", "en": "Desc en"},
           "assetNormal": "sticker_c1_2026_11_normal", "assetShiny": "sticker_c1_2026_11_brilhante", "accent": "#112233"}
        ]}]}
    """.trimIndent()

    @Test
    fun withoutConfigurationEverythingIsTheLocalDefault() {
        val defaults = settings.value
        assertEquals(GameConfig.STICKER_THRESHOLD, defaults.stickerThreshold, 0.0)
        assertEquals(GameConfig.MISSION_2_POOL, defaults.mission2Pool)
        assertEquals(GameConfig.STREAK_REWARDS, defaults.streakRewards)
        assertTrue(defaults.collections.isEmpty())
        assertEquals(1, StickerCatalog.collections.size)
    }

    @Test
    fun aPartialJsonOverridesOnlyWhatItSets() {
        assertEquals(ConfigApplyResult.Applied, apply("""{"stickerThreshold": 0.5, "milestone25Sachets": 7}"""))
        assertEquals(0.5, settings.value.stickerThreshold, 0.0)
        assertEquals(7, settings.value.milestone25Sachets)
        assertEquals(GameConfig.MILESTONE_50_SACHETS, settings.value.milestone50Sachets)
        // metas do mês seguem o novo valor
        val goals = MonthGoals.of(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 1), settings.value)
        assertEquals(30, goals.stickerGoal)
        assertEquals(60, goals.shinyGoal)
    }

    @Test
    fun theMissionPoolAndStreakRewardsCanChange() {
        apply("""{"mission2Pool": ["perfect_game"], "streakRewards": {"1": 5, "10": 99}}""")
        assertEquals(listOf("perfect_game"), settings.value.mission2Pool)
        assertEquals(99, settings.value.streakRewards[10])
        val pick = com.vandircavalheiro.sudokugatos.retention.MissionRules.pickSecond(LocalDate.of(2026, 11, 3), null, settings.value.mission2Pool)
        assertEquals(MissionKind.PERFECT_GAME, pick)
    }

    @Test
    fun invalidConfigurationsAreRejectedWholeAndKeepThePreviousOne() {
        apply("""{"milestone25Sachets": 123}""")
        val bad = listOf(
            """{"stickerThreshold": 5.0}""",
            """{"stickerThreshold": 0.0}""",
            """{"stickerThreshold": 0.8, "shinyStickerThreshold": 0.5}""",
            """{"mission2Pool": []}""",
            """{"mission2Pool": ["inexistente"]}""",
            """{"mission2Pool": ["daily_challenge"]}""",
            """{"missionSachetReward": -1}""",
            """{"stickerNotificationsMaxPerWeek": 99}""",
            """{"dailyMissionsCount": 3}""",
            "isto nao e json",
            collectionJson(pt = ""),
            collectionJson(es = ""),
            collectionJson(en = " "),
            collectionJson(month = "2027-13"),
            collectionJson(month = "2027-04"), // mes ja ocupado pela Colecao 1
            collectionJson(id = "colecao_1_2026_11_a_2027_10"),
            collectionJson(base = "http://inseguro.example")
        )
        bad.forEach { json ->
            val result = apply(json)
            assertTrue("deveria recusar: $json", result is ConfigApplyResult.Rejected)
        }
        assertEquals(123, settings.value.milestone25Sachets)
        assertEquals(1, StickerCatalog.collections.size)
    }

    @Test
    fun aNewCollectionAppearsInTheAlbumWithoutChangingCode() {
        assertEquals(ConfigApplyResult.Applied, apply(collectionJson()))
        assertEquals(2, StickerCatalog.collections.size)
        val sticker = StickerCatalog.forMonth(YearMonth.of(2027, 11))!!
        assertEquals("colecao_2", sticker.collectionId)

        val context = ApplicationProvider.getApplicationContext<Application>()
        assertEquals("Name", sticker.name(context)) // o aparelho de teste está em inglês

        val stickers = StickerManager(
            StorageManager(db.retentionDao(), timeGuard),
            EconomyManager(db, db.economyDao(), timeGuard), RetentionStore(context), timeGuard, settings
        )
        val albums = runBlocking { stickers.albumsFlow().first() }
        assertEquals(2, albums.size)
        assertEquals("colecao_2", albums[1].collection.id)
        assertTrue(albums[1].slots.single() is StickerSlot.Current) // novembro/2027 é o mês atual
    }

    @Test
    fun aRemoteCollectionStickerIsEarnedByTheSameRules() {
        apply(collectionJson())
        val context = ApplicationProvider.getApplicationContext<Application>()
        val storage = StorageManager(db.retentionDao(), timeGuard)
        val economy = EconomyManager(db, db.economyDao(), timeGuard)
        val store = RetentionStore(context)
        val stickers = StickerManager(storage, economy, store, timeGuard, settings)
        val paws = PawSealManager(storage, economy, store, timeGuard, stickers, settings)
        val day = LocalDate.of(2027, 11, 1)
        runBlocking {
            paws.noteAppOpen(day)
            val goals = paws.goals(YearMonth.of(2027, 11))
            var i = 0
            while (storage.pawCount(YearMonth.of(2027, 11)) < goals.stickerGoal) paws.award("p_${i++}", day)
            assertEquals(listOf("2027-11"), storage.stickers().map { it.stickerId })
        }
    }

    @Test
    fun theTextsFallBackToPortugueseAndCoverTheThreeLanguages() {
        apply(collectionJson())
        val sticker = StickerCatalog.forMonth(YearMonth.of(2027, 11))!!
        assertEquals("Nome", sticker.names!!["pt"])
        assertEquals("Nombre", sticker.names!!["es"])
        assertEquals("Name", sticker.names!!["en"])
        assertNotNull(sticker.descriptions!!["en"])
    }

    @Test
    fun resettingBringsTheLocalValuesBack() {
        apply(collectionJson())
        runBlocking { manager.debugReset() }
        assertEquals(1, StickerCatalog.collections.size)
        assertEquals(GameConfig.STICKER_THRESHOLD, settings.value.stickerThreshold, 0.0)
    }

    @Test
    fun theLastValidConfigurationIsLoadedOnStart() {
        apply("""{"milestone50Sachets": 77}""")
        settings.reset()
        assertEquals(GameConfig.MILESTONE_50_SACHETS, settings.value.milestone50Sachets)
        manager.start()
        val deadline = System.currentTimeMillis() + 5_000
        while (settings.value.milestone50Sachets != 77 && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertEquals(77, settings.value.milestone50Sachets)
    }

    @Test
    fun refreshingFetchesOnlyWhenStaleAndNeverAppliesAnInvalidFetch() {
        fetched = """{"milestone25Sachets": 11}"""
        runBlocking { manager.refreshIfStale() }
        assertEquals(11, settings.value.milestone25Sachets)

        fetched = """{"milestone25Sachets": 22}"""
        runBlocking { manager.refreshIfStale() } // ainda não venceu
        assertEquals(11, settings.value.milestone25Sachets)

        fetched = """{"stickerThreshold": 9}"""
        val result = runBlocking { manager.refresh() }
        assertTrue(result is ConfigApplyResult.Rejected)
        assertEquals(11, settings.value.milestone25Sachets)

        fetched = null
        assertNull(runBlocking { manager.refresh() })
    }

    @Test
    fun theDebugTestCollectionIsValid() {
        assertEquals(ConfigApplyResult.Applied, apply(RemoteConfigManager.DEBUG_TEST_COLLECTION_JSON, persist = false))
        assertEquals(2, StickerCatalog.collections.size)
    }

    @Test
    fun aStarterPackParameterIsValidatedToo() {
        assertTrue(apply("""{"starterPack": {"windowDays": 0}}""") is ConfigApplyResult.Rejected)
        assertEquals(ConfigApplyResult.Applied, apply("""{"starterPack": {"minGames": 3, "sachets": 100}}"""))
        assertEquals(3, settings.value.starterPack.minGames)
        assertEquals(GameConfig.STARTER_PACK_GOLDEN_SACHETS, settings.value.starterPack.goldenSachets)
        assertEquals(0, runBlocking { EconomyManager(db, db.economyDao(), timeGuard).balance(Currency.SACHET) })
    }

    @Test
    fun theCalendarAlertCountsTheDaysToTheEndOfTheLastCollection() {
        val collections = StickerCatalog.collections
        assertFalse(CollectionCalendar.alertDue(LocalDate.of(2026, 12, 1), collections))
        assertFalse(CollectionCalendar.alertDue(LocalDate.of(2027, 8, 31), collections)) // 61 dias
        assertTrue(CollectionCalendar.alertDue(LocalDate.of(2027, 9, 1), collections)) // 60 dias
        assertTrue(CollectionCalendar.alertDue(LocalDate.of(2027, 11, 5), collections)) // já acabou

        // uma coleção nova adia o alerta
        apply(collectionJson(month = "2028-10"))
        assertEquals(YearMonth.of(2028, 10), CollectionCalendar.lastMonth(StickerCatalog.collections))
        assertFalse(CollectionCalendar.alertDue(LocalDate.of(2027, 11, 5), StickerCatalog.collections))
    }
}
