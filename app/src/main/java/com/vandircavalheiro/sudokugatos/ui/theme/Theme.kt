package com.vandircavalheiro.sudokugatos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.google.accompanist.systemuicontroller.rememberSystemUiController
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
    val systemUiController = rememberSystemUiController()

    CompositionLocalProvider(LocalCatTheme provides theme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = {
                SideEffect {
                    systemUiController.setSystemBarsColor(
                        color = Color.Transparent,
                        darkIcons = !darkTheme
                    )
                }

                content()
            }
        )
    }
}
