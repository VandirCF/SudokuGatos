package com.vandircavalheiro.sudokugatos.stickers

import androidx.compose.ui.graphics.Color
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.config.GameConfig
import java.time.YearMonth

/** Coleção 1 — "Ano 1 do Gatil" (Nov/2026 a Out/2027). Coleção 2 deve estar cadastrada antes de Nov/2027. */
object StickerCatalog {
    private fun sticker(year: Int, month: Int, name: Int, desc: Int, accent: Long): StickerDefinition {
        val key = "%d_%02d".format(year, month)
        return StickerDefinition(
            id = "%d-%02d".format(year, month),
            yearMonth = YearMonth.of(year, month),
            nameRes = name,
            descriptionRes = desc,
            assetNormal = "sticker_c1_${key}_normal",
            assetShiny = "sticker_c1_${key}_brilhante",
            accentColor = Color(0xFF000000 or accent),
            collectionId = GameConfig.STICKER_COLLECTION_1_ID
        )
    }

    val collection1 = StickerCollection(
        id = GameConfig.STICKER_COLLECTION_1_ID,
        stickers = listOf(
            sticker(2026, 11, R.string.sticker_2026_11_name, R.string.sticker_2026_11_desc, 0xD9B58A),
            sticker(2026, 12, R.string.sticker_2026_12_name, R.string.sticker_2026_12_desc, 0x7CC6A4),
            sticker(2027, 1, R.string.sticker_2027_01_name, R.string.sticker_2027_01_desc, 0x7CC8E8),
            sticker(2027, 2, R.string.sticker_2027_02_name, R.string.sticker_2027_02_desc, 0xC39BD3),
            sticker(2027, 3, R.string.sticker_2027_03_name, R.string.sticker_2027_03_desc, 0xF5B7CF),
            sticker(2027, 4, R.string.sticker_2027_04_name, R.string.sticker_2027_04_desc, 0x85C1E9),
            sticker(2027, 5, R.string.sticker_2027_05_name, R.string.sticker_2027_05_desc, 0xF1A9A0),
            sticker(2027, 6, R.string.sticker_2027_06_name, R.string.sticker_2027_06_desc, 0xF0B27A),
            sticker(2027, 7, R.string.sticker_2027_07_name, R.string.sticker_2027_07_desc, 0xB9A28F),
            sticker(2027, 8, R.string.sticker_2027_08_name, R.string.sticker_2027_08_desc, 0xF7DC6F),
            sticker(2027, 9, R.string.sticker_2027_09_name, R.string.sticker_2027_09_desc, 0xA9DFBF),
            sticker(2027, 10, R.string.sticker_2027_10_name, R.string.sticker_2027_10_desc, 0xE59866)
        )
    )

    /** Coleções cadastradas por configuração (Remote Config); a Coleção 1 é sempre embutida. */
    @Volatile
    var remoteCollections: List<StickerCollection> = emptyList()

    val collections: List<StickerCollection> get() = listOf(collection1) + remoteCollections

    fun forMonth(month: YearMonth): StickerDefinition? =
        collections.firstNotNullOfOrNull { it.stickerFor(month) }
}
