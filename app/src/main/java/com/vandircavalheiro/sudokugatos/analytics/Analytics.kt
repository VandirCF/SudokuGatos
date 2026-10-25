package com.vandircavalheiro.sudokugatos.analytics

import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.domain.game.GameEvent
import com.vandircavalheiro.sudokugatos.domain.game.GameEventBus
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Ponto de acesso único para registrar eventos de qualquer camada (managers, view models, workers)
 * sem espalhar o [AnalyticsManager] por todos os construtores. O app instala o gerenciador real na
 * inicialização; sem isso (testes) o padrão é um gerenciador desligado que não faz nada.
 */
object Analytics {
    @Volatile
    var manager: AnalyticsManager = AnalyticsManager.disabled()

    fun track(event: AnalyticsEvent, vararg params: Pair<String, Any?>) = manager.track(event, *params)
}

/**
 * Traduz o que já circula no app em eventos de analytics: os eventos do jogo (o Sudoku não conhece
 * analytics) e os lançamentos da economia (Sachês ganhos e gastos, compras de Sachês Dourados).
 */
@Singleton
class AnalyticsCoordinator(
    private val events: GameEventBus,
    private val economy: EconomyManager,
    private val scope: CoroutineScope
) {
    @Inject
    constructor(events: GameEventBus, economy: EconomyManager) :
        this(events, economy, CoroutineScope(SupervisorJob() + Dispatchers.Default))

    private var started = false

    fun start() {
        if (started) return
        started = true
        economy.entryListener = { currency, amount, source -> onEconomy(currency, amount, source) }
        scope.launch { events.events.collect { onGameEvent(it) } }
    }

    private fun onEconomy(currency: Currency, amount: Int, source: EconomySource) {
        when {
            currency == Currency.SACHET && amount > 0 ->
                Analytics.track(AnalyticsEvent.SACHETS_EARNED, "source" to source.id, "amount" to amount)
            currency == Currency.SACHET && amount < 0 ->
                Analytics.track(AnalyticsEvent.SACHETS_SPENT, "source" to source.id, "amount" to -amount)
            currency == Currency.GOLDEN && amount > 0 && source == EconomySource.GOLDEN_PURCHASE ->
                Analytics.track(AnalyticsEvent.GOLDEN_SACHETS_PURCHASED, "amount" to amount)
            currency == Currency.GOLDEN && amount < 0 ->
                Analytics.track(AnalyticsEvent.GOLDEN_SACHETS_SPENT, "source" to source.id, "amount" to -amount)
        }
    }

    private fun onGameEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Started -> Analytics.track(
                AnalyticsEvent.GAME_STARTED, "difficulty" to name(event.difficulty), "type" to name(event.type)
            )
            is GameEvent.Completed -> Analytics.track(
                AnalyticsEvent.GAME_COMPLETED, "difficulty" to name(event.difficulty), "type" to name(event.type),
                "seconds" to event.timeSeconds, "mistakes" to event.mistakes, "hints" to event.hintsUsed,
                "perfect" to event.perfectGame
            )
            is GameEvent.Abandoned -> Analytics.track(
                AnalyticsEvent.GAME_ABANDONED, "difficulty" to name(event.difficulty), "type" to name(event.type),
                "seconds" to event.timeSeconds, "reason" to name(event.reason)
            )
            is GameEvent.Mistake -> Analytics.track(AnalyticsEvent.LIFE_LOST, "lives_left" to event.livesLeft)
            is GameEvent.LifeRecovered -> Analytics.track(AnalyticsEvent.LIFE_RECOVERED, "origin" to event.origin)
        }
    }

    private fun name(value: Enum<*>) = value.name.lowercase()
}
