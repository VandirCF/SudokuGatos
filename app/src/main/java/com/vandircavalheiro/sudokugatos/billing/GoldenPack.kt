package com.vandircavalheiro.sudokugatos.billing

import com.vandircavalheiro.sudokugatos.config.GameConfig

/**
 * Pacote de Sachês Dourados (produto consumível do Google Play). O preço real vem do Play; o
 * [fallbackPrice] só alimenta o provedor simulado do modo de teste.
 */
data class GoldenPack(
    val productId: String,
    val goldenAmount: Int,
    val highlighted: Boolean,
    val fallbackPrice: String
)

object GoldenPacks {
    val all: List<GoldenPack> = listOf(
        GoldenPack(GameConfig.GOLDEN_PACK_SMALL_ID, GameConfig.GOLDEN_PACK_SMALL_AMOUNT, false, "R$ 4,99"),
        GoldenPack(GameConfig.GOLDEN_PACK_MEDIUM_ID, GameConfig.GOLDEN_PACK_MEDIUM_AMOUNT, true, "R$ 12,99"),
        GoldenPack(GameConfig.GOLDEN_PACK_LARGE_ID, GameConfig.GOLDEN_PACK_LARGE_AMOUNT, false, "R$ 27,99")
    )

    fun find(productId: String): GoldenPack? = all.firstOrNull { it.productId == productId }
}
