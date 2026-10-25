package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.data.database.model.PawSeal
import com.vandircavalheiro.sudokugatos.data.database.model.Record
import com.vandircavalheiro.sudokugatos.data.database.model.StickerAward
import java.time.Duration
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class DifficultyStats(
    val difficulty: GameDifficulty,
    val completed: Int,
    val bestTime: Duration?,
    val averageTime: Duration?
)

/** Ponto de um gráfico de evolução (Premium): média de tempo no mês. */
data class MonthPoint(val month: YearMonth, val averageSeconds: Long, val games: Int)

data class StatsSummary(
    val completed: Int,
    val abandoned: Int,
    /** 0..1; nulo quando ainda não há partidas. */
    val completionRate: Double?,
    val perfectGames: Int,
    val currentStreak: Int,
    val maxStreak: Int,
    val stickers: Int,
    val shinyStickers: Int,
    val pawsByMonth: List<Pair<YearMonth, Int>>,
    val byDifficulty: List<DifficultyStats>,
    /** Premium: evolução do tempo médio por mês e histórico detalhado (mais recentes primeiro). */
    val evolution: List<MonthPoint>,
    val history: List<Record>
)

/**
 * Estatísticas (6.6). Tudo é derivado dos recordes salvos, dos contadores da retenção, das patinhas e
 * das figurinhas; os gráficos de evolução e o histórico detalhado são exibidos só com Premium, mas
 * os dados são sempre preservados (B5).
 */
@Singleton
class StatsManager @Inject constructor() {
    fun build(
        records: List<Record>,
        state: RetentionState,
        visibleStreak: Int,
        paws: List<PawSeal>,
        stickers: List<StickerAward>,
        zone: ZoneId = ZoneId.systemDefault()
    ): StatsSummary {
        val finished = state.completedTotal + state.abandonedTotal
        val byDifficulty = GameDifficulty.entries
            .filter { it != GameDifficulty.Unspecified && it != GameDifficulty.Custom }
            .map { difficulty ->
                val list = records.filter { it.difficulty == difficulty }
                DifficultyStats(
                    difficulty = difficulty,
                    completed = list.size,
                    bestTime = list.minOfOrNull { it.time },
                    averageTime = if (list.isEmpty()) null
                    else Duration.ofSeconds(list.sumOf { it.time.seconds } / list.size)
                )
            }
            .filter { it.completed > 0 }
        val evolution = records
            .groupBy { YearMonth.from(it.date.withZoneSameInstant(zone)) }
            .map { (month, list) -> MonthPoint(month, list.sumOf { it.time.seconds } / list.size, list.size) }
            .sortedBy { it.month }
            .takeLast(MAX_EVOLUTION_MONTHS)
        return StatsSummary(
            completed = state.completedTotal,
            abandoned = state.abandonedTotal,
            completionRate = if (finished == 0) null else state.completedTotal.toDouble() / finished,
            perfectGames = state.perfectTotal,
            currentStreak = visibleStreak,
            maxStreak = state.streakMax,
            stickers = stickers.size,
            shinyStickers = stickers.count { it.shiny },
            pawsByMonth = paws.groupBy { YearMonth.parse(it.month) }.map { it.key to it.value.size }.sortedBy { it.first },
            byDifficulty = byDifficulty,
            evolution = evolution,
            history = records.sortedByDescending { it.date }.take(MAX_HISTORY)
        )
    }

    companion object {
        const val MAX_EVOLUTION_MONTHS = 6
        const val MAX_HISTORY = 30
    }
}
