package com.vandircavalheiro.sudokugatos.ui.retention

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.retention.Achievement
import com.vandircavalheiro.sudokugatos.retention.AchievementManager
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.retention.StickerManager
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import com.vandircavalheiro.sudokugatos.ui.theme.cats.SparkleRain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RetentionOverlaysViewModel @Inject constructor(
    private val stickers: StickerManager,
    private val achievements: AchievementManager,
    store: RetentionStore,
    val settings: com.vandircavalheiro.sudokugatos.config.GameSettings
) : ViewModel() {
    /** Cerimônia de figurinha pendente (a normal ou a brilhante), uma por vez. */
    val stickerCeremony = store.flow.map { stickers.pendingCeremony(it.unseenStickers) }

    /** Recompensa do Álbum pendente. */
    val albumReward = store.flow.map { it.unseenAlbumRewards.sorted().firstOrNull() }

    /** Conquista nova pendente. */
    val achievement = store.flow.map { state ->
        state.unseenAchievements.sorted().firstNotNullOfOrNull { id -> Achievement.entries.firstOrNull { it.id == id } }
    }

    fun closeSticker(id: String) {
        viewModelScope.launch { stickers.markCeremonySeen(id) }
    }

    fun closeAlbumReward(id: String) {
        viewModelScope.launch { stickers.markAlbumRewardSeen(id) }
    }

    fun closeAchievement(a: Achievement) {
        viewModelScope.launch { achievements.markSeen(a.id) }
    }
}

/**
 * Cerimônias da retenção (B9.8): revelação da figurinha (a silhueta vira a figurinha; a brilhante é
 * ainda mais especial), recompensa do Álbum e conquista nova. Um aviso por vez, nunca durante uma partida.
 */
@Composable
fun RetentionOverlays(
    enabled: Boolean,
    onOpenAlbum: () -> Unit,
    viewModel: RetentionOverlaysViewModel = hiltViewModel()
) {
    if (!enabled) return
    val ceremony by viewModel.stickerCeremony.collectAsStateWithLifecycle(initialValue = null)
    val reward by viewModel.albumReward.collectAsStateWithLifecycle(initialValue = null)
    val achievement by viewModel.achievement.collectAsStateWithLifecycle(initialValue = null)

    val sticker = ceremony
    val rewardId = reward
    val ach = achievement
    when {
        sticker != null -> StickerCeremonyDialog(
            sticker = sticker.first, shiny = sticker.second,
            onSeeAlbum = {
                viewModel.closeSticker(sticker.first.id)
                onOpenAlbum()
            },
            onClose = { viewModel.closeSticker(sticker.first.id) }
        )
        rewardId != null -> AlbumRewardDialog(rewardId, viewModel.settings.value) { viewModel.closeAlbumReward(rewardId) }
        ach != null -> AchievementDialog(ach) { viewModel.closeAchievement(ach) }
    }
}

@Composable
fun StickerCeremonyDialog(
    sticker: StickerDefinition,
    shiny: Boolean,
    onSeeAlbum: () -> Unit,
    onClose: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(700)
        revealed = true
    }
    val reveal by animateFloatAsState(if (revealed) 1f else 0f, tween(900), label = "reveal")
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Box {
                if (shiny) {
                    SparkleRain(
                        listOf(Color(0xFFFFC107), Color(0xFFFFF176), Color.White, sticker.accentColor),
                        Modifier.matchParentSize(), count = 36
                    )
                }
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        stringResource(if (shiny) R.string.sticker_ceremony_shiny_title else R.string.sticker_ceremony_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                        StickerImage(
                            sticker = sticker, shiny = shiny, silhouette = true,
                            modifier = Modifier.fillMaxWidth().alpha(1f - reveal)
                        )
                        StickerImage(
                            sticker = sticker, shiny = shiny,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(reveal)
                                .scale(0.9f + 0.1f * reveal)
                        )
                    }
                    Text(sticker.name(androidx.compose.ui.platform.LocalContext.current), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        sticker.description(androidx.compose.ui.platform.LocalContext.current),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onSeeAlbum, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.sticker_ceremony_album))
                    }
                    TextButton(onClick = onClose) { Text(stringResource(R.string.premium_close)) }
                }
            }
        }
    }
}

@Composable
private fun AlbumRewardDialog(rewardId: String, settings: com.vandircavalheiro.sudokugatos.config.RemoteSettings, onClose: () -> Unit) {
    val text = when (rewardId) {
        GameConfig.ALBUM_REWARD_SIX ->
            stringResource(R.string.album_reward_six, settings.album6StickersRewardSachets)
        GameConfig.ALBUM_REWARD_TWELVE ->
            stringResource(R.string.album_reward_twelve, settings.album12StickersRewardSachets)
        else -> stringResource(R.string.album_reward_shiny)
    }
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("🏆", style = MaterialTheme.typography.displaySmall)
                Text(stringResource(R.string.album_reward_ceremony_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(text, textAlign = TextAlign.Center)
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.entitlement_understood)) }
            }
        }
    }
}

@Composable
private fun AchievementDialog(achievement: Achievement, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("🐾", style = MaterialTheme.typography.displaySmall)
                Text(stringResource(R.string.achievements_unlocked), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(achievement.nameRes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(stringResource(achievement.descRes), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.entitlement_understood)) }
            }
        }
    }
}
