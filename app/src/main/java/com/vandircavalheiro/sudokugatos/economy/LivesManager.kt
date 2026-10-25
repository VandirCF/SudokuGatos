package com.vandircavalheiro.sudokugatos.economy

import com.vandircavalheiro.sudokugatos.config.GameConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Regras de vidas por partida. O estado persistido é (erros contados, recuperações); as vidas
 * restantes são derivadas, então reiniciar o app no meio da partida mantém tudo consistente.
 */
@Singleton
class LivesManager @Inject constructor(private val economy: EconomyManager) {
    val maxLives: Int get() = GameConfig.STARTING_LIVES

    fun livesLeft(mistakes: Int, recoveries: Int): Int =
        (GameConfig.STARTING_LIVES + recoveries - mistakes).coerceAtLeast(0)

    fun canRecover(recoveries: Int): Boolean = recoveries < GameConfig.MAX_LIFE_RECOVERIES_PER_GAME

    /** Gasta Sachês Dourados para recuperar 1 vida (Fase 4). */
    suspend fun recoverWithGoldenSachets(): SpendResult =
        economy.spend(Currency.GOLDEN, GameConfig.LIFE_COST_GOLDEN_SACHETS, EconomySource.SPEND_LIFE)

    /** Gasta Sachês para recuperar 1 vida. O chamador incrementa as recuperações da partida. */
    suspend fun recoverWithSachets(): SpendResult =
        economy.spend(Currency.SACHET, GameConfig.LIFE_COST_SACHETS, EconomySource.SPEND_LIFE)
}
