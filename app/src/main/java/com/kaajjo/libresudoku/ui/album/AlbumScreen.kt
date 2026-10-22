package com.kaajjo.libresudoku.ui.album

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaajjo.libresudoku.R
import com.kaajjo.libresudoku.ads.LocalAdGuard
import com.kaajjo.libresudoku.ads.ProtectedFromAds
import com.kaajjo.libresudoku.data.storage.StorageManager
import com.kaajjo.libresudoku.stickers.StickerCatalog
import com.kaajjo.libresudoku.ui.components.AnimatedNavigation
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class AlbumViewModel @Inject constructor(storage: StorageManager) : ViewModel() {
    val stickers = storage.stickersFlow()
}

/**
 * Álbum (versão básica da Fase 4): as 12 figurinhas da Coleção 1 conquistadas ou em silhueta. A
 * tela completa (progresso do mês, ampliar, compartilhar, recompensas) chega na Fase 6. Nenhum
 * anúncio aparece aqui.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun AlbumScreen(
    viewModel: AlbumViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    ProtectedFromAds(LocalAdGuard.current)
    val awards by viewModel.stickers.collectAsStateWithLifecycle(initialValue = emptyList())
    val byId = awards.associateBy { it.stickerId }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", locale)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.album_title)) },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_round_arrow_back_24),
                            contentDescription = stringResource(R.string.nav_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.album_collection_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(StickerCatalog.collection1.stickers, key = { it.id }) { sticker ->
                val award = byId[sticker.id]
                val month = sticker.yearMonth.format(monthFormat)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (award != null) {
                        val name = if (award.shiny) sticker.assetShiny else sticker.assetNormal
                        val resId = context.resources.getIdentifier(name, "drawable", context.packageName)
                        val description = stringResource(sticker.nameRes) +
                                if (award.shiny) ", " + stringResource(R.string.album_shiny) else ""
                        Image(
                            painter = painterResource(resId),
                            contentDescription = description,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        val empty = stringResource(R.string.album_slot_empty)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .semantics { contentDescription = empty },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("?", style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                    Text(
                        text = month,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.album_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
