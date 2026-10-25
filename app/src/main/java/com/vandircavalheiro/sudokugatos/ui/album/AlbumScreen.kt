package com.vandircavalheiro.sudokugatos.ui.album

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ads.LocalAdGuard
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.ads.ProtectedFromAds
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.destinations.AchievementsScreenDestination
import com.vandircavalheiro.sudokugatos.retention.AlbumState
import com.vandircavalheiro.sudokugatos.retention.MonthGoals
import com.vandircavalheiro.sudokugatos.retention.PawSealManager
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.retention.StickerManager
import com.vandircavalheiro.sudokugatos.retention.StickerReminderScheduler
import com.vandircavalheiro.sudokugatos.retention.StickerSlot
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.retention.StickerImage
import com.vandircavalheiro.sudokugatos.ui.retention.StickerShare
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import javax.inject.Inject

data class AlbumScreenState(
    val album: AlbumState,
    val extras: List<AlbumState>,
    val rewardSix: Int,
    val rewardTwelve: Int,
    val currentPaws: Int,
    val goals: MonthGoals,
    val remindersEnabled: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AlbumViewModel @Inject constructor(
    private val stickers: StickerManager,
    private val paws: PawSealManager,
    private val store: RetentionStore,
    private val timeGuard: TimeGuard,
    private val settings: com.vandircavalheiro.sudokugatos.config.GameSettings,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context
) : ViewModel() {
    val state: Flow<AlbumScreenState> = combine(
        stickers.albumsFlow(),
        timeGuard.todayFlow().flatMapLatest { paws.pawCountFlow(YearMonth.from(it)) },
        store.flow,
        timeGuard.todayFlow()
    ) { albums, count, retention, today ->
        val first = retention.firstOpenDays[YearMonth.from(today).toString()]?.let(java.time.LocalDate::parse)
        AlbumScreenState(
            album = albums.first(), extras = albums.drop(1),
            rewardSix = settings.value.album6StickersRewardSachets,
            rewardTwelve = settings.value.album12StickersRewardSachets,
            currentPaws = count, goals = MonthGoals.of(YearMonth.from(today), first, settings.value),
            remindersEnabled = retention.notificationsEnabled
        )
    }

    init {
        Analytics.track(AnalyticsEvent.ALBUM_VIEWED)
    }

    fun shared(stickerId: String, shiny: Boolean) {
        Analytics.track(AnalyticsEvent.STICKER_SHARED, "sticker" to stickerId, "kind" to if (shiny) "shiny" else "normal")
    }

    fun setReminders(enabled: Boolean) {
        viewModelScope.launch {
            store.update { it.copy(notificationsEnabled = enabled) }
            StickerReminderScheduler.apply(appContext, enabled)
        }
    }
}

/**
 * Álbum (6.4, B9.7): uma página por coleção com os estados Brilhante, Normal, Vazio, Mês atual e
 * Futuro, visualização ampliada com compartilhamento, recompensas do Álbum e lembretes opcionais.
 * Mês encerrado sem figurinha mostra só a silhueta e o nome do mês, sem cobrança. Nenhum anúncio aparece aqui.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun AlbumScreen(
    viewModel: AlbumViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    ProtectedFromAds(LocalAdGuard.current)
    val state by viewModel.state.collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val monthFormat = remember(locale) { DateTimeFormatter.ofPattern("MMM yyyy", locale) }
    var detail by remember { mutableStateOf<StickerSlot?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setReminders(granted)
    }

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
        val current = state ?: return@Scaffold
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
                    text = stringResource(R.string.album_collection_title) + "  " + current.album.owned + "/" +
                        current.album.slots.size,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(current.album.slots, key = { it.sticker.id }) { slot ->
                SlotCell(
                    slot = slot,
                    paws = current.currentPaws,
                    goal = current.goals.stickerGoal,
                    monthLabel = slot.sticker.yearMonth.format(monthFormat),
                    onClick = { detail = slot }
                )
            }
            current.extras.forEach { extra ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = extra.collection.id.replace('_', ' ').replaceFirstChar { it.uppercase() } +
                            "  " + extra.owned + "/" + extra.slots.size,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(extra.slots, key = { "${extra.collection.id}:${it.sticker.id}" }) { slot ->
                    SlotCell(
                        slot = slot, paws = current.currentPaws, goal = current.goals.stickerGoal,
                        monthLabel = slot.sticker.yearMonth.format(monthFormat), onClick = { detail = slot }
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { RewardsCard(current.album, current.rewardSix, current.rewardTwelve) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedButton(
                    onClick = { navigator.navigate(AchievementsScreenDestination()) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.achievements_title)) }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                RemindersCard(current.remindersEnabled) { enabled ->
                    if (!enabled) viewModel.setReminders(false)
                    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !StickerReminderScheduler.hasPermission(context)
                    ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else viewModel.setReminders(true)
                }
            }
        }
    }

    detail?.let { slot ->
        StickerDetailDialog(slot = slot, locale = locale, onClose = { detail = null }) { sticker, shiny ->
            viewModel.shared(sticker.id, shiny)
            StickerShare.share(context, sticker, shiny)
        }
    }
}

@Composable
private fun SlotCell(slot: StickerSlot, paws: Int, goal: Int, monthLabel: String, onClick: () -> Unit) {
    val owned = slot is StickerSlot.Shiny || slot is StickerSlot.Normal
    val shiny = slot is StickerSlot.Shiny
    val name = slot.sticker.name(androidx.compose.ui.platform.LocalContext.current)
    val description = when (slot) {
        is StickerSlot.Shiny -> name + ", " + stringResource(R.string.album_shiny)
        is StickerSlot.Normal -> name
        else -> monthLabel
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (shiny) Modifier.border(BorderStroke(3.dp, Color(0xFFFFC107)), RoundedCornerShape(12.dp))
                    else Modifier
                )
                .then(if (owned || slot is StickerSlot.Current) Modifier.clickable(onClick = onClick) else Modifier)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            StickerImage(
                sticker = slot.sticker, shiny = shiny, silhouette = !owned,
                modifier = Modifier.fillMaxSize()
            )
            if (slot is StickerSlot.Future) {
                Text("?", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = if (owned) name else monthLabel,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        if (slot is StickerSlot.Current) {
            LinearProgressIndicator(
                progress = { (paws.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Text(
                stringResource(R.string.album_progress, paws, goal),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun RewardsCard(album: AlbumState, rewardSix: Int, rewardTwelve: Int) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.album_rewards_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            RewardRow(
                stringResource(R.string.album_reward_six, rewardSix),
                album.rewards.sixStickers
            )
            RewardRow(stringResource(R.string.album_reward_twelve, rewardTwelve), album.rewards.twelveStickers)
            RewardRow(stringResource(R.string.album_reward_shiny), album.rewards.twelveShiny)
        }
    }
}

@Composable
private fun RewardRow(label: String, done: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            text = if (done) stringResource(R.string.album_reward_done) else "🔒",
            color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RemindersCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.reminders_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.reminders_text, GameConfig.STICKER_NOTIFICATIONS_MAX_PER_WEEK),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun StickerDetailDialog(
    slot: StickerSlot,
    locale: java.util.Locale,
    onClose: () -> Unit,
    onShare: (StickerDefinition, Boolean) -> Unit
) {
    val sticker = slot.sticker
    val shiny = slot is StickerSlot.Shiny
    val owned = shiny || slot is StickerSlot.Normal
    val month = sticker.yearMonth.month.getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { it.uppercase(locale) } + " " + sticker.yearMonth.year
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StickerImage(
                    sticker = sticker, shiny = shiny, silhouette = !owned,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                if (owned) {
                    Text(sticker.name(androidx.compose.ui.platform.LocalContext.current), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (shiny) Text(stringResource(R.string.album_shiny), color = Color(0xFFB8860B), fontWeight = FontWeight.Bold)
                    Text(
                        sticker.description(androidx.compose.ui.platform.LocalContext.current),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val grantedAt = when (slot) {
                        is StickerSlot.Shiny -> slot.grantedAt
                        is StickerSlot.Normal -> slot.grantedAt
                        else -> 0L
                    }
                    val date = Instant.ofEpochMilli(grantedAt).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
                    Text(
                        stringResource(R.string.album_detail_month, month) + " · " + stringResource(R.string.album_detail_date, date),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { onShare(sticker, shiny) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.album_share))
                    }
                } else {
                    Text(month, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.album_current_hint),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.premium_close)) }
            }
        }
    }
}
