package com.vandircavalheiro.sudokugatos.ui.game.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeVictoryEffect
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ads.RewardedPlacement
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.ui.game.models.GameResult
import com.vandircavalheiro.sudokugatos.ui.game.models.GameUiEvent
import com.vandircavalheiro.sudokugatos.ui.game.models.GameUiState
import com.vandircavalheiro.sudokugatos.ui.theme.LocalCatTheme
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration

private val GoldenColor = Color(0xFFFFB300)

/** Vidas da partida como patinhas: cheias = restantes, apagadas = perdidas. */
@Composable
fun LivesRow(livesLeft: Int, maxLives: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.lives_content_description, livesLeft, maxLives)
    val catTheme = LocalCatTheme.current
    // ícone de vida exclusivo do Pretinho: patinha âmbar com brilho
    val legendary = catTheme.id == ThemeCatalog.PRETINHO
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(maxLives) { index ->
            val alive = index < livesLeft
            Icon(
                painter = painterResource(R.drawable.ic_paw),
                contentDescription = null,
                tint = when {
                    !alive -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    legendary -> catTheme.cat.eyes
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier
                    .size(24.dp)
                    .then(
                        if (legendary && alive) Modifier.drawBehind {
                            drawCircle(
                                Brush.radialGradient(listOf(catTheme.cat.eyes.copy(alpha = 0.45f), Color.Transparent)),
                                radius = size.minDimension * 0.9f
                            )
                        } else Modifier
                    )
            )
        }
    }
}

@Composable
fun SachetAmount(
    amount: Int,
    modifier: Modifier = Modifier,
    golden: Boolean = false,
    prefix: String = ""
) {
    val description = stringResource(
        if (golden) R.string.golden_sachets_balance_description else R.string.sachets_balance_description,
        amount
    )
    Row(
        modifier = modifier.semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sachet),
            contentDescription = null,
            tint = if (golden) GoldenColor else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(text = "$prefix$amount", fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OutOfLivesDialog(
    uiState: GameUiState,
    onEvent: (GameUiEvent) -> Unit,
    rewardedAvailable: Boolean = false,
    onWatchAd: (RewardedPlacement, GameUiEvent) -> Unit = { _, _ -> }
) {
    val canRecover = uiState.lifeRecoveries < GameConfig.MAX_LIFE_RECOVERIES_PER_GAME
    val cost = GameConfig.LIFE_COST_SACHETS
    val affordable = uiState.sachetBalance >= cost
    Dialog(
        onDismissRequest = { onEvent(GameUiEvent.NavigateBack) },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CatIllustration(LocalCatTheme.current.cat, Modifier.size(width = 120.dp, height = 100.dp))
                Text(
                    text = stringResource(R.string.out_of_lives_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.out_of_lives_text),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canRecover) {
                    Button(
                        onClick = { onEvent(GameUiEvent.RecoverLifeWithSachets) },
                        enabled = affordable,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.out_of_lives_recover_sachets, cost)) }
                    Text(
                        text = stringResource(R.string.out_of_lives_balance, uiState.sachetBalance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { onEvent(GameUiEvent.RecoverLifeWithGolden) },
                        enabled = uiState.goldenBalance >= GameConfig.LIFE_COST_GOLDEN_SACHETS,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.out_of_lives_recover_golden, GameConfig.LIFE_COST_GOLDEN_SACHETS)) }
                    Text(
                        text = stringResource(R.string.out_of_lives_golden_balance, uiState.goldenBalance),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (rewardedAvailable) {
                        OutlinedButton(
                            onClick = { onWatchAd(RewardedPlacement.RECOVER_LIFE, GameUiEvent.LifeRewardEarned) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.ad_watch_recover_life)) }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.out_of_lives_limit_reached),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { onEvent(GameUiEvent.RestartAfterOutOfLives) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.out_of_lives_restart)) }
                TextButton(onClick = { onEvent(GameUiEvent.GiveUpAfterOutOfLives) }) {
                    Text(stringResource(R.string.out_of_lives_give_up))
                }
            }
        }
    }
}

/**
 * Tela de fim de partida (vitória). O espaço de "missões concluídas" e patinhas da Fase 6 fica
 * reservado em [missionsSection], hoje vazio.
 */
@Composable
fun GameResultDialog(
    result: GameResult,
    onEvent: (GameUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    doubled: Boolean = false,
    rewardedAvailable: Boolean = false,
    onWatchAd: (RewardedPlacement, GameUiEvent) -> Unit = { _, _ -> },
    missionsSection: (@Composable () -> Unit)? = null
) {
    Dialog(
        onDismissRequest = { onEvent(GameUiEvent.DismissResult) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box {
            ThemeVictoryEffect(LocalCatTheme.current, Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CatIllustration(LocalCatTheme.current.cat, Modifier.size(width = 168.dp, height = 140.dp), animated = true)
                Text(
                    text = stringResource(R.string.result_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (result.newRecord) {
                    Text(
                        text = stringResource(R.string.result_new_record),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResultRow(stringResource(R.string.result_time), result.timeText)
                        ResultRow(stringResource(R.string.result_difficulty), stringResource(result.difficulty.resName))
                        ResultRow(stringResource(R.string.result_mistakes), result.mistakes.toString())
                        ResultRow(stringResource(R.string.result_lives_left), "${result.livesLeft}/${GameConfig.STARTING_LIVES}")
                        Text(
                            text = stringResource(R.string.result_personal_best, result.personalBestText),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val reward = result.reward
                if (reward.total > 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RewardRow(stringResource(R.string.result_reward_base), reward.base)
                            val bonusPercent = (reward.livesBonus * 100).toInt()
                            if (reward.subtotal > reward.base) {
                                val label = if (reward.perfectGame) R.string.result_reward_perfect
                                else R.string.result_reward_lives_bonus
                                RewardRow(stringResource(label, bonusPercent), reward.subtotal - reward.base, plus = true)
                            }
                            if (reward.premiumPart > 0) {
                                RewardRow(stringResource(R.string.result_reward_premium), reward.premiumPart, plus = true)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.result_reward_total),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                SachetAmount(if (doubled) reward.total * GameConfig.REWARDED_MULTIPLIER else reward.total)
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.result_no_reward),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                result.premiumComparison?.let { comparison ->
                    Text(
                        text = stringResource(
                            if (comparison.hasNoAds) R.string.premium_comparison_noads
                            else R.string.premium_comparison_free,
                            comparison.sachetsWithPremium
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (reward.total > 0) {
                    if (doubled) {
                        Text(
                            text = stringResource(R.string.ad_doubled),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (rewardedAvailable) {
                        OutlinedButton(
                            onClick = { onWatchAd(RewardedPlacement.DOUBLE_SACHETS, GameUiEvent.DoubleRewardEarned) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.ad_watch_double, reward.total)) }
                    }
                }

                missionsSection?.invoke()

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onEvent(GameUiEvent.DismissResult) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = if (reward.total > 0) {
                            stringResource(
                                R.string.result_receive,
                                if (doubled) reward.total * GameConfig.REWARDED_MULTIPLIER else reward.total
                            )
                        }
                        else stringResource(R.string.result_continue),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onEvent(GameUiEvent.ResultNewGame) },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.result_new_game)) }
                    OutlinedButton(
                        onClick = { onEvent(GameUiEvent.ResultMenu) },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.result_menu)) }
                }
            }
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun RewardRow(label: String, amount: Int, plus: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SachetAmount(amount, prefix = if (plus) "+" else "")
    }
}

/** Sem dicas no estoque: comprar 1 com Sachês ou ganhar 1 com um anúncio recompensado (opcional). */
@Composable
fun OutOfHintsDialog(
    uiState: GameUiState,
    onEvent: (GameUiEvent) -> Unit,
    rewardedAvailable: Boolean,
    onWatchAd: (RewardedPlacement, GameUiEvent) -> Unit
) {
    val cost = GameConfig.HINT_COST_SACHETS
    Dialog(onDismissRequest = { onEvent(GameUiEvent.DismissHintDialog) }) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.hint_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.hint_dialog_text),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onEvent(GameUiEvent.BuyHintWithSachets) },
                    enabled = uiState.sachetBalance >= cost,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.hint_buy_sachets, cost)) }
                Text(
                    text = stringResource(R.string.out_of_lives_balance, uiState.sachetBalance),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rewardedAvailable) {
                    OutlinedButton(
                        onClick = { onWatchAd(RewardedPlacement.FREE_HINT, GameUiEvent.HintRewardEarned) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.ad_watch_free_hint)) }
                }
                TextButton(onClick = { onEvent(GameUiEvent.DismissHintDialog) }) {
                    Text(stringResource(R.string.hint_dialog_cancel))
                }
            }
        }
    }
}
