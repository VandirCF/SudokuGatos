package com.vandircavalheiro.sudokugatos.ui.retention

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@HiltViewModel
class YearFrameViewModel @Inject constructor(storage: StorageManager) : ViewModel() {
    /** Recompensas do Álbum que mudam o tabuleiro: moldura "Ano 1" (12 figurinhas) e brilho (12 brilhantes). */
    val rewards = storage.albumRewardsFlow().map { list ->
        val ids = list.map { it.rewardId }.toSet()
        (GameConfig.ALBUM_REWARD_TWELVE in ids) to (GameConfig.ALBUM_REWARD_TWELVE_SHINY in ids)
    }
}

/**
 * Moldura exclusiva "Ano 1" do tabuleiro (recompensa do Álbum): borda dourada; com as 12 brilhantes
 * ganha um brilho que gira. É só visual e permanente, como as demais recompensas do Álbum.
 */
@Composable
fun rememberYearFrameModifier(viewModel: YearFrameViewModel = hiltViewModel()): Modifier {
    val rewards by viewModel.rewards.collectAsStateWithLifecycle(initialValue = false to false)
    val (hasFrame, legendary) = rewards
    val transition = rememberInfiniteTransition(label = "year_frame")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "year_frame_phase"
    )
    if (!hasFrame) return Modifier
    val gold = Color(0xFFFFC107)
    val colors = if (legendary) {
        val shift = (phase * 6f).toInt() % 3
        listOf(gold, Color(0xFFFFF59D), Color.White, Color(0xFFFFF59D), gold).let { base ->
            base.drop(shift) + base.take(shift)
        }
    } else listOf(gold, Color(0xFFFFB300), gold)
    return Modifier.border(BorderStroke(3.dp, Brush.linearGradient(colors)), RoundedCornerShape(10.dp))
}
