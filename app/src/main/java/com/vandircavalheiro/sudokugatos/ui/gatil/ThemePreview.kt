package com.vandircavalheiro.sudokugatos.ui.gatil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vandircavalheiro.sudokugatos.LocalBoardColors
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ui.components.board.BoardPreview
import com.vandircavalheiro.sudokugatos.ui.theme.LibreSudokuTheme
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeDefinition

private const val SAMPLE_BOARD =
    "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

/**
 * Pré-visualização de um tema: a Home e um tabuleiro de exemplo desenhados com as cores do tema,
 * sem aplicar nem desbloquear nada (o tema ativo e os dados do jogador não são tocados).
 */
@Composable
fun ThemePreviewDialog(theme: ThemeDefinition, onClose: () -> Unit) {
    val darkNow = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LibreSudokuTheme(darkTheme = darkNow, theme = theme) {
            val palette = theme.palette(darkNow)
            CompositionLocalProvider(LocalBoardColors provides palette.toBoardColors(palette.error)) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.preview_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CatIllustration(theme.cat, Modifier.size(width = 132.dp, height = 110.dp))
                        Text(
                            text = stringResource(theme.nameRes),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        BoardPreview(
                            size = 9,
                            boardString = SAMPLE_BOARD,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.action_play))
                        }
                        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.result_continue))
                        }
                        Text(
                            text = stringResource(R.string.preview_notice),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            Button(onClick = onClose) { Text(stringResource(R.string.theme_close)) }
                        }
                    }
                }
            }
        }
    }
}
