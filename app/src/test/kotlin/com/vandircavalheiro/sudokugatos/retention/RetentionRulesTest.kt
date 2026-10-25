package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RetentionRulesTest {
    private val nov = YearMonth.of(2026, 11)

    @Test
    fun monthGoalsFollowTheDocumentedTable() {
        val feb = MonthGoals.of(YearMonth.of(2027, 2), LocalDate.of(2027, 2, 1))
        assertEquals(56, feb.possible); assertEquals(34, feb.stickerGoal)
        val thirty = MonthGoals.of(nov, LocalDate.of(2026, 11, 1))
        assertEquals(60, thirty.possible); assertEquals(36, thirty.stickerGoal); assertEquals(60, thirty.shinyGoal)
        val thirtyOne = MonthGoals.of(YearMonth.of(2026, 12), LocalDate.of(2026, 12, 1))
        assertEquals(62, thirtyOne.possible); assertEquals(38, thirtyOne.stickerGoal)
        assertEquals(15, thirty.milestone25); assertEquals(30, thirty.milestone50)
    }

    @Test
    fun aPlayerWhoStartsMidMonthGetsAProportionalGoal() {
        val goals = MonthGoals.of(nov, LocalDate.of(2026, 11, 20))
        assertEquals(11, goals.eligibleDays)
        assertEquals(22, goals.possible)
        assertEquals(14, goals.stickerGoal)
        assertFalse(goals.warmUp)
    }

    @Test
    fun fewEligibleDaysMakeTheMonthAWarmUp() {
        val goals = MonthGoals.of(nov, LocalDate.of(2026, 11, 28))
        assertEquals(3, goals.eligibleDays)
        assertTrue(goals.warmUp)
        assertFalse(MonthGoals.of(nov, LocalDate.of(2026, 11, 24)).warmUp)
    }

    @Test
    fun aFirstOpenInAnEarlierMonthCountsTheWholeMonth() {
        val goals = MonthGoals.of(nov, LocalDate.of(2026, 10, 22))
        assertEquals(30, goals.eligibleDays)
    }

    @Test
    fun theStreakGrowsDayByDayAndRestartsAfterAGap() {
        val d1 = LocalDate.of(2026, 11, 1)
        val a = StreakRules.advance(0, 0, null, null, 0, d1)
        assertEquals(1, a.count)
        val b = StreakRules.advance(a.count, a.max, d1, a.startDay, 0, d1.plusDays(1))
        assertEquals(2, b.count)
        val same = StreakRules.advance(b.count, b.max, d1.plusDays(1), b.startDay, 0, d1.plusDays(1))
        assertTrue(same.alreadyCounted)
        assertEquals(2, same.count)
        val gap = StreakRules.advance(b.count, b.max, d1.plusDays(1), b.startDay, 0, d1.plusDays(4))
        assertEquals(1, gap.count)
        assertEquals(2, gap.max)
        assertEquals(d1.plusDays(4), gap.startDay)
    }

    @Test
    fun aProtectionKeepsTheStreakAfterOneMissedDay() {
        val d = LocalDate.of(2026, 11, 10)
        val saved = StreakRules.advance(5, 5, d, d.minusDays(4), protections = 1, day = d.plusDays(2))
        assertEquals(6, saved.count)
        assertTrue(saved.usedProtection)
        assertEquals(0, saved.protections)
        val twoMissed = StreakRules.advance(5, 5, d, d.minusDays(4), protections = 1, day = d.plusDays(3))
        assertEquals(1, twoMissed.count)
        assertFalse(twoMissed.usedProtection)
    }

    @Test
    fun theVisibleStreakDropsOnlyAfterTheGraceIsGone() {
        val last = LocalDate.of(2026, 11, 10)
        assertEquals(4, StreakRules.visibleCount(4, last, 0, last.plusDays(1)))
        assertEquals(0, StreakRules.visibleCount(4, last, 0, last.plusDays(2)))
        assertEquals(4, StreakRules.visibleCount(4, last, 1, last.plusDays(2)))
        assertEquals(0, StreakRules.visibleCount(4, last, 1, last.plusDays(3)))
    }

    @Test
    fun theSecondMissionIsRepeatableByDateAndNeverRepeatsYesterdays() {
        val day = LocalDate.of(2026, 11, 3)
        assertEquals(MissionRules.pickSecond(day, null), MissionRules.pickSecond(day, null))
        var previous: String? = null
        for (i in 0 until 60) {
            val pick = MissionRules.pickSecond(day.plusDays(i.toLong()), previous)
            assertNotEquals(previous, pick.id)
            assertTrue(pick.id in GameConfig.MISSION_2_POOL)
            previous = pick.id
        }
    }

    @Test
    fun missionConditions() {
        val pick = { kind: MissionKind, diff: GameDifficulty, mistakes: Int, hints: Int, secs: Long, games: Int ->
            MissionRules.isSecondMissionDone(kind, diff, mistakes, hints, secs, games)
        }
        assertTrue(pick(MissionKind.PERFECT_GAME, GameDifficulty.Easy, 0, 0, 100, 1))
        assertFalse(pick(MissionKind.PERFECT_GAME, GameDifficulty.Easy, 1, 0, 100, 1))
        assertTrue(pick(MissionKind.COMPLETE_MEDIUM, GameDifficulty.Hard, 0, 0, 100, 1))
        assertFalse(pick(MissionKind.COMPLETE_MEDIUM, GameDifficulty.Easy, 0, 0, 100, 1))
        assertTrue(pick(MissionKind.MAX_ONE_HINT, GameDifficulty.Easy, 0, 1, 100, 1))
        assertFalse(pick(MissionKind.MAX_ONE_HINT, GameDifficulty.Easy, 0, 2, 100, 1))
        assertFalse(pick(MissionKind.COMPLETE_TWO_GAMES, GameDifficulty.Easy, 0, 0, 100, 1))
        assertTrue(pick(MissionKind.COMPLETE_TWO_GAMES, GameDifficulty.Easy, 0, 0, 100, 2))
        assertTrue(pick(MissionKind.FINISH_UNDER_MINUTES, GameDifficulty.Easy, 0, 0, GameConfig.MISSION_FAST_SECONDS, 1))
        assertFalse(pick(MissionKind.FINISH_UNDER_MINUTES, GameDifficulty.Easy, 0, 0, GameConfig.MISSION_FAST_SECONDS + 1, 1))
    }

    @Test
    fun theDailySeedIsTheSameForTheSameDateAndDiffersAcrossDates() {
        val day = LocalDate.of(2026, 11, 3)
        val difficulty = DailyRules.difficultyFor(day)
        assertEquals(DailyRules.seedFor(day, difficulty), DailyRules.seedFor(day, difficulty))
        assertNotEquals(DailyRules.seedFor(day, difficulty), DailyRules.seedFor(day.plusDays(1), difficulty))
        assertEquals(7, GameConfig.DAILY_DIFFICULTIES.size)
    }

    @Test
    fun remindersRespectTheOptInTheWeeklyLimitAndTheProximity() {
        val goals = MonthGoals.of(nov, LocalDate.of(2026, 11, 1))
        val today = LocalDate.of(2026, 11, 20)
        val on = RetentionState(notificationsEnabled = true)
        fun missing(state: RetentionState, paws: Int, has: Boolean = true, owned: Boolean = false) =
            ReminderPolicy.missingPaws(state, goals, paws, has, owned, today)
        assertNull(missing(RetentionState(), 33))
        assertEquals(3, missing(on, 33))
        assertNull(missing(on, 20))
        assertNull(missing(on, 36))
        assertNull(missing(on, 33, owned = true))
        assertNull(missing(on, 33, has = false))
        val week = ReminderPolicy.weekKey(today)
        val spent = on.copy(notificationWeek = week, notificationsThisWeek = GameConfig.STICKER_NOTIFICATIONS_MAX_PER_WEEK)
        assertNull(missing(spent, 33))
        assertEquals(3, missing(spent.copy(notificationWeek = "1999-W01"), 33))
    }
}
