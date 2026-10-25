package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.domain.game.GameEvent
import com.vandircavalheiro.sudokugatos.domain.game.GameEventBus
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Tudo o que a conclusão de uma partida rendeu em retenção, para a tela de resultado. */
data class ResultSummary(
    val boardUid: Long,
    val missions: List<MissionCompletion>,
    val dailyCompletion: DailyCompletion?,
    val achievements: List<Achievement>,
    val sticker: StickerDefinition?,
    val stickerShiny: Boolean,
    val milestones: List<Int>
) {
    val hasContent get() = missions.isNotEmpty() || dailyCompletion != null || achievements.isNotEmpty() ||
        sticker != null || milestones.isNotEmpty()
}

/**
 * Liga o jogo à retenção: escuta os eventos do Sudoku (o jogo não conhece missões nem figurinhas) e
 * dispara Desafio Diário, sequência, missões, patinhas, conquistas e contadores. Cada passo é
 * idempotente, então um evento repetido não concede nada de novo.
 */
@Singleton
class RetentionCoordinator(
    private val events: GameEventBus,
    private val daily: DailyChallengeManager,
    private val missions: MissionManager,
    private val paws: PawSealManager,
    private val achievements: AchievementManager,
    private val store: RetentionStore,
    private val timeGuard: TimeGuard,
    private val scope: CoroutineScope
) {
    @Inject
    constructor(
        events: GameEventBus,
        daily: DailyChallengeManager,
        missions: MissionManager,
        paws: PawSealManager,
        achievements: AchievementManager,
        store: RetentionStore,
        timeGuard: TimeGuard
    ) : this(
        events, daily, missions, paws, achievements, store, timeGuard,
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
    )

    private val mutex = Mutex()
    private var started = false

    private val _summary = MutableStateFlow<ResultSummary?>(null)
    val summary: StateFlow<ResultSummary?> = _summary.asStateFlow()

    fun start() {
        if (started) return
        started = true
        scope.launch { events.events.collect { handle(it) } }
        scope.launch { onAppOpen() }
    }

    /** Ao abrir o app ou voltar ao primeiro plano: base do mês, missões do dia e conquistas. */
    suspend fun onAppOpen() = mutex.withLock {
        val day = timeGuard.today()
        paws.noteAppOpen(day)
        missions.ensureDay(day)
        paws.housekeeping(day)
        achievements.evaluate(silent = store.read().achievements.isEmpty())
    }

    private suspend fun handle(event: GameEvent) {
        when (event) {
            is GameEvent.Completed -> onCompleted(event)
            is GameEvent.Abandoned -> store.update { it.copy(abandonedTotal = it.abandonedTotal + 1) }
            is GameEvent.Mistake, is GameEvent.Started, is GameEvent.LifeRecovered -> Unit
        }
    }

    suspend fun onCompleted(event: GameEvent.Completed) = mutex.withLock {
        if (event.isCustomPuzzle) return@withLock
        val day = timeGuard.today()
        store.update {
            it.copy(
                completedTotal = it.completedTotal + 1,
                perfectTotal = it.perfectTotal + if (event.perfectGame) 1 else 0,
                challengeCompleted = it.challengeCompleted + if (event.difficulty == GameDifficulty.Challenge) 1 else 0
            )
        }
        paws.noteAppOpen(day)

        val completions = mutableListOf<MissionCompletion>()
        var dailyCompletion: DailyCompletion? = null
        if (daily.isDailyBoard(event.boardUid, day)) {
            dailyCompletion = daily.onCompleted(day)
            if (dailyCompletion != null) missions.onDailyCompleted(day)?.let { completions += it }
        }
        missions.onGameCompleted(event.difficulty, event.mistakes, event.hintsUsed, event.timeSeconds, day)
            ?.let { completions += it }
        val newAchievements = achievements.evaluate()

        val evaluations = completions.mapNotNull { it.evaluation }
        _summary.value = ResultSummary(
            boardUid = event.boardUid,
            missions = completions,
            dailyCompletion = dailyCompletion,
            achievements = newAchievements,
            sticker = evaluations.firstNotNullOfOrNull { it.sticker },
            stickerShiny = evaluations.any { it.shiny },
            milestones = evaluations.flatMap { it.milestones }
        )
    }
}
