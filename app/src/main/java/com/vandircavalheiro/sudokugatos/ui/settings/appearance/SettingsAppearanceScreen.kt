package com.vandircavalheiro.sudokugatos.ui.settings.appearance

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.core.PreferencesConstants
import com.vandircavalheiro.sudokugatos.data.datastore.AppSettingsManager
import com.vandircavalheiro.sudokugatos.destinations.SettingsBoardThemeDestination
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.components.PreferenceRow
import com.vandircavalheiro.sudokugatos.ui.components.PreferenceRowSwitch
import com.vandircavalheiro.sudokugatos.ui.components.ScrollbarLazyColumn
import com.vandircavalheiro.sudokugatos.ui.settings.AppThemeItem
import com.vandircavalheiro.sudokugatos.ui.settings.DateFormatDialog
import com.vandircavalheiro.sudokugatos.ui.settings.SelectionDialog
import com.vandircavalheiro.sudokugatos.ui.settings.SetDateFormatPatternDialog
import com.vandircavalheiro.sudokugatos.ui.settings.SettingsScaffoldLazyColumn
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.time.ZonedDateTime
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

@Destination(style = AnimatedNavigation::class)
@Composable
fun SettingsAppearanceScreen(
    viewModel: SettingsAppearanceViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    var darkModeDialog by rememberSaveable { mutableStateOf(false) }
    var dateFormatDialog by rememberSaveable { mutableStateOf(false) }
    var customFormatDialog by rememberSaveable { mutableStateOf(false) }

    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle(initialValue = PreferencesConstants.DEFAULT_DARK_THEME)
    val dateFormat by viewModel.dateFormat.collectAsStateWithLifecycle(initialValue = "")
    val amoledBlack by viewModel.amoledBlack.collectAsStateWithLifecycle(initialValue = PreferencesConstants.DEFAULT_AMOLED_BLACK)

    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle(initialValue = ThemeCatalog.default)
    val ownedIds by viewModel.ownedIds.collectAsStateWithLifecycle(initialValue = emptySet())

    SettingsScaffoldLazyColumn(
        titleText = stringResource(R.string.pref_appearance),
        navigator = navigator
    ) { paddingValues ->
        ScrollbarLazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxWidth()
        ) {
            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_dark_theme),
                    subtitle = when (darkTheme) {
                        0 -> stringResource(R.string.pref_dark_theme_follow)
                        1 -> stringResource(R.string.pref_dark_theme_off)
                        2 -> stringResource(R.string.pref_dark_theme_on)
                        else -> ""
                    },
                    onClick = { darkModeDialog = true },
                    painter = rememberVectorPainter(Icons.Outlined.DarkMode)
                )
            }

            item {
                Text(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    text = stringResource(R.string.pref_app_theme)
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp)
                ) {
                    items(ThemeCatalog.all, key = { it.id }) { theme ->
                        val owned = theme.id in ownedIds
                        val isDark = when (darkTheme) {
                            0 -> isSystemInDarkTheme()
                            1 -> false
                            else -> true
                        }
                        Box {
                            AppThemeItem(
                                title = stringResource(theme.nameRes),
                                colorScheme = theme.palette(isDark).toColorScheme(isDark, amoledBlack),
                                onClick = { if (owned) viewModel.selectTheme(theme.id) },
                                selected = activeTheme.id == theme.id,
                                amoledBlack = amoledBlack,
                                darkTheme = darkTheme,
                            )
                            if (!owned) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = stringResource(theme.level.labelRes),
                                    modifier = Modifier
                                        .padding(top = 8.dp, end = 16.dp)
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            item {
                PreferenceRowSwitch(
                    title = stringResource(R.string.pref_pure_black),
                    checked = amoledBlack,
                    onClick = {
                        viewModel.updateAmoledBlack(!amoledBlack)
                    },
                    painter = rememberVectorPainter(Icons.Outlined.Contrast)
                )
            }
            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_board_theme_title),
                    subtitle = stringResource(R.string.pref_board_theme_summary),
                    onClick = {
                        navigator.navigate(SettingsBoardThemeDestination())
                    },
                    painter = rememberVectorPainter(Icons.Outlined.Tag)
                )
            }
            item {
                PreferenceRow(
                    title = stringResource(R.string.pref_date_format),
                    subtitle = "${dateFormat.ifEmpty { stringResource(R.string.label_default) }} (${
                        ZonedDateTime.now().format(AppSettingsManager.dateFormat(dateFormat))
                    })",
                    onClick = { dateFormatDialog = true },
                    painter = rememberVectorPainter(Icons.Outlined.EditCalendar)
                )
            }
        }
    }

    if (darkModeDialog) {
        SelectionDialog(
            title = stringResource(R.string.pref_dark_theme),
            selections = listOf(
                stringResource(R.string.pref_dark_theme_follow),
                stringResource(R.string.pref_dark_theme_off),
                stringResource(R.string.pref_dark_theme_on)
            ),
            selected = darkTheme,
            onSelect = { index ->
                viewModel.updateDarkTheme(index)
            },
            onDismiss = { darkModeDialog = false }
        )
    } else if (dateFormatDialog) {
        DateFormatDialog(
            title = stringResource(R.string.pref_date_format),
            entries = DateFormats.associateWith { dateFormatEntry ->
                val dateString = ZonedDateTime.now().format(
                    when (dateFormatEntry) {
                        "" -> {
                            DateTimeFormatter.ofPattern(
                                DateTimeFormatterBuilder.getLocalizedDateTimePattern(
                                    FormatStyle.SHORT,
                                    null,
                                    IsoChronology.INSTANCE,
                                    Locale.getDefault()
                                )
                            )
                        }

                        else -> {
                            DateTimeFormatter.ofPattern(dateFormatEntry)
                        }
                    }
                )
                "${dateFormatEntry.ifEmpty { stringResource(R.string.label_default) }} ($dateString)"
            },
            customDateFormatText =
            if (!DateFormats.contains(dateFormat))
                "$dateFormat (${
                    ZonedDateTime.now().format(DateTimeFormatter.ofPattern(dateFormat))
                })"
            else stringResource(R.string.pref_date_format_custom_label),
            selected = dateFormat,
            onSelect = { format ->
                if (format == "custom") {
                    customFormatDialog = true
                } else {
                    viewModel.updateDateFormat(format)
                }
                dateFormatDialog = false
            },
            onDismiss = { dateFormatDialog = false },

            )
    }

    if (customFormatDialog) {
        var customDateFormat by rememberSaveable {
            mutableStateOf(
                if (DateFormats.contains(
                        dateFormat
                    )
                ) "" else dateFormat
            )
        }
        var invalidCustomDateFormat by rememberSaveable { mutableStateOf(false) }
        var dateFormatPreview by rememberSaveable { mutableStateOf("") }

        SetDateFormatPatternDialog(
            onConfirm = {
                if (viewModel.checkCustomDateFormat(customDateFormat)) {
                    viewModel.updateDateFormat(customDateFormat)
                    invalidCustomDateFormat = false
                    customFormatDialog = false
                } else {
                    invalidCustomDateFormat = true
                }
            },
            onDismissRequest = { customFormatDialog = false },
            onTextValueChange = { text ->
                customDateFormat = text
                if (invalidCustomDateFormat) invalidCustomDateFormat = false

                dateFormatPreview = if (viewModel.checkCustomDateFormat(customDateFormat)) {
                    ZonedDateTime.now()
                        .format(DateTimeFormatter.ofPattern(customDateFormat))
                } else {
                    ""
                }
            },
            customDateFormat = customDateFormat,
            invalidCustomDateFormat = invalidCustomDateFormat,
            datePreview = dateFormatPreview
        )
    }
}

private val DateFormats = listOf(
    "",
    "dd/MM/yy",
    "dd.MM.yy",
    "MM/dd/yy",
    "yyyy-MM-dd",
    "dd MMM yyyy",
    "MMM dd, yyyy"
)