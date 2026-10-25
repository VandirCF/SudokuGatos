package com.vandircavalheiro.sudokugatos.ui.retention

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ads.LocalAdManager
import com.vandircavalheiro.sudokugatos.ads.RewardedPlacement
import com.vandircavalheiro.sudokugatos.ads.watchRewarded
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.retention.MissionKind
import com.vandircavalheiro.sudokugatos.retention.MissionManager
import com.vandircavalheiro.sudokugatos.retention.RetentionCoordinator
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ResultRetentionViewModel @Inject constructor(
    coordinator: RetentionCoordinator,
    private val missions: MissionManager,
    private val timeGuard: TimeGuard
) : ViewModel() {
    val summary = coordinator.summary

    fun doubleMission(kind: MissionKind) {
        viewModelScope.launch { missions.doubleSachets(kind, timeGuard.today()) }
    }
}

/**
 * "Missões concluídas" da tela de resultado (espaço reservado desde a Fase 2): sequência, missões
 * com Sachês e patinha, marcos do mês, figurinha e conquistas. O anúncio recompensado dobra só os
 * Sachês da missão, nunca a patinha. Nada aparece quando a partida não rendeu nada disso.
 */
@Composable
fun ResultRetentionSection(
    boardUid: Long,
    modifier: Modifier = Modifier,
    viewModel: ResultRetentionViewModel = hiltViewModel()
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val current = summary?.takeIf { it.boardUid == boardUid && it.hasContent } ?: return
    val adManager = LocalAdManager.current
    val activity = androidx.compose.ui.platform.LocalContext.current.findActivity()
    val rewardedFlow = adManager?.rewardedAvailable ?: remember { MutableStateFlow(false) }
    val rewardedAvailable by rewardedFlow.collectAsStateWithLifecycle()
    var doubled by remember { mutableStateOf(setOf<MissionKind>()) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.result_missions_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            current.dailyCompletion?.let { daily ->
                Text(stringResource(R.string.result_streak, daily.streak), fontWeight = FontWeight.Bold)
                if (daily.usedProtection) Text(stringResource(R.string.result_streak_protected))
                if (daily.streakRewardSachets > 0) {
                    Text(stringResource(R.string.result_streak_reward, daily.streakRewardSachets))
                }
            }
            current.missions.forEach { mission ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("☑ " + missionTitle(mission.kind), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (mission.pawAwarded) stringResource(R.string.mission_reward, mission.sachets)
                            else stringResource(R.string.mission_reward_no_paw, mission.sachets),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (rewardedAvailable && mission.kind !in doubled) {
                    OutlinedButton(
                        onClick = {
                            if (adManager != null && activity != null) {
                                adManager.watchRewarded(activity, RewardedPlacement.DOUBLE_MISSION) {
                                    doubled = doubled + mission.kind
                                    viewModel.doubleMission(mission.kind)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.result_double_mission)) }
                } else if (mission.kind in doubled) {
                    Text(stringResource(R.string.ad_doubled), color = MaterialTheme.colorScheme.primary)
                }
            }
            current.milestones.forEach { percent ->
                Text(stringResource(R.string.result_milestone, percent), fontWeight = FontWeight.Medium)
            }
            current.sticker?.let {
                Text(
                    stringResource(
                        if (current.stickerShiny) R.string.result_sticker_shiny else R.string.result_sticker,
                        it.name(androidx.compose.ui.platform.LocalContext.current)
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            current.achievements.forEach {
                Text(stringResource(R.string.result_achievement, stringResource(it.nameRes)))
            }
        }
    }
}
