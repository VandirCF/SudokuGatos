package com.vandircavalheiro.sudokugatos.ui.theme.cats

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ui.theme.ColorUtils.blend
import com.vandircavalheiro.sudokugatos.ui.theme.SudokuBoardColorsImpl

enum class ThemeLevel(@StringRes val labelRes: Int) {
    FREE(R.string.theme_level_free),
    GATEIRO(R.string.theme_level_gateiro),
    GATEIRO_ESPECIAL(R.string.theme_level_especial),
    GATEIRO_EPICO(R.string.theme_level_epico),
    GATEIRO_LENDARIO(R.string.theme_level_lendario)
}

enum class ThemeUnlock { FREE, SACHETS, GOLDEN_SACHETS, PREMIUM, COLLECTION }

enum class CatPattern { NONE, STRIPES, POINTS, TUXEDO, CALICO, ROSETTES, GLOW, TABBY_CAP }

/** Aparência do gato desenhado em Compose (menu, vitória, loja). Os pontos de cor vêm do tema. */
data class CatLook(
    val fur: Color,
    val furShade: Color,
    val innerEar: Color,
    val eyes: Color,
    val pattern: CatPattern = CatPattern.NONE,
    val patternColor: Color = furShade
)

/** Paleta de um tema em um modo (claro ou escuro). */
data class ThemePalette(
    val background: Color,
    val surface: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val text: Color,
    val textSecondary: Color,
    val outline: Color,
    val error: Color,
    val boardFrame: Color,
    val boardNumberFixed: Color,
    val boardNumberUser: Color,
    val boardNotes: Color,
    val boardHighlight: Color
) {
    fun toColorScheme(dark: Boolean, amoled: Boolean): ColorScheme {
        val bg = if (dark && amoled) Color.Black else background
        val surf = if (dark && amoled) background.blend(Color.Black, 0.6f) else surface
        val onAccent = if (accent.luminance() > 0.45f) Color(0xFF1A1A1A) else Color.White
        val secondaryContainer = accent.blend(bg, 0.65f)
        val base = if (dark) darkColorScheme() else lightColorScheme()
        return base.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.blend(bg, 0.78f),
            onPrimaryContainer = text,
            inversePrimary = accent,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = secondaryContainer,
            onTertiaryContainer = text,
            background = bg,
            onBackground = text,
            surface = surf,
            onSurface = text,
            surfaceVariant = surf.blend(outline, 0.15f),
            onSurfaceVariant = textSecondary,
            surfaceTint = primary,
            inverseSurface = text,
            inverseOnSurface = bg,
            error = error,
            onError = Color.White,
            errorContainer = error.blend(bg, 0.8f),
            onErrorContainer = text,
            outline = outline,
            outlineVariant = outline.blend(bg, 0.5f),
            scrim = Color.Black,
            surfaceBright = surf,
            surfaceDim = bg.blend(Color.Black, 0.05f),
            surfaceContainerLowest = bg,
            surfaceContainerLow = bg.blend(surf, 0.5f),
            surfaceContainer = surf,
            surfaceContainerHigh = surf.blend(outline, 0.10f),
            surfaceContainerHighest = surf.blend(outline, 0.20f)
        )
    }

    fun toBoardColors(errorColor: Color) = SudokuBoardColorsImpl(
        foregroundColor = boardNumberFixed,
        notesColor = boardNotes,
        altForegroundColor = boardNumberUser,
        errorColor = errorColor,
        highlightColor = boardHighlight,
        thickLineColor = boardFrame,
        thinLineColor = outline
    )
}

data class ThemeDefinition(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val level: ThemeLevel,
    val unlock: ThemeUnlock,
    /** Preço em Sachês ou Sachês Dourados, conforme [unlock]; null quando não é vendável. */
    val price: Int?,
    val light: ThemePalette,
    val dark: ThemePalette,
    val cat: CatLook
) {
    fun palette(dark: Boolean) = if (dark) this.dark else light
}
