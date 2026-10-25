package com.vandircavalheiro.sudokugatos.stickers

import android.content.Context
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
    val collectionId: String,
    /** Textos por idioma (pt, es, en) das figurinhas cadastradas por configuração; vazio nas embutidas. */
    val names: Map<String, String>? = null,
    val descriptions: Map<String, String>? = null,
    /** Endereço https de onde baixar os assets sob demanda (coleções por configuração). */
    val assetBaseUrl: String? = null
) {
    fun name(context: Context): String = nameRes.takeIf { it != 0 }?.let(context::getString)
        ?: pick(names, context)

    fun description(context: Context): String = descriptionRes.takeIf { it != 0 }?.let(context::getString)
        ?: pick(descriptions, context)

    private fun pick(texts: Map<String, String>?, context: Context): String {
        if (texts.isNullOrEmpty()) return id
        val language = context.resources.configuration.locales[0].language
        return texts[language] ?: texts["pt"] ?: texts.values.first()
    }
}

data class StickerCollection(
    val id: String,
    val stickers: List<StickerDefinition>
) {
    val first: YearMonth get() = stickers.minOf { it.yearMonth }
    val last: YearMonth get() = stickers.maxOf { it.yearMonth }

    fun stickerFor(month: YearMonth): StickerDefinition? = stickers.firstOrNull { it.yearMonth == month }
}
