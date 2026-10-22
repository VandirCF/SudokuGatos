package com.kaajjo.libresudoku.ui.debug

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaajjo.libresudoku.stickers.StickerCatalog
import com.kaajjo.libresudoku.stickers.StickerDefinition
import com.kaajjo.libresudoku.ui.components.AnimatedNavigation
import com.kaajjo.libresudoku.ui.theme.cats.CatIllustration
import com.kaajjo.libresudoku.ui.theme.cats.ThemeCatalog
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/** Menu de debug (D4). Só é alcançável em builds de desenvolvimento. */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun DebugScreen(
    viewModel: DebugViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    val owned by viewModel.ownedIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val active by viewModel.activeTheme.collectAsStateWithLifecycle(initialValue = ThemeCatalog.default)
    var tick by remember { mutableIntStateOf(0) }

    Scaffold(topBar = { TopAppBar(title = { Text("Debug") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Data (TimeGuard)", style = MaterialTheme.typography.titleMedium) }
            item {
                val guard = viewModel.timeGuard
                Text(
                    "tick=$tick  ${guard.today()}  mês=${guard.currentMonth()}  " +
                            "deslocamento=${guard.debugOffsetDays}d  suspeito=${guard.isClockSuspicious()}"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.shiftDays(-1); tick++ }) { Text("-1 dia") }
                    OutlinedButton(onClick = { viewModel.shiftDays(1); tick++ }) { Text("+1 dia") }
                    OutlinedButton(onClick = { viewModel.shiftDays(30); tick++ }) { Text("+30 dias") }
                    OutlinedButton(onClick = { viewModel.resetDate(); tick++ }) { Text("Zerar") }
                }
            }

            item {
                Text(
                    "Temas (ativo: ${stringResource(active.nameRes)})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.unlockAllThemes() }) { Text("Desbloquear todos") }
                    OutlinedButton(onClick = { viewModel.resetThemes() }) { Text("Resetar") }
                }
            }
            items(ThemeCatalog.all, key = { it.id }) { theme ->
                val has = theme.id in owned
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CatIllustration(theme.cat, Modifier.size(48.dp))
                    Text(
                        "${stringResource(theme.nameRes)}  (${stringResource(theme.level.labelRes)})",
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    )
                    Checkbox(
                        checked = has,
                        enabled = theme.id != ThemeCatalog.PRETINHO,
                        onCheckedChange = { viewModel.toggleTheme(theme.id, has) }
                    )
                }
            }

            item {
                Text("Figurinhas — Coleção 1 (24 assets)", style = MaterialTheme.typography.titleMedium)
            }
            items(StickerCatalog.collection1.stickers, key = { it.id }) { sticker ->
                StickerRow(sticker)
            }
        }
    }
}

@Composable
private fun StickerRow(sticker: StickerDefinition) {
    val context = LocalContext.current
    fun resId(name: String) = context.resources.getIdentifier(name, "drawable", context.packageName)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        for (asset in listOf(sticker.assetNormal, sticker.assetShiny)) {
            val id = resId(asset)
            if (id != 0) {
                Image(painterResource(id), contentDescription = asset, modifier = Modifier.size(72.dp))
            } else {
                Text("?", modifier = Modifier.size(72.dp))
            }
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text("${sticker.id}  ${stringResource(sticker.nameRes)}")
            Text(stringResource(sticker.descriptionRes), style = MaterialTheme.typography.bodySmall)
        }
    }
}
