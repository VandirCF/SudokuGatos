package com.vandircavalheiro.sudokugatos.ui.theme.cats

import androidx.compose.ui.graphics.Color
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.config.GameConfig

private fun c(hex: Long) = Color(0xFF000000 or hex)

@Suppress("LongParameterList")
private fun pal(
    bg: Long, surface: Long, primary: Long, onPrimary: Long, accent: Long,
    text: Long, textSecondary: Long, outline: Long, frame: Long,
    fixed: Long, user: Long, notes: Long, highlight: Long, error: Long = 0xC62828
) = ThemePalette(
    background = c(bg), surface = c(surface), primary = c(primary), onPrimary = c(onPrimary),
    accent = c(accent), text = c(text), textSecondary = c(textSecondary), outline = c(outline),
    error = c(error), boardFrame = c(frame), boardNumberFixed = c(fixed), boardNumberUser = c(user),
    boardNotes = c(notes), boardHighlight = c(highlight)
)

object ThemeCatalog {
    const val ORANGE = "gato_laranja"
    const val GRAY = "gato_cinza"
    const val WHITE = "gato_branco"
    const val SIAMESE = "gato_siames"
    const val TUXEDO = "gato_frajola"
    const val CALICO = "gato_tricolor"
    const val BENGAL = "gato_bengal"
    const val NALA = "nala"
    const val PRETINHO = "pretinho"

    val all: List<ThemeDefinition> = listOf(
        ThemeDefinition(
            id = ORANGE, nameRes = R.string.theme_cat_orange, descriptionRes = R.string.theme_cat_orange_desc,
            level = ThemeLevel.FREE, unlock = ThemeUnlock.FREE, price = null,
            light = pal(0xFFF3E3, 0xFFFAF2, 0xB8560B, 0xFFFFFF, 0xF2A33A, 0x4A2C14, 0x7A5636, 0xC9A57E, 0x8A4A1E, 0x4A2C14, 0xA84E08, 0x8C6A4A, 0xF2A33A),
            dark = pal(0x2A1A0E, 0x3A2515, 0xF2A33A, 0x2A1A0E, 0xE8832A, 0xFFEBD2, 0xD2B08A, 0x7A5636, 0xD9A066, 0xFFEBD2, 0xF2A33A, 0xC9A57E, 0xE8832A, 0xFF8A80),
            cat = CatLook(c(0xE8832A), c(0xB8560B), c(0xF8C9A0), c(0x9BD14B), CatPattern.STRIPES)
        ),
        ThemeDefinition(
            id = GRAY, nameRes = R.string.theme_cat_gray, descriptionRes = R.string.theme_cat_gray_desc,
            level = ThemeLevel.FREE, unlock = ThemeUnlock.FREE, price = null,
            light = pal(0xEEF1F5, 0xFAFBFC, 0x4A6178, 0xFFFFFF, 0x8AA4BD, 0x1F2933, 0x52606D, 0xB4BEC9, 0x52606D, 0x1F2933, 0x3A5878, 0x6B7885, 0x8AA4BD),
            dark = pal(0x171B20, 0x222830, 0x9FB6CC, 0x171B20, 0x7B93AA, 0xE8EDF2, 0xB4BEC9, 0x52606D, 0x9FB6CC, 0xE8EDF2, 0x9FB6CC, 0x8895A3, 0x7B93AA, 0xFF8A80),
            cat = CatLook(c(0x9AA5B1), c(0x6B7885), c(0xE4B8C4), c(0xF2C14E), CatPattern.STRIPES)
        ),
        ThemeDefinition(
            id = WHITE, nameRes = R.string.theme_cat_white, descriptionRes = R.string.theme_cat_white_desc,
            level = ThemeLevel.GATEIRO, unlock = ThemeUnlock.SACHETS, price = GameConfig.THEME_PRICE_GATEIRO_SACHETS,
            light = pal(0xFBF8F6, 0xFFFFFF, 0xB24A73, 0xFFFFFF, 0xF4C2D0, 0x3B2F35, 0x6B5A63, 0xDCCDD3, 0x8E5A72, 0x3B2F35, 0x2F6DA3, 0x7A6A72, 0xF4C2D0),
            dark = pal(0x211A1E, 0x2D2429, 0xF1A7C0, 0x211A1E, 0x7FB2E0, 0xF7EEF2, 0xCDB9C2, 0x6B5A63, 0xF1A7C0, 0xF7EEF2, 0x8FC1EE, 0xB6A3AC, 0x7FB2E0, 0xFF8A80),
            cat = CatLook(c(0xFBF7F4), c(0xD9CFCB), c(0xF4C2D0), c(0x5BB5F0))
        ),
        ThemeDefinition(
            id = SIAMESE, nameRes = R.string.theme_cat_siamese, descriptionRes = R.string.theme_cat_siamese_desc,
            level = ThemeLevel.GATEIRO, unlock = ThemeUnlock.SACHETS, price = GameConfig.THEME_PRICE_GATEIRO_SACHETS,
            light = pal(0xF6EBDD, 0xFFF9F0, 0x5B3A29, 0xFFFFFF, 0x3F79B5, 0x33231A, 0x6B5444, 0xCDB7A0, 0x5B3A29, 0x33231A, 0x2F68A3, 0x7D6552, 0x8DB6DE),
            dark = pal(0x22170F, 0x30221A, 0xD9B391, 0x22170F, 0x7DB1E8, 0xF6EBDD, 0xCDB7A0, 0x6B5444, 0xD9B391, 0xF6EBDD, 0x8DBDF0, 0xB59F8B, 0x7DB1E8, 0xFF8A80),
            cat = CatLook(c(0xEFDCC0), c(0x6B4632), c(0xC9A187), c(0x4A8FD8), CatPattern.POINTS, c(0x6B4632))
        ),
        ThemeDefinition(
            id = TUXEDO, nameRes = R.string.theme_cat_tuxedo, descriptionRes = R.string.theme_cat_tuxedo_desc,
            level = ThemeLevel.GATEIRO_ESPECIAL, unlock = ThemeUnlock.GOLDEN_SACHETS, price = GameConfig.THEME_PRICE_ESPECIAL_GOLDEN,
            light = pal(0xFFFFFF, 0xF4F4F4, 0x111111, 0xFFFFFF, 0x6B6B6B, 0x111111, 0x4A4A4A, 0x9E9E9E, 0x000000, 0x000000, 0x0B57D0, 0x4A4A4A, 0xD0D0D0),
            dark = pal(0x000000, 0x141414, 0xFFFFFF, 0x000000, 0xB0B0B0, 0xFFFFFF, 0xC8C8C8, 0x6E6E6E, 0xFFFFFF, 0xFFFFFF, 0x8AB4F8, 0xB0B0B0, 0x6A6A6A, 0xFF8A80),
            cat = CatLook(c(0x1E1E1E), c(0x000000), c(0xE8B4BC), c(0xF2D14E), CatPattern.TUXEDO, c(0xFFFFFF))
        ),
        ThemeDefinition(
            id = CALICO, nameRes = R.string.theme_cat_calico, descriptionRes = R.string.theme_cat_calico_desc,
            level = ThemeLevel.GATEIRO_ESPECIAL, unlock = ThemeUnlock.GOLDEN_SACHETS, price = GameConfig.THEME_PRICE_ESPECIAL_GOLDEN,
            light = pal(0xFFF6EC, 0xFFFFFF, 0xB8470F, 0xFFFFFF, 0xF2B84B, 0x2B2220, 0x5E4D47, 0xD8C3B5, 0x2B2220, 0x2B2220, 0xB8470F, 0x7A675F, 0xF2B84B),
            dark = pal(0x1E1816, 0x2B2321, 0xF2A35E, 0x1E1816, 0xF2D07A, 0xFFF6EC, 0xD8C3B5, 0x6E5C54, 0xFFF6EC, 0xFFF6EC, 0xF2A35E, 0xBBA79D, 0xF2B84B, 0xFF8A80),
            cat = CatLook(c(0xFBF4EA), c(0xD9CBB8), c(0xF4C2B0), c(0x7FC8A0), CatPattern.CALICO, c(0xE8832A))
        ),
        ThemeDefinition(
            id = BENGAL, nameRes = R.string.theme_cat_bengal, descriptionRes = R.string.theme_cat_bengal_desc,
            level = ThemeLevel.GATEIRO_EPICO, unlock = ThemeUnlock.PREMIUM, price = GameConfig.THEME_PRICE_EPICO_GOLDEN,
            light = pal(0xFFF8E1, 0xFFFDF5, 0x8A5A00, 0xFFFFFF, 0xD4A017, 0x2B1D00, 0x6B5420, 0xD9C27A, 0x7A5200, 0x2B1D00, 0x8A5A00, 0x7C6830, 0xE6C14F),
            dark = pal(0x17110A, 0x241A0E, 0xE6B84A, 0x17110A, 0xC98A1B, 0xFFF1CC, 0xD9C27A, 0x7A6330, 0xE6B84A, 0xFFF1CC, 0xF0C75E, 0xB59B58, 0xC98A1B, 0xFF8A80),
            cat = CatLook(c(0xE0A63A), c(0x6B3F00), c(0xF5D9A0), c(0x7FD27A), CatPattern.ROSETTES, c(0x6B3F00))
        ),
        ThemeDefinition(
            id = NALA, nameRes = R.string.theme_cat_nala, descriptionRes = R.string.theme_cat_nala_desc,
            level = ThemeLevel.GATEIRO_EPICO, unlock = ThemeUnlock.PREMIUM, price = GameConfig.THEME_PRICE_EPICO_GOLDEN,
            light = pal(0xF7F2EC, 0xFFFFFF, 0x6B584A, 0xFFFFFF, 0x9DA84B, 0x2A211C, 0x5E5046, 0xD3C6B9, 0x6B584A, 0x2A211C, 0x56671A, 0x7B6D61, 0xD9DFA8),
            dark = pal(0x181410, 0x261F1A, 0xC9B8A8, 0x181410, 0xB5C25A, 0xF5EFE8, 0xCDBFB2, 0x6B5C50, 0xC9B8A8, 0xF5EFE8, 0xC5D26A, 0xA89A8C, 0x5C6325, 0xFF8A80),
            cat = CatLook(c(0xFAF7F4), c(0xB9AEA6), c(0xF4C2D0), c(0x9DA84B), CatPattern.TABBY_CAP, c(0x75675C))
        ),
        ThemeDefinition(
            id = PRETINHO, nameRes = R.string.theme_cat_pretinho, descriptionRes = R.string.theme_cat_pretinho_desc,
            level = ThemeLevel.GATEIRO_LENDARIO, unlock = ThemeUnlock.COLLECTION, price = null,
            light = pal(0xEFEAE2, 0xFBF8F2, 0x1B1B1B, 0xF5C242, 0xE0A100, 0x141414, 0x4F4A42, 0xBDB6A8, 0x141414, 0x141414, 0x8A5A00, 0x6A645A, 0xF5C242),
            dark = pal(0x050505, 0x111111, 0xF5C242, 0x050505, 0x7ED957, 0xF5F0E6, 0xC4BCAD, 0x5A5448, 0xF5C242, 0xF5F0E6, 0xF5C242, 0xA39B8C, 0x4A3F18, 0xFF8A80),
            cat = CatLook(c(0x1B1B1B), c(0x000000), c(0x4A3A3A), c(0xFFB300), CatPattern.GLOW, c(0x000000))
        )
    )

    private val byId = all.associateBy { it.id }

    val default: ThemeDefinition = byId.getValue(GameConfig.DEFAULT_THEME_ID)

    fun find(id: String?): ThemeDefinition? = byId[id]

    /** Temas 1 a 8, base da coleção que libera o Pretinho. */
    val collectable: List<ThemeDefinition> get() = all.filter { it.id != PRETINHO }
}
