package com.vandircavalheiro.sudokugatos.domain.game

import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class AbandonReason { GIVE_UP, OUT_OF_LIVES }

/**
 * Eventos emitidos pela lógica do Sudoku (D1). O jogo não conhece economia, anúncios, missões ou
 * figurinhas; esses módulos apenas reagem a estes eventos. Os campos cobrem o pool de missões
 * (B9.1): sem erros, dificuldade, dicas, tempo e contagem de partidas.
 */
sealed interface GameEvent {
    val boardUid: Long

    data class Completed(
        override val boardUid: Long,
        val difficulty: GameDifficulty,
        val type: GameType,
        val timeSeconds: Long,
        /** Vidas perdidas na partida (erros contados). */
        val mistakes: Int,
        val livesLeft: Int,
        /** Dicas comuns usadas (cada uma soma 30 s). */
        val hintsUsed: Int,
        /** Dicas avançadas aplicadas. */
        val advancedHintsUsed: Int,
        val perfectGame: Boolean,
        val isDailyChallenge: Boolean,
        /** Partida personalizada/importada (não rende Sachês). */
        val isCustomPuzzle: Boolean,
        val completedAtMillis: Long
    ) : GameEvent

    /** Uma partida nova começou (não vale para partidas retomadas). */
    data class Started(
        override val boardUid: Long,
        val difficulty: GameDifficulty,
        val type: GameType
    ) : GameEvent

    /** Uma vida foi recuperada; [origin] é `ad`, `sachets` ou `golden_sachets`. */
    data class LifeRecovered(
        override val boardUid: Long,
        val origin: String
    ) : GameEvent

    data class Mistake(
        override val boardUid: Long,
        val livesLeft: Int
    ) : GameEvent

    data class Abandoned(
        override val boardUid: Long,
        val difficulty: GameDifficulty,
        val type: GameType,
        val timeSeconds: Long,
        val reason: AbandonReason
    ) : GameEvent
}

/** Pedido de nova partida feito pela tela de resultado e consumido pela Home. */
data class NewGameRequest(val difficulty: GameDifficulty, val type: GameType)

@Singleton
class GameEventBus @Inject constructor() {
    @Volatile
    private var pendingNewGame: NewGameRequest? = null

    fun requestNewGame(difficulty: GameDifficulty, type: GameType) {
        pendingNewGame = NewGameRequest(difficulty, type)
    }

    fun consumeNewGameRequest(): NewGameRequest? = pendingNewGame.also { pendingNewGame = null }

    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    fun emit(event: GameEvent) {
        _events.tryEmit(event)
    }
}
