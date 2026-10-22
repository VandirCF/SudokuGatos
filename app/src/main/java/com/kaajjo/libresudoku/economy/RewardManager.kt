package com.kaajjo.libresudoku.economy

import com.kaajjo.libresudoku.config.GameConfig
import com.kaajjo.libresudoku.core.qqwing.GameDifficulty
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Detalhamento da recompensa de uma partida (B1).
 * recompensa = base × (1 + bônus_vidas); a parcela Premium é registrada à parte (reversão, B6);
 * o rewarded de dobrar multiplica o total.
 */
data class RewardBreakdown(
    val base: Int,
    val livesLeft: Int,
    val livesBonus: Double,
    /** base × (1 + bônus de vidas), arredondado. */
    val subtotal: Int,
    /** Parcela do Premium (já multiplicada). 0 quando não há Premium. */
    val premiumPart: Int,
    val multiplier: Int
) {
    /** Parte comum, já multiplicada. */
    val commonPart: Int get() = subtotal * multiplier
    val total: Int get() = commonPart + premiumPart
    val perfectGame: Boolean get() = livesBonus >= GameConfig.BONUS_PERFECT_GAME
}

@Singleton
class RewardManager @Inject constructor(private val economy: EconomyManager) {

    /** Partidas personalizadas/importadas não rendem Sachês (evita farm por importação). */
    fun baseFor(difficulty: GameDifficulty): Int = when (difficulty) {
        GameDifficulty.Simple, GameDifficulty.Easy -> GameConfig.REWARD_EASY
        GameDifficulty.Moderate -> GameConfig.REWARD_MEDIUM
        GameDifficulty.Hard -> GameConfig.REWARD_HARD
        GameDifficulty.Challenge -> GameConfig.REWARD_EXPERT
        GameDifficulty.Custom, GameDifficulty.Unspecified -> 0
    }

    fun livesBonus(livesLeft: Int): Double = when {
        livesLeft >= GameConfig.STARTING_LIVES -> GameConfig.BONUS_PERFECT_GAME
        livesLeft == 2 -> GameConfig.BONUS_TWO_LIVES
        else -> GameConfig.BONUS_ONE_LIFE
    }

    fun calculate(
        difficulty: GameDifficulty,
        livesLeft: Int,
        premiumActive: Boolean = false,
        doubled: Boolean = false
    ): RewardBreakdown {
        val base = baseFor(difficulty)
        val bonus = livesBonus(livesLeft)
        val subtotal = (base * (1 + bonus)).roundToInt()
        val multiplier = if (doubled) GameConfig.REWARDED_MULTIPLIER else 1
        val premium = if (premiumActive) (subtotal * GameConfig.PREMIUM_SACHET_BONUS).roundToInt() * multiplier else 0
        return RewardBreakdown(base, livesLeft, bonus, subtotal, premium, multiplier)
    }

    /** Concede a recompensa uma única vez por partida (idempotente). Retorna true se concedeu agora. */
    suspend fun grant(gameUid: Long, breakdown: RewardBreakdown, premiumProvisional: Boolean = false): Boolean {
        var granted = false
        if (breakdown.commonPart > 0) {
            granted = economy.earn(
                Currency.SACHET, breakdown.commonPart, EconomySource.GAMEPLAY,
                idempotencyKey = "game_reward:$gameUid"
            ) is EarnResult.Granted
        }
        if (breakdown.premiumPart > 0) {
            economy.earn(
                Currency.SACHET, breakdown.premiumPart, EconomySource.PREMIUM_BONUS,
                provisional = premiumProvisional, idempotencyKey = "game_reward_premium:$gameUid"
            )
        }
        return granted
    }
}
