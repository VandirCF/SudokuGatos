package com.vandircavalheiro.sudokugatos.ui.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vandircavalheiro.sudokugatos.R
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.PrivacyTip
import com.vandircavalheiro.sudokugatos.ads.LocalAdManager
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.vandircavalheiro.sudokugatos.BuildConfig
import com.vandircavalheiro.sudokugatos.destinations.DebugScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsAdvancedHintScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsAppearanceScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsAssistanceScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsGameplayScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsLanguageScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsOtherScreenDestination
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.components.PreferenceRow
import com.vandircavalheiro.sudokugatos.ui.components.ScrollbarLazyColumn
import com.vandircavalheiro.sudokugatos.ui.components.collapsing_topappbar.CollapsingTitle
import com.vandircavalheiro.sudokugatos.ui.components.collapsing_topappbar.CollapsingTopAppBar
import com.vandircavalheiro.sudokugatos.ui.components.collapsing_topappbar.rememberTopAppBarScrollBehavior
import com.vandircavalheiro.sudokugatos.ui.settings.components.AppThemePreviewItem
import com.vandircavalheiro.sudokugatos.ui.util.getCurrentLocaleString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Destination(style = AnimatedNavigation::class)
@Composable
fun SettingsCategoriesScreen(
    navigator: DestinationsNavigator,
    launchedFromGame: Boolean = false
) {
    val context = LocalContext.current
    val currentLanguage by remember { mutableStateOf(getCurrentLocaleString(context)) }
    val adManager = LocalAdManager.current
    val privacyActivity = context.findActivity()
    val privacyAvailable = adManager?.privacyOptionsRequired() == true
    SettingsScaffoldLazyColumn(
        titleText = stringResource(R.string.settings_title),
        navigator = navigator
    ) { paddingValues ->
        ScrollbarLazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxWidth()
        ) {
            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_appearance),
                    subtitle = stringResource(R.string.perf_appearance_summary),
                    onClick = {
                        navigator.navigate(SettingsAppearanceScreenDestination())
                    },
                    painter = rememberVectorPainter(Icons.Outlined.Palette)
                )
            }

            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_gameplay),
                    subtitle = stringResource(R.string.perf_gameplay_summary),
                    onClick = {
                        navigator.navigate(SettingsGameplayScreenDestination())
                    },
                    painter = rememberVectorPainter(Icons.Outlined.Extension)
                )
            }

            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_assistance),
                    subtitle = stringResource(R.string.perf_assistance_summary),
                    onClick = {
                        navigator.navigate(SettingsAssistanceScreenDestination())
                    },
                    painter = rememberVectorPainter(Icons.Outlined.TipsAndUpdates)
                )
            }

            item {
                PreferenceRow(
                    title = stringResource(R.string.advanced_hint_title),
                    subtitle = stringResource(R.string.advanced_hint_summary),
                    onClick = { navigator.navigate(SettingsAdvancedHintScreenDestination()) },
                    painter = rememberVectorPainter(Icons.Rounded.AutoAwesome)
                )
            }

            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_app_language),
                    subtitle = currentLanguage,
                    onClick = {
                        navigator.navigate(SettingsLanguageScreenDestination())
                    },
                    painter = rememberVectorPainter(Icons.Outlined.Language)
                )
            }
            if (privacyAvailable && adManager != null && privacyActivity != null) {
                item {
                    PreferenceRow(
                        title = stringResource(R.string.privacy_options_title),
                        subtitle = stringResource(R.string.privacy_options_summary),
                        onClick = { adManager.showPrivacyOptions(privacyActivity) },
                        painter = rememberVectorPainter(Icons.Outlined.PrivacyTip)
                    )
                }
            }
            if (BuildConfig.DEBUG) {
                item {
                    PreferenceRow(
                        title = "Debug",
                        subtitle = "Temas, figurinhas e data (apenas desenvolvimento)",
                        onClick = { navigator.navigate(DebugScreenDestination()) },
                        painter = rememberVectorPainter(Icons.Outlined.BugReport)
                    )
                }
            }
            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_other),
                    subtitle = stringResource(R.string.perf_other_summary),
                    onClick = {
                        navigator.navigate(SettingsOtherScreenDestination(launchedFromGame = launchedFromGame))
                    },
                    painter = rememberVectorPainter(Icons.Outlined.MoreHoriz)
                )
            }
        }
    }
}

@Composable
fun SettingsCategory(
    modifier: Modifier = Modifier,
    title: String
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, bottom = 16.dp, top = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun AppThemeItem(
    title: String,
    colorScheme: ColorScheme,
    amoledBlack: Boolean,
    darkTheme: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(115.dp)
            .padding(start = 8.dp, end = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        AppThemePreviewItem(
            selected = selected,
            onClick = onClick,
            colorScheme = colorScheme.copy(
                background =
                if (amoledBlack && (darkTheme == 0 && isSystemInDarkTheme() || darkTheme == 2)) {
                    Color.Black
                } else {
                    colorScheme.background
                }
            ),
            shapes = MaterialTheme.shapes
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
fun SettingsScaffoldLazyColumn(
    navigator: DestinationsNavigator,
    titleText: String,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val scrollBehavior = rememberTopAppBarScrollBehavior()

    Scaffold(
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = {
            snackbarHostState?.let {
                SnackbarHost(it)
            }
        },
        topBar = {
            CollapsingTopAppBar(
                collapsingTitle = CollapsingTitle.medium(titleText = titleText),
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_round_arrow_back_24),
                            contentDescription = null
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddingValues ->
        content(paddingValues)
    }
}