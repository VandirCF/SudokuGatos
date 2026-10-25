package com.vandircavalheiro.sudokugatos.economy

import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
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

/** Dados do comparativo discreto do fim da partida (sem Premium). */
data class PremiumComparison(val sachetsWithPremium: Int, val hasNoAds: Boolean)

/** Conta partidas para mostrar o comparativo do Premium a cada N (B8/5.5). */
interface ComparisonCounter {
    suspend fun shouldShowComparison(frequency: Int): Boolean
}

@Singleton
class RewardManager @Inject constructor(
    private val economy: EconomyManager,
    private val entitlement: EntitlementManager,
    private val comparisonCounter: ComparisonCounter,
    private val settings: com.vandircavalheiro.sudokugatos.config.GameSettings = com.vandircavalheiro.sudokugatos.config.GameSettings()
) {
    /** Sem direitos de compra (testes e usos sem Premium). */
    constructor(economy: EconomyManager) : this(
        economy, EntitlementManager(),
        object : ComparisonCounter {
            override suspend fun shouldShowComparison(frequency: Int) = false
        }
    )

    /**
     * Quanto o Premium renderia nesta partida (+25%), se o jogador não tem Premium e é a vez do
     * comparativo (1 a cada `PREMIUM_COMPARISON_FREQUENCY` partidas). Nulo caso contrário.
     */
    suspend fun premiumComparison(breakdown: RewardBreakdown): PremiumComparison? {
        if (entitlement.isPremiumActive.value || breakdown.subtotal <= 0) return null
        if (!comparisonCounter.shouldShowComparison(settings.value.premiumComparisonFrequency)) return null
        val withPremium = (breakdown.subtotal * GameConfig.PREMIUM_SACHET_BONUS).roundToInt() + breakdown.subtotal
        return PremiumComparison(withPremium, entitlement.ownsNoAds.value)
    }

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
        premiumActive: Boolean = entitlement.isPremiumActive.value,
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
    suspend fun grant(
        gameUid: Long,
        breakdown: RewardBreakdown,
        premiumProvisional: Boolean = entitlement.premiumProvisional.value
    ): Boolean {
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
                provisional = premiumProvisional, relatedPurchaseToken = entitlement.premiumToken.value,
                idempotencyKey = "game_reward_premium:$gameUid"
            )
        }
        return granted
    }

    /**
     * Rewarded de "dobrar": concede a diferença (multiplicador - 1) sobre a recompensa já recebida,
     * uma única vez por partida. A parcela Premium segue registrada à parte.
     */
    suspend fun grantDouble(
        gameUid: Long,
        breakdown: RewardBreakdown,
        premiumProvisional: Boolean = entitlement.premiumProvisional.value
    ): Boolean {
        val factor = GameConfig.REWARDED_MULTIPLIER - 1
        var granted = false
        if (breakdown.commonPart > 0) {
            granted = economy.earn(
                Currency.SACHET, breakdown.commonPart * factor, EconomySource.REWARD_AD,
                idempotencyKey = "game_reward_double:$gameUid"
            ) is EarnResult.Granted
        }
        if (breakdown.premiumPart > 0) {
            economy.earn(
                Currency.SACHET, breakdown.premiumPart * factor, EconomySource.PREMIUM_BONUS,
                provisional = premiumProvisional, relatedPurchaseToken = entitlement.premiumToken.value,
                idempotencyKey = "game_reward_double_premium:$gameUid"
            )
        }
        return granted
    }

    /**
     * Dobra somente os Sachês de uma missão diária (uma vez por missão e dia). Patinhas pertencem ao
     * StorageManager e nunca passam por aqui: anúncio algum concede patinha (B9.1).
     */
    suspend fun grantMissionDouble(missionId: String, dayKey: String, missionSachets: Int): Boolean {
        val extra = missionSachets * (GameConfig.REWARDED_MULTIPLIER - 1)
        if (extra <= 0) return false
        return economy.earn(
            Currency.SACHET, extra, EconomySource.REWARD_AD,
            idempotencyKey = "mission_double:$missionId:$dayKey"
        ) is EarnResult.Granted
    }

    /** Rewarded da loja: pequena quantia de Sachês (o limite diário é de [AdManager]). */
    suspend fun grantStoreSachets(): Boolean =
        economy.earn(Currency.SACHET, GameConfig.REWARDED_STORE_SACHETS, EconomySource.REWARD_AD) is EarnResult.Granted
}
