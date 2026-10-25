package com.vandircavalheiro.sudokugatos.economy

import com.vandircavalheiro.sudokugatos.config.GameConfig
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Estoque de dicas (sumidouro de Sachês, B1). Cada dica da partida consome 1 do estoque; o jogador
 * pode comprar 1 dica com Sachês ou ganhar 1 assistindo a um anúncio recompensado.
 */
@Singleton
class HintsManager @Inject constructor(private val economy: EconomyManager) {
    val stock: Flow<Int> = economy.balanceFlow(Currency.HINT)

    /** Presente único de dicas para todo jogador novo (idempotente). */
    suspend fun grantInitialStockOnce() {
        economy.earn(
            Currency.HINT, GameConfig.INITIAL_HINT_STOCK, EconomySource.STARTER_PACK,
            idempotencyKey = INITIAL_STOCK_KEY
        )
    }

    suspend fun useOne(): SpendResult = economy.spend(Currency.HINT, 1, EconomySource.SPEND_HINT)

    /** Compra 1 dica gastando Sachês. Retorna o resultado do gasto; só credita a dica se deu certo. */
    suspend fun buyOneWithSachets(): SpendResult {
        val result = economy.spend(Currency.SACHET, GameConfig.HINT_COST_SACHETS, EconomySource.SPEND_HINT)
        if (result is SpendResult.Success) economy.earn(Currency.HINT, 1, EconomySource.GAMEPLAY)
        return result
    }

    /** Devolve a dica quando ela foi consumida mas não pôde ser aplicada. */
    suspend fun refundOne() {
        economy.earn(Currency.HINT, 1, EconomySource.GAMEPLAY)
    }

    suspend fun grantFromRewardedAd() {
        economy.earn(Currency.HINT, GameConfig.HINT_REWARD_AMOUNT, EconomySource.REWARD_AD)
    }

    private companion object {
        const val INITIAL_STOCK_KEY = "initial_hint_stock"
    }
}
