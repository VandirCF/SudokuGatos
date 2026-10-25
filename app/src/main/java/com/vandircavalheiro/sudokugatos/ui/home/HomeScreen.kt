package com.vandircavalheiro.sudokugatos.ui.home

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.core.utils.toFormattedString
import com.vandircavalheiro.sudokugatos.data.database.model.SavedGame
import com.vandircavalheiro.sudokugatos.destinations.AlbumScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.GameScreenDestination
import com.vandircavalheiro.sudokugatos.ads.LocalAdManager
import com.vandircavalheiro.sudokugatos.ads.RewardedPlacement
import com.vandircavalheiro.sudokugatos.ads.watchRewarded
import com.vandircavalheiro.sudokugatos.ui.retention.RetentionHomeSection
import com.vandircavalheiro.sudokugatos.ui.retention.RetentionHomeViewModel
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.components.ScrollbarLazyColumn
import com.vandircavalheiro.sudokugatos.ui.components.generation.GenerationDialog
import com.vandircavalheiro.sudokugatos.ui.components.generation.GenerationState
import com.vandircavalheiro.sudokugatos.ui.components.board.BoardPreview
import com.vandircavalheiro.sudokugatos.destinations.GatilScreenDestination
import com.vandircavalheiro.sudokugatos.ui.components.LanguageFlagsRow
import com.vandircavalheiro.sudokugatos.ui.game.components.SachetAmount
import com.vandircavalheiro.sudokugatos.ui.theme.LocalCatTheme
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootNavGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.time.ZonedDateTime
import kotlin.math.sqrt
import kotlin.time.toKotlinDuration

@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@RootNavGraph(start = true)
@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel(), navigator: DestinationsNavigator) {
    var continueGameDialog by rememberSaveable { mutableStateOf(false) }
    var lastGamesBottomSheet by rememberSaveable { mutableStateOf(false) }

    val lastGame by viewModel.lastSavedGame.collectAsStateWithLifecycle()
    val premiumActive by viewModel.premiumActive.collectAsStateWithLifecycle()
    val premiumDescription = stringResource(R.string.premium_home_crown_description)
    val lastGames by viewModel.lastGames.collectAsStateWithLifecycle(initialValue = emptyMap())
    val saveSelectedGameDifficultyType by
            viewModel.saveSelectedGameDifficultyType.collectAsStateWithLifecycle(false)
    val lastSelectedGameDifficultyType by
            viewModel.lastSelectedGameDifficultyType.collectAsStateWithLifecycle(
                    Pair(GameDifficulty.Easy, GameType.Default9x9)
            )

    LaunchedEffect(saveSelectedGameDifficultyType) {
        if (saveSelectedGameDifficultyType) {
            val (difficulty, type) = lastSelectedGameDifficultyType
            viewModel.selectedDifficulty = difficulty
            viewModel.selectedType = type
        }
    }

    val sachets by viewModel.sachets.collectAsStateWithLifecycle(initialValue = 0)
    val goldenSachets by viewModel.goldenSachets.collectAsStateWithLifecycle(initialValue = 0)
    LaunchedEffect(Unit) { viewModel.startRequestedGameIfAny() }

    val generationState by viewModel.generation.state.collectAsStateWithLifecycle()
    LaunchedEffect(generationState) {
        if (generationState == GenerationState.Completed) {
            viewModel.generation.cancel()
            navigator.navigate(GameScreenDestination(viewModel.insertedBoardUid, playedBefore = false))
        }
    }
    GenerationDialog(
        state = generationState,
        onRetry = viewModel.generation::retry,
        onCancel = viewModel.generation::cancel
    )

    val catTheme = LocalCatTheme.current
    Scaffold(
            modifier = Modifier.background(
                    Brush.verticalGradient(
                            listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            )
                    )
            ),
            containerColor = Color.Transparent
    ) { paddingValues ->
        // Fade curto ao trocar de idioma, para a mudança de textos não parecer um corte seco.
        val localeTags = LocalConfiguration.current.locales.toLanguageTags()
        val languageFade = remember { Animatable(1f) }
        LaunchedEffect(localeTags) {
            languageFade.snapTo(0f)
            languageFade.animateTo(1f, tween(durationMillis = 350))
        }
        // Rolável: em telas pequenas ou com fonte grande nada fica cortado; em telas altas o
        // espaçamento continua distribuído (altura mínima = altura disponível).
        BoxWithConstraints(
                modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxSize()
                        .graphicsLayer { alpha = languageFade.value }
        ) {
        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceAround
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                ) {
                    ThemeShortcutButton(onClick = { navigator.navigate(GatilScreenDestination()) })
                    LanguageFlagsRow()
                }
                Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    if (premiumActive) {
                        Text(
                            text = "👑",
                            modifier = Modifier.semantics { contentDescription = premiumDescription }
                        )
                        Spacer(Modifier.width(16.dp))
                    }
                    SachetAmount(amount = sachets)
                    Spacer(Modifier.width(16.dp))
                    SachetAmount(amount = goldenSachets, golden = true)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CatIllustration(
                        look = catTheme.cat,
                        modifier = Modifier.size(width = 144.dp, height = 120.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                        text = stringResource(R.string.home_welcome),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            com.vandircavalheiro.sudokugatos.ui.premium.StarterPackSection()

            val homeAdManager = LocalAdManager.current
            val homeRewardedFlow = homeAdManager?.rewardedAvailable ?: remember { MutableStateFlow(false) }
            val homeRewardedAvailable by homeRewardedFlow.collectAsStateWithLifecycle()
            val homeActivity = LocalContext.current.findActivity()
            val retentionViewModel: RetentionHomeViewModel = hiltViewModel()
            RetentionHomeSection(
                    onPlayDaily = { uid -> navigator.navigate(GameScreenDestination(uid, playedBefore = false)) },
                    onOpenAlbum = { navigator.navigate(AlbumScreenDestination()) },
                    rewardedAvailable = homeRewardedAvailable,
                    onWatchToDouble = { kind ->
                        if (homeAdManager != null && homeActivity != null) {
                            homeAdManager.watchRewarded(homeActivity, RewardedPlacement.DOUBLE_MISSION) {
                                retentionViewModel.doubleMission(kind)
                            }
                        }
                    },
                    viewModel = retentionViewModel
            )

            Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
            ) {
                Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PickerLabel(stringResource(R.string.home_label_difficulty))
                    HorizontalPicker(
                            text = stringResource(viewModel.selectedDifficulty.resName),
                            onLeftClick = { viewModel.changeDifficulty(-1) },
                            onRightClick = { viewModel.changeDifficulty(1) }
                    )
                    Spacer(Modifier.height(8.dp))
                    PickerLabel(stringResource(R.string.home_label_size))
                    HorizontalPicker(
                            text = stringResource(viewModel.selectedType.resName),
                            onLeftClick = { viewModel.changeType(-1) },
                            onRightClick = { viewModel.changeType(1) }
                    )
                }
            }

            Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (lastGame != null && !lastGame!!.completed) {
                    Button(
                            onClick = {
                                if (lastGames.size <= 1) {
                                    lastGame?.let {
                                        navigator.navigate(
                                                GameScreenDestination(
                                                        gameUid = it.uid,
                                                        playedBefore = true
                                                )
                                        )
                                    }
                                } else {
                                    lastGamesBottomSheet = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(64.dp)
                    ) { BigButtonText(stringResource(R.string.action_continue)) }
                    FilledTonalButton(
                            onClick = { continueGameDialog = true },
                            modifier = Modifier.fillMaxWidth().height(64.dp)
                    ) {
                        BigButtonText(stringResource(R.string.action_play))
                    }
                } else {
                    Button(
                            onClick = {
                                viewModel.startGame()
                            },
                            modifier = Modifier.fillMaxWidth().height(64.dp)
                    ) { BigButtonText(stringResource(R.string.action_play)) }
                }
            }
        }
        }

        if (continueGameDialog) {
            AlertDialog(
                    title = { Text(stringResource(R.string.dialog_new_game_title)) },
                    text = { Text(stringResource(R.string.dialog_new_game_text)) },
                    confirmButton = {
                        TextButton(
                                onClick = {
                                    continueGameDialog = false
                                    viewModel.startGame()
                                }
                        ) { Text(stringResource(R.string.dialog_new_game_positive)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { continueGameDialog = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                    onDismissRequest = { continueGameDialog = false }
            )
        }

        if (lastGamesBottomSheet) {
            ModalBottomSheet(onDismissRequest = { lastGamesBottomSheet = false }) {
                Text(
                        text =
                                pluralStringResource(
                                        id = R.plurals.last_x_games,
                                        count = lastGames.size,
                                        lastGames.size
                                ),
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                ScrollbarLazyColumn(
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clip(MaterialTheme.shapes.large)
                ) {
                    items(lastGames.toList()) { item ->
                        SavedSudokuPreview(
                                board = item.first.currentBoard,
                                difficulty = stringResource(item.second.difficulty.resName),
                                type = stringResource(item.second.type.resName),
                                savedGame = item.first,
                                onClick = {
                                    navigator.navigate(
                                            GameScreenDestination(
                                                    gameUid = item.first.uid,
                                                    playedBefore = true
                                            )
                                    )
                                    lastGamesBottomSheet = false
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GeneratingDialog(onDismiss: () -> Unit, text: String) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Column { Text(text = text, style = MaterialTheme.typography.bodyLarge) }
                    Column(modifier = Modifier.padding(top = 16.dp)) { CircularProgressIndicator() }
                }
            }
        }
    }
}

@Composable
private fun PickerLabel(text: String) {
    Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            letterSpacing = 2.sp,
            color = LocalContentColor.current.copy(alpha = 0.7f)
    )
}

@Composable
private fun BigButtonText(text: String) {
    Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
    )
}

@Composable
fun HorizontalPicker(
        modifier: Modifier = Modifier,
        text: String,
        onLeftClick: () -> Unit,
        onRightClick: () -> Unit
) {
    Row(
            modifier = modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onLeftClick) {
            Icon(
                    painter = painterResource(R.drawable.ic_round_keyboard_arrow_left_24),
                    contentDescription = null
            )
        }
        AnimatedContent(
                targetState = text,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "Animated text"
        ) { text -> Text(text) }
        IconButton(onClick = onRightClick) {
            Icon(
                    painter = painterResource(R.drawable.ic_round_keyboard_arrow_right_24),
                    contentDescription = null
            )
        }
    }
}

@Composable
fun SavedSudokuPreview(
        board: String,
        difficulty: String,
        type: String,
        savedGame: SavedGame,
        modifier: Modifier = Modifier,
        onClick: () -> Unit = {}
) {
    Box(
            modifier =
                    modifier.clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onClick)
                            .background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp))
    ) {
        Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                        modifier =
                                Modifier.clip(RoundedCornerShape(4.dp))
                                        .size(130.dp)
                                        .align(Alignment.CenterVertically)
                ) { BoardPreview(size = sqrt(board.length.toFloat()).toInt(), boardString = board) }
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("$difficulty $type")
                    Text(
                            text =
                                    stringResource(
                                            R.string.history_item_time,
                                            savedGame.timer.toKotlinDuration().toFormattedString()
                                    )
                    )
                    if (savedGame.lastPlayed != null) {
                        val lastPlayedRelative by
                                remember(savedGame) {
                                    mutableStateOf(
                                            DateUtils.getRelativeTimeSpanString(
                                                            savedGame.lastPlayed.toEpochSecond() *
                                                                    1000L,
                                                            ZonedDateTime.now().toEpochSecond() *
                                                                    1000L,
                                                            DateUtils.MINUTE_IN_MILLIS
                                                    )
                                                    .toString()
                                    )
                                }
                        Text(lastPlayedRelative)
                    }
                }
            }
            IconButton(onClick = onClick) {
                Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null
                )
            }
        }
    }
}
