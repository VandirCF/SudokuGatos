package com.vandircavalheiro.sudokugatos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeDefinition

/** Tema de gato ativo, disponível para telas que desenham o gato ou usam cores do tema. */
val LocalCatTheme = compositionLocalOf { ThemeCatalog.default }

@Composable
fun LibreSudokuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoled: Boolean = false,
    theme: ThemeDefinition = ThemeCatalog.default,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(theme, darkTheme, amoled) {
        theme.palette(darkTheme).toColorScheme(darkTheme, amoled)
    }
    val view = LocalView.current

    CompositionLocalProvider(LocalCatTheme provides theme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = {
                // As barras já são transparentes (enableEdgeToEdge); aqui só o contraste dos ícones segue o tema.
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = view.context.findActivity()?.window ?: return@SideEffect
                        WindowCompat.getInsetsController(window, view).apply {
                            isAppearanceLightStatusBars = !darkTheme
                            isAppearanceLightNavigationBars = !darkTheme
                        }
                    }
                }

                content()
            }
        )
    }
}
