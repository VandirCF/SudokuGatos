package com.vandircavalheiro.sudokugatos.ui.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.destinations.AboutScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.BackupScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.FoldersScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.LearnScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.SettingsCategoriesScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.AchievementsScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.AlbumScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.GatilScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.PlansScreenDestination
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.components.PreferenceRow
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Destination(style = AnimatedNavigation::class)
@Composable
fun MoreScreen(
    navigator: DestinationsNavigator
) {
    Scaffold(
        contentWindowInsets = WindowInsets.statusBars
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )

            PreferenceRow(
                title = stringResource(R.string.themes_title),
                painter = painterResource(R.drawable.ic_cat_silhouette),
                onClick = { navigator.navigate(GatilScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.premium_title),
                painter = rememberVectorPainter(Icons.Rounded.Star),
                onClick = { navigator.navigate(PlansScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.album_title),
                painter = rememberVectorPainter(Icons.Rounded.PhotoLibrary),
                onClick = { navigator.navigate(AlbumScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.achievements_title),
                painter = rememberVectorPainter(Icons.Rounded.EmojiEvents),
                onClick = { navigator.navigate(AchievementsScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.settings_title),
                painter = painterResource(R.drawable.ic_settings_24),
                onClick = { navigator.navigate(SettingsCategoriesScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.backup_restore_title),
                painter = rememberVectorPainter(image = Icons.Rounded.SettingsBackupRestore),
                onClick = { navigator.navigate(BackupScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.title_folders),
                painter = rememberVectorPainter(Icons.Outlined.Folder),
                onClick = { navigator.navigate(FoldersScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.learn_screen_title),
                painter = painterResource(R.drawable.ic_outline_help_outline_24),
                onClick = { navigator.navigate(LearnScreenDestination()) }
            )
            PreferenceRow(
                title = stringResource(R.string.about_title),
                painter = painterResource(R.drawable.ic_outline_info_24),
                onClick = { navigator.navigate(AboutScreenDestination()) }
            )
        }
    }
}
