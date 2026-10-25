package com.vandircavalheiro.sudokugatos.ui.settings.language

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.components.ScrollbarLazyColumn
import com.vandircavalheiro.sudokugatos.ui.settings.SettingsScaffoldLazyColumn
import com.vandircavalheiro.sudokugatos.ui.util.AppLanguage
import com.vandircavalheiro.sudokugatos.ui.util.LanguageManager
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/** Idioma do app: português do Brasil, espanhol e inglês, com a troca aplicada na hora. */
@Destination(style = AnimatedNavigation::class)
@Composable
fun SettingsLanguageScreen(
    navigator: DestinationsNavigator
) {
    val activity = LocalContext.current.findActivity()
    val localeTags = LocalConfiguration.current.locales.toLanguageTags()
    val current = remember(localeTags) { LanguageManager.current() }

    SettingsScaffoldLazyColumn(
        titleText = stringResource(R.string.pref_app_language),
        navigator = navigator
    ) { paddingValues ->
        ScrollbarLazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(AppLanguage.entries.toList().size) { index ->
                val language = AppLanguage.entries[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = language == current,
                            role = Role.RadioButton,
                            onClick = { LanguageManager.set(language, activity) }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(language.flagRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(width = 36.dp, height = 24.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = stringResource(language.nativeNameRes),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp)
                    )
                    RadioButton(selected = language == current, onClick = null)
                }
            }
        }
    }
}
