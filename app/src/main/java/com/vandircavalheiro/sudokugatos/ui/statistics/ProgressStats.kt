package com.vandircavalheiro.sudokugatos.ui.statistics

import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.domain.repository.RecordRepository
import com.vandircavalheiro.sudokugatos.retention.DailyChallengeManager
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.retention.StatsManager
import com.vandircavalheiro.sudokugatos.retention.StatsSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.format.TextStyle
import javax.inject.Inject

@HiltViewModel
class ProgressStatsViewModel @Inject constructor(
    records: RecordRepository,
    store: RetentionStore,
    private val storage: StorageManager,
    private val statsManager: StatsManager,
    private val daily: DailyChallengeManager,
    entitlement: EntitlementManager
) : ViewModel() {
    val premiumActive = entitlement.isPremiumActive

    val summary: Flow<StatsSummary> = combine(records.getAll(), store.flow, storage.stickersFlow()) { recs, state, stickers ->
        statsManager.build(recs, state, daily.visibleStreak(state), storage.pawHistory(), stickers)
    }
}

/**
 * Seção "Meu progresso" das estatísticas (6.6): partidas, taxa de conclusão, Partidas Perfeitas,
 * sequências, figurinhas e patinhas por mês. Os gráficos de evolução e o histórico detalhado são do
 * Premium; sem Premium os dados continuam guardados e aparece um convite discreto.
 */
@Composable
fun ProgressStatsSection(onSeePlans: () -> Unit, viewModel: ProgressStatsViewModel = hiltViewModel()) {
    val summary by viewModel.summary.collectAsStateWithLifecycle(initialValue = null)
    val premium by viewModel.premiumActive.collectAsStateWithLifecycle()
    val stats = summary ?: return
    val locale = LocalConfiguration.current.locales[0]

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(stringResource(R.string.stats_progress_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatLine(stringResource(R.string.stats_completed), stats.completed.toString())
                StatLine(
                    stringResource(R.string.stats_completion_rate),
                    stats.completionRate?.let { stringResource(R.string.win_rate_percentage, (it * 100).toInt()) }
                        ?: stringResource(R.string.no_value_default)
                )
                StatLine(stringResource(R.string.stats_perfect), stats.perfectGames.toString())
                StatLine(stringResource(R.string.stats_streak), "🔥 ${stats.currentStreak}")
                StatLine(stringResource(R.string.stats_streak_max), stats.maxStreak.toString())
                StatLine(stringResource(R.string.stats_stickers), "${stats.stickers} (✨ ${stats.shinyStickers})")
            }
        }
        if (stats.pawsByMonth.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.stats_paws_by_month), fontWeight = FontWeight.Bold)
                    stats.pawsByMonth.takeLast(6).forEach { (month, count) ->
                        StatLine(
                            month.month.getDisplayName(TextStyle.SHORT, locale) + " " + month.year,
                            "🐾 $count"
                        )
                    }
                }
            }
        }
        if (premium) {
            PremiumStats(stats, locale)
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.stats_premium_title), fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.stats_premium_locked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onSeePlans) { Text(stringResource(R.string.premium_see_plans)) }
                }
            }
        }
    }
}

@Composable
private fun PremiumStats(stats: StatsSummary, locale: java.util.Locale) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.stats_premium_title), fontWeight = FontWeight.Bold)
            if (stats.byDifficulty.isNotEmpty()) {
                stats.byDifficulty.forEach { d ->
                    StatLine(
                        stringResource(d.difficulty.resName) + " (${d.completed})",
                        (d.bestTime?.seconds?.let { DateUtils.formatElapsedTime(it) } ?: "-") + " / " +
                            (d.averageTime?.seconds?.let { DateUtils.formatElapsedTime(it) } ?: "-")
                    )
                }
            }
            if (stats.evolution.isNotEmpty()) {
                Text(stringResource(R.string.stats_evolution), style = MaterialTheme.typography.labelLarge)
                val max = stats.evolution.maxOf { it.averageSeconds }.coerceAtLeast(1)
                val barColor = MaterialTheme.colorScheme.primary
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                ) {
                    val gap = 12.dp.toPx()
                    val width = (size.width - gap * (stats.evolution.size - 1)) / stats.evolution.size
                    stats.evolution.forEachIndexed { i, point ->
                        val h = size.height * point.averageSeconds / max
                        drawRect(
                            barColor, Offset(i * (width + gap), size.height - h), Size(width, h)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    stats.evolution.forEach {
                        Text(
                            it.month.month.getDisplayName(TextStyle.SHORT, locale),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            if (stats.history.isNotEmpty()) {
                Text(stringResource(R.string.stats_history), style = MaterialTheme.typography.labelLarge)
                stats.history.take(10).forEach { record ->
                    StatLine(
                        stringResource(record.difficulty.resName) + " · " + record.date.toLocalDate(),
                        DateUtils.formatElapsedTime(record.time.seconds)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
