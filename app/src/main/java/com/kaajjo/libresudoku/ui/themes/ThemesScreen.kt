package com.kaajjo.libresudoku.ui.themes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaajjo.libresudoku.R
import com.kaajjo.libresudoku.ui.components.AnimatedNavigation
import com.kaajjo.libresudoku.ui.theme.cats.CatIllustration
import com.kaajjo.libresudoku.ui.theme.cats.ThemeCatalog
import com.kaajjo.libresudoku.ui.theme.cats.ThemeDefinition
import com.kaajjo.libresudoku.ui.theme.cats.ThemeUnlock
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * Tela de temas. Por enquanto mostra os temas disponíveis hoje; na Fase 4 este destino é trocado
 * pelo Gatil (loja), mantendo o atalho da Home e o item do menu Mais.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun ThemesScreen(
    viewModel: ThemesViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    val active by viewModel.activeTheme.collectAsStateWithLifecycle(initialValue = ThemeCatalog.default)
    val owned by viewModel.ownedIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val dark = isSystemInDarkTheme()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.themes_title)) },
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
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ThemeCatalog.all, key = { it.id }) { theme ->
                ThemeCard(
                    theme = theme,
                    selected = theme.id == active.id,
                    owned = theme.id in owned,
                    dark = dark,
                    onClick = { if (theme.id in owned) viewModel.select(theme.id) }
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: ThemeDefinition,
    selected: Boolean,
    owned: Boolean,
    dark: Boolean,
    onClick: () -> Unit
) {
    val palette = theme.palette(dark)
    val primary = MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        enabled = owned,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.surface,
            disabledContainerColor = palette.surface
        ),
        border = if (selected) BorderStroke(3.dp, primary) else BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background),
                contentAlignment = Alignment.Center
            ) {
                CatIllustration(theme.cat, Modifier.height(72.dp))
                if (!owned) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = palette.text,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(20.dp)
                    )
                }
            }
            Text(
                text = stringResource(theme.nameRes),
                color = palette.text,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(palette.primary, palette.accent, palette.boardFrame).forEach { swatch ->
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(swatch)
                    )
                }
            }
            Text(
                text = stateText(theme, selected, owned),
                color = palette.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun stateText(theme: ThemeDefinition, selected: Boolean, owned: Boolean): String = when {
    selected -> stringResource(R.string.themes_in_use)
    owned -> stringResource(R.string.themes_unlocked)
    else -> when (theme.unlock) {
        ThemeUnlock.SACHETS -> stringResource(R.string.themes_price_sachets, theme.price ?: 0)
        ThemeUnlock.GOLDEN_SACHETS -> stringResource(R.string.themes_price_golden, theme.price ?: 0)
        ThemeUnlock.PREMIUM -> stringResource(R.string.themes_premium)
        ThemeUnlock.COLLECTION -> stringResource(R.string.themes_collection)
        ThemeUnlock.FREE -> stringResource(R.string.themes_unlocked)
    }
}
