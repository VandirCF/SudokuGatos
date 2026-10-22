package com.kaajjo.libresudoku.stickers

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import java.time.YearMonth

/**
 * Figurinha mensal. Os nomes de asset apontam para drawables (ex.: `sticker_c1_2026_11_normal`);
 * a arte final pode trocar os arquivos mantendo os nomes, e coleções futuras podem usar outros nomes.
 */
data class StickerDefinition(
    val id: String,
    val yearMonth: YearMonth,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val assetNormal: String,
    val assetShiny: String,
    val shinyAnimated: Boolean = true,
    val accentColor: Color,
    val collectionId: String
)

data class StickerCollection(
    val id: String,
    val stickers: List<StickerDefinition>
) {
    val first: YearMonth get() = stickers.minOf { it.yearMonth }
    val last: YearMonth get() = stickers.maxOf { it.yearMonth }

    fun stickerFor(month: YearMonth): StickerDefinition? = stickers.firstOrNull { it.yearMonth == month }
}
