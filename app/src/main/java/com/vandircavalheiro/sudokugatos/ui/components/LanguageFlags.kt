package com.vandircavalheiro.sudokugatos.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.vandircavalheiro.sudokugatos.ui.util.AppLanguage
import com.vandircavalheiro.sudokugatos.ui.util.LanguageManager
import com.vandircavalheiro.sudokugatos.ui.util.findActivity

/**
 * Seletor de idioma por bandeiras (ícones vetoriais, não emojis). Todas mantêm as cores reais; a
 * bandeira ativa fica 20% maior e com anel na cor do tema. Cada alvo de toque tem 48dp.
 */
private const val SELECTED_SCALE = 1.2f

@Composable
fun LanguageFlagsRow(modifier: Modifier = Modifier) {
    val activity = LocalContext.current.findActivity()
    val localeTags = LocalConfiguration.current.locales.toLanguageTags()
    val current = remember(localeTags) { LanguageManager.current() }
    val flagShape = RoundedCornerShape(4.dp)

    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEach { language ->
            val selected = language == current
            val name = stringResource(language.nativeNameRes)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { LanguageManager.set(language, activity) }
                    )
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center
            ) {
                val scale by animateFloatAsState(if (selected) SELECTED_SCALE else 1f, label = "flag_scale")
                Image(
                    painter = painterResource(language.flagRes),
                    contentDescription = null,
                    modifier = Modifier
                        .size(width = 30.dp * scale, height = 20.dp * scale)
                        .clip(flagShape)
                        .border(
                            width = if (selected) 2.dp else 0.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = flagShape
                        )
                )
            }
        }
    }
}
