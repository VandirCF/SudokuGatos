package com.vandircavalheiro.sudokugatos.ui.gatil

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ads.LocalAdManager
import com.vandircavalheiro.sudokugatos.ads.RewardedPlacement
import com.vandircavalheiro.sudokugatos.ads.watchRewarded
import com.vandircavalheiro.sudokugatos.billing.GoldenPack
import com.vandircavalheiro.sudokugatos.billing.PremiumState
import com.vandircavalheiro.sudokugatos.billing.GoldenPacks
import com.vandircavalheiro.sudokugatos.billing.ProductInfo
import com.vandircavalheiro.sudokugatos.billing.PurchaseMessage
import com.vandircavalheiro.sudokugatos.billing.PurchaseMessageType
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.destinations.AlbumScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.PlansScreenDestination
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.game.components.SachetAmount
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatLook
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeDefinition
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeUnlock
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.MutableStateFlow

private val SilhouetteColor = Color(0xFF2B2B2B)

/**
 * Gatil: loja de temas (Gateiro com Sachês, Gateiro Especial com Sachês Dourados), pacotes de
 * Sachês Dourados e atalho para o Álbum. Figurinhas e patinhas nunca são vendidas aqui.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun GatilScreen(
    viewModel: GatilViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val active by viewModel.activeTheme.collectAsStateWithLifecycle(initialValue = ThemeCatalog.default)
    val owned by viewModel.ownedIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val provisional by viewModel.provisionalIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val premiumState by viewModel.premiumState.collectAsStateWithLifecycle()
    val onTrial = premiumState == PremiumState.TRIAL
    val sachets by viewModel.sachets.collectAsStateWithLifecycle(initialValue = 0)
    val golden by viewModel.goldenSachets.collectAsStateWithLifecycle(initialValue = 0)
    val products by viewModel.products.collectAsStateWithLifecycle()

    val adManager = LocalAdManager.current
    val rewardedFlow = adManager?.rewardedAvailable ?: remember { MutableStateFlow(false) }
    val rewardedAvailable by rewardedFlow.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmId by rememberSaveable { mutableStateOf<String?>(null) }
    var insufficient by remember { mutableStateOf<GatilEvent.Insufficient?>(null) }
    val dark = isSystemInDarkTheme()

    LaunchedEffect(Unit) { viewModel.refreshProducts() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is GatilEvent.Adopted -> {
                    detailId = null
                    ThemeCatalog.find(event.themeId)?.let {
                        snackbar.showSnackbar(context.getString(R.string.theme_adopted, context.getString(it.nameRes)))
                    }
                }
                is GatilEvent.Insufficient -> insufficient = event
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.purchaseMessages.collect { snackbar.showSnackbar(purchaseMessageText(context, it)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gatil_title)) },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_round_arrow_back_24),
                            contentDescription = stringResource(R.string.nav_back)
                        )
                    }
                },
                actions = {
                    SachetAmount(sachets)
                    Spacer(Modifier.width(12.dp))
                    SachetAmount(golden, golden = true)
                    Spacer(Modifier.width(16.dp))
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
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
            if (rewardedAvailable) {
                item(key = "ad", span = { GridItemSpan(maxLineSpan) }) {
                    OutlinedButton(
                        onClick = {
                            if (adManager != null && activity != null) {
                                adManager.watchRewarded(activity, RewardedPlacement.STORE_SACHETS) {
                                    viewModel.storeRewardEarned()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.gatil_watch_ad_sachets, GameConfig.REWARDED_STORE_SACHETS))
                    }
                }
            }
            item(key = "packs_title", span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(R.string.gatil_packs_title))
            }
            item(key = "packs", span = { GridItemSpan(maxLineSpan) }) {
                PacksRow(products) { pack -> activity?.let { viewModel.buyPack(it, pack) } }
            }
            item(key = "themes_title", span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(R.string.gatil_themes_title))
            }
            items(ThemeCatalog.all, key = { it.id }) { theme ->
                ThemeCard(
                    theme = theme,
                    selected = theme.id == active.id,
                    owned = theme.id in owned,
                    onTrial = onTrial && theme.id in provisional,
                    dark = dark,
                    adoptedProgress = viewModel.adoptedProgress(owned),
                    onClick = { detailId = theme.id }
                )
            }
            item(key = "premium", span = { GridItemSpan(maxLineSpan) }) {
                PremiumShortcut { navigator.navigate(PlansScreenDestination()) }
            }
            // Atalho do Álbum: separado das compras e sem preço.
            item(key = "album", span = { GridItemSpan(maxLineSpan) }) {
                AlbumShortcut { navigator.navigate(AlbumScreenDestination()) }
            }
        }
    }

    detailId?.let { id ->
        ThemeCatalog.find(id)?.let { theme ->
            ThemeDetailDialog(
                theme = theme,
                active = theme.id == active.id,
                owned = theme.id in owned,
                onTrial = onTrial && theme.id in provisional,
                dark = dark,
                adoptedProgress = viewModel.adoptedProgress(owned),
                onSeePlans = {
                    detailId = null
                    navigator.navigate(PlansScreenDestination())
                },
                onPreview = {
                    previewId = theme.id
                    viewModel.previewed(theme.id)
                },
                onUse = {
                    viewModel.select(theme.id)
                    detailId = null
                },
                onBuy = { confirmId = theme.id },
                onClose = { detailId = null }
            )
        }
    }
    previewId?.let { id -> ThemeCatalog.find(id)?.let { ThemePreviewDialog(it) { previewId = null } } }
    confirmId?.let { id ->
        ThemeCatalog.find(id)?.let { theme ->
            AlertDialog(
                onDismissRequest = { confirmId = null },
                title = { Text(stringResource(R.string.theme_confirm_title)) },
                text = {
                    Text(stringResource(R.string.theme_confirm_text, priceText(theme), stringResource(theme.nameRes)))
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmId = null
                        viewModel.purchaseTheme(theme.id)
                    }) { Text(stringResource(R.string.theme_confirm_yes)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmId = null }) { Text(stringResource(R.string.action_cancel)) }
                }
            )
        }
    }
    insufficient?.let { event ->
        InsufficientDialog(
            event = event,
            rewardedAvailable = rewardedAvailable,
            onWatchAd = {
                insufficient = null
                if (adManager != null && activity != null) {
                    adManager.watchRewarded(activity, RewardedPlacement.STORE_SACHETS) { viewModel.storeRewardEarned() }
                }
            },
            onClose = { insufficient = null },
            onSeePacks = {
                insufficient = null
                detailId = null
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun PacksRow(products: Map<String, ProductInfo>, onBuy: (GoldenPack) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    PacksCards(products, onBuy)
    // Dever de informação (CDC): o que se perde ao desinstalar e o direito de arrependimento.
    Text(
        text = stringResource(R.string.gatil_packs_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    }
}

@Composable
private fun PacksCards(products: Map<String, ProductInfo>, onBuy: (GoldenPack) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        GoldenPacks.all.forEach { pack ->
            val label = when (pack.productId) {
                GameConfig.GOLDEN_PACK_SMALL_ID -> R.string.gatil_pack_small
                GameConfig.GOLDEN_PACK_MEDIUM_ID -> R.string.gatil_pack_medium
                else -> R.string.gatil_pack_large
            }
            Card(
                onClick = { onBuy(pack) },
                shape = RoundedCornerShape(16.dp),
                border = if (pack.highlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (pack.highlighted) {
                        Text(
                            text = stringResource(R.string.gatil_pack_best_value),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                    SachetAmount(pack.goldenAmount, golden = true)
                    Text(
                        text = products[pack.productId]?.priceText?.takeIf { it.isNotEmpty() }
                            ?: stringResource(R.string.gatil_price_unavailable),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PremiumShortcut(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.gatil_premium_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.gatil_premium_subtitle),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun AlbumShortcut(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.gatil_album_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.gatil_album_subtitle),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun priceText(theme: ThemeDefinition): String = when (theme.unlock) {
    ThemeUnlock.SACHETS -> stringResource(R.string.themes_price_sachets, theme.price ?: 0)
    ThemeUnlock.GOLDEN_SACHETS -> stringResource(R.string.themes_price_golden, theme.price ?: 0)
    else -> ""
}

@Composable
private fun stateText(
    theme: ThemeDefinition,
    selected: Boolean,
    owned: Boolean,
    onTrial: Boolean,
    adoptedProgress: Pair<Int, Int>
): String = when {
    selected -> stringResource(R.string.themes_in_use)
    onTrial -> stringResource(R.string.premium_trial_badge_short)
    owned -> stringResource(R.string.themes_unlocked)
    theme.unlock == ThemeUnlock.PREMIUM -> stringResource(R.string.premium_exclusive)
    theme.unlock == ThemeUnlock.COLLECTION ->
        stringResource(R.string.themes_adopted_progress, adoptedProgress.first, adoptedProgress.second)
    else -> priceText(theme)
}

@Composable
private fun ThemeCard(
    theme: ThemeDefinition,
    selected: Boolean,
    owned: Boolean,
    onTrial: Boolean,
    dark: Boolean,
    adoptedProgress: Pair<Int, Int>,
    onClick: () -> Unit
) {
    val palette = theme.palette(dark)
    val mystery = !owned && theme.unlock == ThemeUnlock.COLLECTION
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, palette.outline),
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
                CatIllustration(
                    look = if (mystery) silhouetteLook() else theme.cat,
                    modifier = Modifier.height(72.dp)
                )
                Text(
                    text = stringResource(theme.level.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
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
                text = if (mystery) "?" else stringResource(theme.nameRes),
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
                text = stateText(theme, selected, owned, onTrial, adoptedProgress),
                color = palette.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun silhouetteLook() = CatLook(SilhouetteColor, SilhouetteColor, SilhouetteColor, SilhouetteColor)

@Composable
private fun ThemeDetailDialog(
    theme: ThemeDefinition,
    active: Boolean,
    owned: Boolean,
    onTrial: Boolean,
    dark: Boolean,
    adoptedProgress: Pair<Int, Int>,
    onSeePlans: () -> Unit,
    onPreview: () -> Unit,
    onUse: () -> Unit,
    onBuy: () -> Unit,
    onClose: () -> Unit
) {
    val palette = theme.palette(dark)
    val mystery = !owned && theme.unlock == ThemeUnlock.COLLECTION
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.background)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CatIllustration(
                        look = if (mystery) silhouetteLook() else theme.cat,
                        modifier = Modifier.height(96.dp),
                        animated = true
                    )
                }
                Text(
                    text = if (mystery) "?" else stringResource(theme.nameRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(theme.level.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!mystery) {
                    Text(
                        text = stringResource(theme.descriptionRes),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onTrial) {
                    Text(
                        text = stringResource(R.string.premium_trial_info),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                when {
                    active -> Text(stringResource(R.string.themes_in_use), fontWeight = FontWeight.Bold)
                    owned -> Button(onClick = onUse, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.theme_action_use))
                    }
                    theme.unlock == ThemeUnlock.SACHETS -> Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.theme_action_buy_sachets, theme.price ?: 0))
                    }
                    theme.unlock == ThemeUnlock.GOLDEN_SACHETS -> Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.theme_action_buy_golden, theme.price ?: 0))
                    }
                    theme.unlock == ThemeUnlock.PREMIUM -> {
                        Text(
                            text = stringResource(R.string.theme_premium_info),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                        Button(onClick = onSeePlans, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.premium_see_plans))
                        }
                    }
                    theme.unlock == ThemeUnlock.COLLECTION -> {
                        Text(
                            text = stringResource(R.string.theme_collection_info),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.themes_adopted_progress, adoptedProgress.first, adoptedProgress.second),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (!mystery) {
                    OutlinedButton(onClick = onPreview, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.theme_action_preview))
                    }
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.theme_close)) }
            }
        }
    }
}

@Composable
private fun InsufficientDialog(
    event: GatilEvent.Insufficient,
    rewardedAvailable: Boolean,
    onWatchAd: () -> Unit,
    onClose: () -> Unit,
    onSeePacks: () -> Unit
) {
    val golden = event.currency == Currency.GOLDEN
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.insufficient_title)) },
        text = {
            Text(
                if (golden) stringResource(R.string.insufficient_golden_text, event.missing)
                else stringResource(R.string.insufficient_sachets_text, event.missing)
            )
        },
        confirmButton = {
            if (golden) {
                TextButton(onClick = onSeePacks) { Text(stringResource(R.string.insufficient_see_packs)) }
            } else if (rewardedAvailable) {
                TextButton(onClick = onWatchAd) {
                    Text(stringResource(R.string.gatil_watch_ad_sachets, GameConfig.REWARDED_STORE_SACHETS))
                }
            } else {
                TextButton(onClick = onClose) { Text(stringResource(R.string.insufficient_play_more)) }
            }
        },
        dismissButton = if (!golden && rewardedAvailable) {
            { TextButton(onClick = onClose) { Text(stringResource(R.string.insufficient_play_more)) } }
        } else null
    )
}

private fun purchaseMessageText(context: Context, message: PurchaseMessage): String = when (message.type) {
    PurchaseMessageType.COMPLETED -> context.getString(R.string.purchase_completed, message.amount)
    PurchaseMessageType.PENDING -> context.getString(R.string.purchase_pending)
    PurchaseMessageType.CANCELED -> context.getString(R.string.purchase_canceled)
    PurchaseMessageType.FAILED -> context.getString(R.string.purchase_failed)
    PurchaseMessageType.REFUNDED -> context.getString(R.string.purchase_refunded)
    PurchaseMessageType.STORE_UNAVAILABLE -> context.getString(R.string.purchase_store_unavailable)
}
