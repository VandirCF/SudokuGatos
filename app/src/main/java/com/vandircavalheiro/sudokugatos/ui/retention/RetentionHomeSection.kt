package com.vandircavalheiro.sudokugatos.ui.retention

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.SpendResult
import com.vandircavalheiro.sudokugatos.retention.MissionKind
import com.vandircavalheiro.sudokugatos.retention.MissionStatus
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import java.time.format.TextStyle

@Composable
fun missionTitle(kind: MissionKind): String = when (kind) {
    MissionKind.DAILY_CHALLENGE -> stringResource(R.string.mission_daily)
    MissionKind.PERFECT_GAME -> stringResource(R.string.mission_perfect)
    MissionKind.COMPLETE_MEDIUM -> stringResource(R.string.mission_medium)
    MissionKind.MAX_ONE_HINT -> stringResource(R.string.mission_hint)
    MissionKind.COMPLETE_TWO_GAMES -> stringResource(R.string.mission_two_games)
    MissionKind.FINISH_UNDER_MINUTES ->
        stringResource(R.string.mission_fast, (GameConfig.MISSION_FAST_SECONDS / 60).toInt())
}

/** Imagem de uma figurinha (normal ou brilhante) ou a silhueta dela, quando ainda não foi conquistada. */
@Composable
fun StickerImage(
    sticker: StickerDefinition,
    shiny: Boolean,
    modifier: Modifier = Modifier,
    silhouette: Boolean = false,
    contentDescription: String? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val name = if (shiny) sticker.assetShiny else sticker.assetNormal
    val resId = remember(name) { com.vandircavalheiro.sudokugatos.stickers.StickerAssets.drawableId(context, name) }
    val tint = if (silhouette) ColorFilter.tint(Color.Black.copy(alpha = 0.55f)) else null
    if (resId != 0) {
        Image(
            painter = androidx.compose.ui.res.painterResource(resId),
            contentDescription = contentDescription,
            colorFilter = tint,
            modifier = modifier
        )
    } else {
        // coleção cadastrada por configuração: o PNG é baixado sob demanda
        val bitmap by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, name) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.vandircavalheiro.sudokugatos.stickers.StickerAssets.load(context, sticker, shiny)?.asImageBitmap()
            }
        }
        bitmap?.let {
            Image(bitmap = it, contentDescription = contentDescription, colorFilter = tint, modifier = modifier)
        }
    }
}

/**
 * Cartões da Home (6.1 e B9.8): Desafio Diário com a sequência e o resumo do mês com a barra de
 * patinhas, os marcos e as missões de hoje. Sem tom de culpa: missão não feita só fica sem marca.
 */
@Composable
fun RetentionHomeSection(
    onPlayDaily: (Long) -> Unit,
    onOpenAlbum: () -> Unit,
    rewardedAvailable: Boolean,
    onWatchToDouble: (MissionKind) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RetentionHomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle(initialValue = null)
    val preparing by viewModel.preparing.collectAsStateWithLifecycle()
    val failed by viewModel.failed.collectAsStateWithLifecycle()
    val current = state ?: return
    LaunchedEffect(current.today) { viewModel.ensureToday() }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DailyCard(
            state = current.daily,
            preparing = preparing,
            onPlay = { viewModel.startDaily(onPlayDaily) },
            onBuyProtection = viewModel::buyProtection
        )
        MonthCard(current.month, current.missions, rewardedAvailable, onWatchToDouble, onOpenAlbum)
    }
    if (failed) {
        AlertDialog(
            onDismissRequest = viewModel::dismissFailure,
            text = { Text(stringResource(R.string.daily_failed)) },
            confirmButton = { TextButton(onClick = viewModel::dismissFailure) { Text(stringResource(R.string.entitlement_understood)) } }
        )
    }
}

@Composable
private fun DailyCard(
    state: DailyCardState,
    preparing: Boolean,
    onPlay: () -> Unit,
    onBuyProtection: (Currency, (SpendResult?) -> Unit) -> Unit
) {
    var protectionDialog by remember { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.daily_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(
                            R.string.daily_subtitle, stringResource(state.difficulty.resName),
                            state.missionReward
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = { protectionDialog = true }) {
                    Text(
                        text = when {
                            state.streak == 1 -> stringResource(R.string.daily_streak_one)
                            state.streak > 1 -> stringResource(R.string.daily_streak, state.streak)
                            else -> stringResource(R.string.daily_streak_none)
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (state.completed) {
                Text(
                    stringResource(R.string.daily_done),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Button(onClick = onPlay, enabled = !preparing, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (preparing) R.string.daily_preparing else R.string.daily_play))
                }
            }
        }
    }
    if (protectionDialog) {
        var message by remember { mutableStateOf<Int?>(null) }
        AlertDialog(
            onDismissRequest = { protectionDialog = false },
            title = { Text(stringResource(R.string.streak_protection_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.streak_protection_text, state.protections))
                    message?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.primary) }
                    OutlinedButton(
                        onClick = {
                            onBuyProtection(Currency.SACHET) { message = protectionMessage(it) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.streak_protection_buy_sachets, state.protectionSachets)) }
                    OutlinedButton(
                        onClick = {
                            onBuyProtection(Currency.GOLDEN) { message = protectionMessage(it) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.streak_protection_buy_golden, state.protectionGolden)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { protectionDialog = false }) { Text(stringResource(R.string.premium_close)) }
            }
        )
    }
}

private fun protectionMessage(result: SpendResult?): Int = when (result) {
    null -> R.string.streak_protection_max
    is SpendResult.Success -> R.string.streak_protection_bought
    else -> R.string.streak_protection_insufficient
}

@Composable
private fun MonthCard(
    month: MonthCardState,
    missions: List<MissionStatus>,
    rewardedAvailable: Boolean,
    onWatchToDouble: (MissionKind) -> Unit,
    onOpenAlbum: () -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthName = month.month.month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase(locale) }
    val earned = month.hasNormal || month.hasShiny
    Card(
        onClick = onOpenAlbum,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                month.sticker?.let {
                    StickerImage(
                        sticker = it, shiny = month.hasShiny, silhouette = !earned,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = month.sticker?.let { stringResource(R.string.month_title, monthName, it.name(androidx.compose.ui.platform.LocalContext.current)) }
                            ?: stringResource(R.string.month_title_soon, monthName),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            month.hasShiny -> stringResource(R.string.month_sticker_shiny)
                            month.hasNormal -> stringResource(R.string.month_sticker_earned)
                            month.goals.warmUp -> stringResource(
                                R.string.month_warmup,
                                month.nextSticker?.name(androidx.compose.ui.platform.LocalContext.current) ?: stringResource(R.string.album_coming_soon)
                            )
                            month.sticker == null -> stringResource(R.string.month_sticker_soon_text)
                            else -> stringResource(R.string.month_progress, month.paws, month.goals.stickerGoal)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val goal = month.goals.stickerGoal.coerceAtLeast(1)
            LinearProgressIndicator(
                progress = { (month.paws.toFloat() / goal).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .semantics { contentDescription = "${month.paws}/${month.goals.stickerGoal}" }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Marker("25%", month.paws >= month.goals.milestone25)
                Marker("50%", month.paws >= month.goals.milestone50)
                Marker("60% 🎁", month.paws >= month.goals.stickerGoal)
                Marker("100% ✨", month.hasShiny || month.paws >= month.goals.shinyGoal)
            }
            Text(stringResource(R.string.month_today), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            missions.forEach { mission ->
                MissionRow(mission, rewardedAvailable) { onWatchToDouble(mission.kind) }
            }
            Text(
                text = when {
                    month.daysLeft > 1 -> stringResource(R.string.month_days_left, month.daysLeft)
                    month.daysLeft == 1 -> stringResource(R.string.month_days_left_one)
                    else -> stringResource(R.string.month_last_day)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun Marker(label: String, reached: Boolean) {
    Text(
        text = if (reached) "$label ✓" else label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
        color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun MissionRow(mission: MissionStatus, rewardedAvailable: Boolean, onDouble: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(if (mission.done) "☑" else "☐", style = MaterialTheme.typography.titleMedium)
        Column(Modifier.weight(1f)) {
            val progress = mission.progress?.let { " (${it.first}/${it.second})" }.orEmpty()
            Text(missionTitle(mission.kind) + progress, style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.mission_reward, mission.sachets),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (mission.done && !mission.doubled && rewardedAvailable) {
            TextButton(onClick = onDouble, modifier = Modifier.alpha(0.95f)) {
                Text(stringResource(R.string.mission_double_short), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
