package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.config.GameSettings
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.core.qqwing.QQWingControllerV2
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.core.utils.SudokuParser
import com.vandircavalheiro.sudokugatos.data.database.model.SudokuBoard
import com.vandircavalheiro.sudokugatos.domain.repository.BoardRepository
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.economy.SpendResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** O que mudou ao concluir o Desafio Diário. */
data class DailyCompletion(
    val streak: Int,
    val usedProtection: Boolean,
    /** Sachês do prêmio de sequência (1, 3, 7, 30 dias); 0 quando o dia não é marco. */
    val streakRewardSachets: Int
)

/**
 * Desafio Diário (6.1): um Sudoku por dia gerado a partir da **semente da data**, então o mesmo dia
 * produz o mesmo tabuleiro (para o mesmo código; o gerador tem um limite de tempo que, no pior
 * caso, pode divergir). O tabuleiro do dia fica guardado, então reabrir o app não gera outro.
 * Também cuida da sequência 🔥 e da proteção de sequência.
 */
@Singleton
class DailyChallengeManager(
    private val boards: BoardRepository,
    private val store: RetentionStore,
    private val economy: EconomyManager,
    private val timeGuard: TimeGuard,
    private val settings: GameSettings = GameSettings(),
    private val generatorFor: (Long) -> QQWingControllerV2
) {
    @Inject
    constructor(
        boards: BoardRepository,
        store: RetentionStore,
        economy: EconomyManager,
        timeGuard: TimeGuard,
        settings: GameSettings = GameSettings()
    ) : this(boards, store, economy, timeGuard, settings, { seed -> QQWingControllerV2(random = Random(seed)) })

    private val mutex = Mutex()

    fun difficultyFor(day: LocalDate): GameDifficulty = DailyRules.difficultyFor(day)

    /** Id do tabuleiro de hoje (gera e guarda se ainda não existe). */
    suspend fun ensureTodayBoard(): Long = mutex.withLock {
        val day = timeGuard.today()
        val state = store.read()
        if (state.dailyDay == day.toString() && state.dailyUid > 0 && boardExists(state.dailyUid)) {
            return@withLock state.dailyUid
        }
        val difficulty = difficultyFor(day)
        val result = generatorFor(DailyRules.seedFor(day, difficulty)).generate(GameType.Default9x9, difficulty)
        check(result.solutionCount == 1) { "Generated puzzle is not unique" }
        val parser = SudokuParser()
        val uid = boards.insert(
            SudokuBoard(
                uid = 0,
                initialBoard = parser.boardToString(result.puzzle),
                solvedBoard = parser.boardToString(result.solution),
                difficulty = result.difficulty,
                type = GameType.Default9x9,
                killerCages = null,
                ratingMetadata = result.ratingMetadata
            )
        )
        store.update { it.copy(dailyDay = day.toString(), dailyUid = uid, dailyDifficulty = result.difficulty.name) }
        uid
    }

    private suspend fun boardExists(uid: Long) = runCatching { boards.get(uid) }.isSuccess

    /** A partida [boardUid] é o Desafio Diário de [day]? */
    suspend fun isDailyBoard(boardUid: Long, day: LocalDate): Boolean {
        val state = store.read()
        return state.dailyUid == boardUid && state.dailyDay == day.toString()
    }

    /**
     * Conclusão do Desafio de [day]. Conta uma única vez por dia; atualiza a sequência (com
     * proteção, se houver) e concede o prêmio de sequência dos marcos, de forma idempotente.
     * Retorna nulo se este dia já tinha sido concluído.
     */
    suspend fun onCompleted(day: LocalDate): DailyCompletion? {
        var advance: StreakAdvance? = null
        store.update { state ->
            if (state.dailyCompletedDay == day.toString()) return@update state
            val a = StreakRules.advance(
                state.streakCount, state.streakMax, state.streakLastDay?.let(LocalDate::parse),
                state.streakStartDay?.let(LocalDate::parse), state.protections, day
            )
            advance = a
            state.copy(
                dailyCompletedDay = day.toString(), streakCount = a.count, streakMax = a.max,
                streakLastDay = day.toString(), streakStartDay = a.startDay.toString(), protections = a.protections
            )
        }
        val a = advance ?: return null
        Analytics.track(AnalyticsEvent.DAILY_CHALLENGE_COMPLETED, "difficulty" to difficultyFor(day).name.lowercase())
        Analytics.track(AnalyticsEvent.STREAK_UPDATED, "streak" to a.count)
        if (a.usedProtection) Analytics.track(AnalyticsEvent.STREAK_PROTECTED, "streak" to a.count)
        val reward = settings.value.streakRewards[a.count] ?: 0
        if (reward > 0) {
            economy.earn(
                Currency.SACHET, reward, EconomySource.STREAK_REWARD,
                idempotencyKey = "streak_reward:${a.startDay}:${a.count}"
            )
        }
        return DailyCompletion(a.count, a.usedProtection, reward)
    }

    /** Sequência visível hoje (zerada se passou mais de um dia sem proteção). */
    fun visibleStreak(state: RetentionState): Int = StreakRules.visibleCount(
        state.streakCount, state.streakLastDay?.let(LocalDate::parse), state.protections, timeGuard.today()
    )

    /** Compra uma proteção de sequência com Sachês ou Sachês Dourados (no máximo [MAX_PROTECTIONS]). */
    suspend fun buyProtection(currency: Currency): SpendResult? {
        val state = store.read()
        if (state.protections >= MAX_PROTECTIONS) return null
        val cost = if (currency == Currency.GOLDEN) settings.value.streakProtectionCostGolden
        else settings.value.streakProtectionCostSachets
        val result = economy.spend(currency, cost, EconomySource.SPEND_STREAK_PROTECTION)
        if (result is SpendResult.Success) store.update { it.copy(protections = it.protections + 1) }
        return result
    }

    companion object {
        const val MAX_PROTECTIONS = 2
    }
}
