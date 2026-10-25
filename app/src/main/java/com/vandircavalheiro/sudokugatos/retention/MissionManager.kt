package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.config.GameSettings
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.economy.RewardManager
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Situação de uma missão do dia, para a Home e o resultado da partida. */
data class MissionStatus(
    val kind: MissionKind,
    val done: Boolean,
    val doubled: Boolean,
    val sachets: Int,
    /** Progresso textual da missão, quando faz sentido (ex.: "1/2"). */
    val progress: Pair<Int, Int>? = null
)

/** Missão concluída agora: Sachês, patinha (se concedida) e a avaliação do mês. */
data class MissionCompletion(
    val kind: MissionKind,
    val sachets: Int,
    val pawAwarded: Boolean,
    val evaluation: MonthEvaluation?
)

/**
 * Duas missões por dia (6.2, B9.1): a fixa é concluir o Desafio Diário e a variável vem do pool
 * configurável, sem repetir a do dia anterior. Cada missão concede Sachês e 1 Selo de Patinha, no
 * máximo uma vez por dia. O anúncio recompensado dobra **apenas** os Sachês, nunca a patinha. As
 * missões renovam à meia-noite local e a missão perdida simplesmente passa, sem mensagem negativa.
 */
@Singleton
class MissionManager @Inject constructor(
    private val store: RetentionStore,
    private val economy: EconomyManager,
    private val rewards: RewardManager,
    private val paws: PawSealManager,
    private val settings: GameSettings = GameSettings()
) {
    /** Garante que o estado das missões é o do dia [day]; no primeiro acesso do dia sorteia a missão 2. */
    suspend fun ensureDay(day: LocalDate): RetentionState = store.update { state ->
        if (state.missionsDay == day.toString()) state
        else state.copy(
            missionsDay = day.toString(),
            previousMission2Id = state.mission2Id,
            mission2Id = MissionRules.pickSecond(day, state.mission2Id, settings.value.mission2Pool).id,
            m1Done = false, m2Done = false, m1Doubled = false, m2Doubled = false, gamesToday = 0
        )
    }

    fun statuses(state: RetentionState): List<MissionStatus> {
        val second = MissionKind.fromId(state.mission2Id) ?: MissionKind.PERFECT_GAME
        return listOf(
            MissionStatus(MissionKind.DAILY_CHALLENGE, state.m1Done, state.m1Doubled, settings.value.missionSachetReward),
            MissionStatus(
                second, state.m2Done, state.m2Doubled, settings.value.missionSachetReward,
                progress = if (second == MissionKind.COMPLETE_TWO_GAMES) minOf(state.gamesToday, 2) to 2 else null
            )
        )
    }

    /** Missão 1: o Desafio Diário de [day] foi concluído. */
    suspend fun onDailyCompleted(day: LocalDate): MissionCompletion? {
        ensureDay(day)
        var newlyDone = false
        store.update { s ->
            if (s.m1Done) s else {
                newlyDone = true
                s.copy(m1Done = true)
            }
        }
        return if (newlyDone) complete(MissionKind.DAILY_CHALLENGE, MissionKind.DAILY_CHALLENGE.id, day) else null
    }

    /** Missão 2: uma partida (qualquer, exceto personalizada) foi concluída em [day]. */
    suspend fun onGameCompleted(
        difficulty: GameDifficulty,
        mistakes: Int,
        hintsUsed: Int,
        timeSeconds: Long,
        day: LocalDate
    ): MissionCompletion? {
        ensureDay(day)
        var done: MissionKind? = null
        store.update { s ->
            val kind = MissionKind.fromId(s.mission2Id) ?: return@update s
            val games = s.gamesToday + 1
            val reached = !s.m2Done &&
                MissionRules.isSecondMissionDone(kind, difficulty, mistakes, hintsUsed, timeSeconds, games)
            if (reached) done = kind
            s.copy(gamesToday = games, m2Done = s.m2Done || reached)
        }
        return done?.let { complete(it, MissionRules.SECOND_MISSION_PAW_ID, day) }
    }

    private suspend fun complete(kind: MissionKind, pawId: String, day: LocalDate): MissionCompletion {
        economy.earn(
            Currency.SACHET, settings.value.missionSachetReward, EconomySource.MISSION_REWARD,
            idempotencyKey = "mission_reward:$pawId:$day"
        )
        val evaluation = paws.award(pawId, day)
        Analytics.track(AnalyticsEvent.MISSION_COMPLETED, "mission" to kind.id, "paw" to (evaluation != null))
        return MissionCompletion(kind, settings.value.missionSachetReward, evaluation != null, evaluation)
    }

    /** Anúncio recompensado concluído: dobra somente os Sachês da missão, uma vez por missão e dia. */
    suspend fun doubleSachets(kind: MissionKind, day: LocalDate): Boolean {
        val state = ensureDay(day)
        val isFirst = kind == MissionKind.DAILY_CHALLENGE
        val completed = if (isFirst) state.m1Done else state.m2Done
        val alreadyDoubled = if (isFirst) state.m1Doubled else state.m2Doubled
        if (!completed || alreadyDoubled) return false
        val pawId = if (isFirst) kind.id else MissionRules.SECOND_MISSION_PAW_ID
        val granted = rewards.grantMissionDouble(pawId, day.toString(), settings.value.missionSachetReward)
        store.update { if (isFirst) it.copy(m1Doubled = true) else it.copy(m2Doubled = true) }
        return granted
    }
}
