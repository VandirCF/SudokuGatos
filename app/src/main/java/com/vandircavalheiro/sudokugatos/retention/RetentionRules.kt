package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.config.RemoteSettings
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/**
 * Metas do mês (B9.2). `patinhas_possíveis = 2 × dias_elegíveis`; figurinha em 60% (arredondado
 * para cima) e brilhante em 100%. Quem começa no meio do mês conta os dias a partir do primeiro
 * dia em que abriu o app. Abaixo do mínimo de dias elegíveis o mês é "aquecimento": as patinhas
 * valem para os marcos de Sachês, mas não há figurinha.
 */
data class MonthGoals(
    val month: YearMonth,
    val eligibleDays: Int,
    val possible: Int,
    val milestone25: Int,
    val milestone50: Int,
    val stickerGoal: Int,
    val shinyGoal: Int,
    val warmUp: Boolean
) {
    companion object {
        private fun ceilPercent(value: Int, percent: Int) = (value * percent + 99) / 100

        fun of(month: YearMonth, firstOpenDay: LocalDate?, settings: RemoteSettings = RemoteSettings()): MonthGoals {
            val first = firstOpenDay?.takeIf { YearMonth.from(it) == month }
            val eligible = when {
                firstOpenDay == null -> month.lengthOfMonth()
                YearMonth.from(firstOpenDay).isAfter(month) -> 0
                first == null -> month.lengthOfMonth()
                else -> month.lengthOfMonth() - first.dayOfMonth + 1
            }
            val possible = settings.dailyMissionsCount * eligible
            return MonthGoals(
                month = month, eligibleDays = eligible, possible = possible,
                milestone25 = ceilPercent(possible, 25), milestone50 = ceilPercent(possible, 50),
                stickerGoal = ceilPercent(possible, Math.round(settings.stickerThreshold * 100).toInt()),
                shinyGoal = ceilPercent(possible, Math.round(settings.shinyStickerThreshold * 100).toInt()),
                warmUp = eligible < settings.minEligibleDaysForSticker
            )
        }
    }
}

/** Resultado de avançar a sequência para um dia em que o Desafio Diário foi concluído. */
data class StreakAdvance(
    val count: Int,
    val max: Int,
    val startDay: LocalDate,
    val protections: Int,
    val usedProtection: Boolean,
    /** Verdadeiro se já tinha concluído neste dia (nada muda). */
    val alreadyCounted: Boolean
)

object StreakRules {
    /**
     * Conclusão do Desafio Diário em [day]. Dia seguinte ao último: soma. Um dia perdido com
     * proteção disponível: consome 1 proteção e a sequência continua. Caso contrário recomeça em 1
     * (a maior sequência é mantida). Perder um dia nunca zera o resto do progresso.
     */
    fun advance(
        count: Int, max: Int, lastDay: LocalDate?, startDay: LocalDate?, protections: Int, day: LocalDate
    ): StreakAdvance {
        if (lastDay != null && !day.isAfter(lastDay)) {
            return StreakAdvance(count, max, startDay ?: day, protections, usedProtection = false, alreadyCounted = true)
        }
        val gap = if (lastDay == null) Long.MAX_VALUE else day.toEpochDay() - lastDay.toEpochDay()
        val newCount: Int
        var left = protections
        var used = false
        var start = startDay ?: day
        when {
            gap == 1L -> newCount = count + 1
            gap == 2L && protections > 0 && count > 0 -> {
                newCount = count + 1
                left -= 1
                used = true
            }
            else -> {
                newCount = 1
                start = day
            }
        }
        return StreakAdvance(newCount, maxOf(max, newCount), start, left, used, alreadyCounted = false)
    }

    /** Sequência que o jogador vê hoje: se perdeu mais de um dia sem proteção, aparece zerada. */
    fun visibleCount(count: Int, lastDay: LocalDate?, protections: Int, today: LocalDate): Int {
        if (lastDay == null || count == 0) return 0
        val gap = today.toEpochDay() - lastDay.toEpochDay()
        return when {
            gap <= 1L -> count
            gap == 2L && protections > 0 -> count
            else -> 0
        }
    }
}

/** Missão 2 (variável). Missão 1 é sempre o Desafio Diário. */
enum class MissionKind(val id: String) {
    DAILY_CHALLENGE("daily_challenge"),
    PERFECT_GAME("perfect_game"),
    COMPLETE_MEDIUM("complete_medium"),
    MAX_ONE_HINT("max_one_hint"),
    COMPLETE_TWO_GAMES("complete_two_games"),
    FINISH_UNDER_MINUTES("finish_under_minutes");

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}

object MissionRules {
    /** Id gravado nas patinhas para a missão 2 (histórico do dia e da missão, B9.9). */
    const val SECOND_MISSION_PAW_ID = "mission_2"

    /**
     * Sorteia a missão 2 do dia a partir do pool configurável, de forma repetível pela data e sem
     * repetir a missão do dia anterior.
     */
    fun pickSecond(day: LocalDate, previousId: String?, poolIds: List<String> = GameConfig.MISSION_2_POOL): MissionKind {
        val pool = poolIds.mapNotNull { MissionKind.fromId(it) }.ifEmpty { GameConfig.MISSION_2_POOL.mapNotNull { MissionKind.fromId(it) } }
        val candidates = pool.filter { it.id != previousId }.ifEmpty { pool }
        return candidates[Random(day.toEpochDay()).nextInt(candidates.size)]
    }

    /** Dificuldades que contam como "médio ou mais". */
    fun isMediumOrHarder(difficulty: GameDifficulty) =
        difficulty == GameDifficulty.Moderate || difficulty == GameDifficulty.Hard ||
            difficulty == GameDifficulty.Challenge

    /** A missão 2 foi cumprida por esta partida? [gamesToday] já inclui a partida atual. */
    fun isSecondMissionDone(
        kind: MissionKind,
        difficulty: GameDifficulty,
        mistakes: Int,
        hintsUsed: Int,
        timeSeconds: Long,
        gamesToday: Int
    ): Boolean = when (kind) {
        MissionKind.PERFECT_GAME -> mistakes == 0
        MissionKind.COMPLETE_MEDIUM -> isMediumOrHarder(difficulty)
        MissionKind.MAX_ONE_HINT -> hintsUsed <= GameConfig.MISSION_MAX_HINTS
        MissionKind.COMPLETE_TWO_GAMES -> gamesToday >= 2
        MissionKind.FINISH_UNDER_MINUTES -> timeSeconds <= GameConfig.MISSION_FAST_SECONDS
        MissionKind.DAILY_CHALLENGE -> false
    }
}

/** Dificuldade do Desafio Diário por dia da semana (mais leve no começo, mais difícil no fim). */
object DailyRules {
    fun difficultyFor(day: LocalDate): GameDifficulty =
        GameConfig.DAILY_DIFFICULTIES[day.dayOfWeek.value - 1]

    /** Semente repetível para a data: o mesmo dia gera o mesmo Sudoku. */
    fun seedFor(day: LocalDate, difficulty: GameDifficulty): Long =
        day.toEpochDay() * 1_000_003L + difficulty.ordinal * 7919L + GameConfig.DAILY_SEED_SALT
}
