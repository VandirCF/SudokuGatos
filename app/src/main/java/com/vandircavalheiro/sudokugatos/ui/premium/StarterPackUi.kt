package com.vandircavalheiro.sudokugatos.ui.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.billing.StarterPackManager
import com.vandircavalheiro.sudokugatos.billing.StarterPackOffer
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StarterPackViewModel @Inject constructor(private val manager: StarterPackManager) : ViewModel() {
    val offer = manager.offer

    fun load() {
        viewModelScope.launch { manager.refreshProducts() }
    }

    fun viewed() {
        viewModelScope.launch { manager.markViewed() }
    }

    fun buy(activity: android.app.Activity) = manager.buy(activity)
}

/**
 * Oferta de boas-vindas na Home (7.3): um cartão enquanto a oferta vale e o diálogo uma vez por dia
 * (no máximo 3 vezes). Nunca durante uma partida, sem contagem regressiva falsa e com "Agora não"
 * sempre visível. O pacote não inclui patinhas nem figurinhas.
 */
@Composable
fun StarterPackSection(viewModel: StarterPackViewModel = hiltViewModel()) {
    val offer by viewModel.offer.collectAsStateWithLifecycle(initialValue = null)
    var shownThisSession by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.load() }
    val current = offer ?: return
    LaunchedEffect(current.autoShow) {
        if (current.autoShow && !shownThisSession) {
            shownThisSession = true
            open = true
            viewModel.viewed()
        }
    }

    Card(
        onClick = { open = true },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.starter_card_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.starter_card_text), style = MaterialTheme.typography.bodySmall)
        }
    }
    if (open) {
        val activity = LocalContext.current.findActivity()
        StarterPackDialog(
            offer = current,
            onBuy = {
                activity?.let(viewModel::buy)
                open = false
            },
            onClose = { open = false }
        )
    }
}

@Composable
fun StarterPackDialog(offer: StarterPackOffer, onBuy: () -> Unit, onClose: () -> Unit) {
    val themeName = ThemeCatalog.find(offer.themeId)?.let { stringResource(it.nameRes) }.orEmpty()
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("🎁", style = MaterialTheme.typography.displaySmall)
                Text(
                    stringResource(R.string.starter_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.starter_intro),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🚫 " + stringResource(R.string.starter_item_noads), fontWeight = FontWeight.Medium)
                    Text("🐟 " + stringResource(R.string.starter_item_sachets, offer.sachets), fontWeight = FontWeight.Medium)
                    Text("✨🐟 " + stringResource(R.string.starter_item_golden, offer.goldenSachets), fontWeight = FontWeight.Medium)
                    Text("🐱 " + stringResource(R.string.starter_item_theme, themeName), fontWeight = FontWeight.Medium)
                }
                Text(
                    text = offer.priceText?.let { stringResource(R.string.starter_price, it) }
                        ?: stringResource(R.string.gatil_price_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = onBuy, enabled = offer.priceText != null, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.starter_buy))
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.starter_later)) }
                Text(
                    stringResource(R.string.starter_note),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
