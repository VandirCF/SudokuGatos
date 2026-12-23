package com.vandircavalheiro.sudokugatos.ui.debug

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.billing.PremiumPlan
import com.vandircavalheiro.sudokugatos.billing.SimulatedBillingProvider
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.RewardBreakdown
import com.vandircavalheiro.sudokugatos.ui.game.components.GameResultDialog
import com.vandircavalheiro.sudokugatos.ui.game.models.GameResult
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import com.vandircavalheiro.sudokugatos.ui.util.AppLanguage
import com.vandircavalheiro.sudokugatos.ui.util.LanguageManager
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/** Menu de debug (D4). Só é alcançável em builds de desenvolvimento. */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun DebugScreen(
    viewModel: DebugViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    val owned by viewModel.ownedIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val active by viewModel.activeTheme.collectAsStateWithLifecycle(initialValue = ThemeCatalog.default)
    var tick by remember { mutableIntStateOf(0) }
    var resultPreview by remember { mutableStateOf(false) }

    if (resultPreview) {
        GameResultDialog(
            result = GameResult(
                timeText = "05:32", difficulty = GameDifficulty.Moderate, type = GameType.Default9x9,
                mistakes = 0, livesLeft = 3,
                reward = RewardBreakdown(
                    base = 20, livesLeft = 3, livesBonus = 0.25, subtotal = 25, premiumPart = 0, multiplier = 1
                ),
                personalBestText = "05:32", newRecord = true
            ),
            onEvent = { resultPreview = false }
        )
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Debug") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val activity = LocalContext.current.findActivity()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Idioma", style = MaterialTheme.typography.titleMedium)
                    Text("atual: ${LanguageManager.current().tag}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { LanguageManager.set(AppLanguage.PT_BR, activity) }) { Text("PT") }
                        OutlinedButton(onClick = { LanguageManager.set(AppLanguage.ES, activity) }) { Text("ES") }
                        OutlinedButton(onClick = { LanguageManager.set(AppLanguage.EN, activity) }) { Text("EN") }
                        OutlinedButton(onClick = { LanguageManager.setRawTag("en-XA", activity) }) { Text("Pseudo") }
                    }
                }
            }

            item {
                val activity = LocalContext.current.findActivity()
                val context = LocalContext.current
                val log by viewModel.log.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("An\u00fancios (AdMob, IDs de teste)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.tryInterstitial(activity) }) { Text("Tentar") }
                        OutlinedButton(onClick = { viewModel.forceInterstitial(activity) }) { Text("For\u00e7ar") }
                        OutlinedButton(onClick = { viewModel.testRewarded(activity) }) { Text("Rewarded") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.toggleAdFailure() }) { Text("Falha") }
                        OutlinedButton(onClick = { viewModel.toggleNoAds() }) { Text("Sem An\u00fancios") }
                        OutlinedButton(onClick = { viewModel.toggleCeremony() }) { Text("Cerim\u00f4nia") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.markReveal() }) { Text("Revela\u00e7\u00e3o") }
                        OutlinedButton(onClick = { viewModel.adsSnapshot() }) { Text("Estado") }
                        OutlinedButton(onClick = { viewModel.resetAdCounters() }) { Text("Zerar") }
                        OutlinedButton(onClick = { viewModel.resetConsent(context) }) { Text("UMP") }
                        OutlinedButton(onClick = { viewModel.resetAgeGate() }) { Text("Idade") }
                    }
                    if (log.isNotEmpty()) Text(log, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                val activity = LocalContext.current.findActivity()
                val log by viewModel.log.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Compras (loja simulada)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.setBillingOutcome(SimulatedBillingProvider.Outcome.SUCCESS) }) { Text("Sucesso") }
                        OutlinedButton(onClick = { viewModel.setBillingOutcome(SimulatedBillingProvider.Outcome.PENDING) }) { Text("Pendente") }
                        OutlinedButton(onClick = { viewModel.setBillingOutcome(SimulatedBillingProvider.Outcome.CANCELED) }) { Text("Cancelar") }
                        OutlinedButton(onClick = { viewModel.setBillingOutcome(SimulatedBillingProvider.Outcome.ERROR) }) { Text("Erro") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.buySmallPack(activity) }) { Text("Comprar pequeno") }
                        OutlinedButton(onClick = { viewModel.completePendingPurchase() }) { Text("Aprovar") }
                        OutlinedButton(onClick = { viewModel.refundLastPurchase() }) { Text("Reembolsar") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.toggleConsumeFailure() }) { Text("Falha consumo") }
                        OutlinedButton(onClick = { viewModel.recoverPurchases() }) { Text("Recuperar") }
                        OutlinedButton(onClick = { viewModel.toggleRealBilling() }) { Text("Play real") }
                        OutlinedButton(onClick = { viewModel.resetBilling() }) { Text("Zerar") }
                    }
                    if (log.isNotEmpty()) Text(log, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                val log by viewModel.log.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Config remota, Starter Pack e analytics", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.applyTestCollection() }) { Text("Cole\u00e7\u00e3o de teste") }
                        OutlinedButton(onClick = { viewModel.applyBrokenConfig() }) { Text("Config inv\u00e1lida") }
                        OutlinedButton(onClick = { viewModel.resetRemoteConfig() }) { Text("Config local") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.unlockStarterOffer() }) { Text("Liberar oferta") }
                        OutlinedButton(onClick = { viewModel.starterPurchase() }) { Text("Comprar Starter") }
                        OutlinedButton(onClick = { viewModel.starterRefund() }) { Text("Reemb. Starter") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.showAnalytics() }) { Text("Eventos de analytics") }
                    }
                    if (log.isNotEmpty()) Text(log, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                val log by viewModel.log.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reten\u00e7\u00e3o (Desafio, miss\u00f5es, patinhas)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.completeDailyNow() }) { Text("Concluir desafio") }
                        OutlinedButton(onClick = { viewModel.completeGameNow() }) { Text("Partida simulada") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.fillPawsTo(false) }) { Text("Patinhas at\u00e9 60%") }
                        OutlinedButton(onClick = { viewModel.fillPawsTo(true) }) { Text("Patinhas at\u00e9 100%") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.showRetentionState() }) { Text("Estado") }
                        OutlinedButton(onClick = { viewModel.resetRetentionAll() }) { Text("Zerar reten\u00e7\u00e3o") }
                    }
                    if (log.isNotEmpty()) Text(log, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                val log by viewModel.log.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Premium e Sem An\u00fancios (simulado)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.accessSubscribe(PremiumPlan.YEARLY) }) { Text("Anual") }
                        OutlinedButton(onClick = { viewModel.accessSubscribe(PremiumPlan.MONTHLY) }) { Text("Mensal") }
                        OutlinedButton(onClick = { viewModel.accessBuyNoAds() }) { Text("Sem An\u00fanc.") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.accessScenario("trial_paid") }) { Text("Teste pago") }
                        OutlinedButton(onClick = { viewModel.accessScenario("trial_unpaid") }) { Text("Teste s/ cobran\u00e7a") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.accessScenario("renew") }) { Text("Renovar") }
                        OutlinedButton(onClick = { viewModel.accessScenario("cancel") }) { Text("Cancelar") }
                        OutlinedButton(onClick = { viewModel.accessScenario("expire") }) { Text("Expirar") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.accessScenario("grace") }) { Text("Car\u00eancia") }
                        OutlinedButton(onClick = { viewModel.accessScenario("hold") }) { Text("Em espera") }
                        OutlinedButton(onClick = { viewModel.accessScenario("recover") }) { Text("Regularizar") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.accessScenario("refund1") }) { Text("Reemb. 1\u00ba") }
                        OutlinedButton(onClick = { viewModel.accessScenario("refund2") }) { Text("Reemb. ciclo 2") }
                        OutlinedButton(onClick = { viewModel.accessScenario("refund_noads") }) { Text("Reemb. S/An.") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.accessRefresh() }) { Text("Reconsultar") }
                        OutlinedButton(onClick = { viewModel.showAccessState() }) { Text("Estado") }
                        OutlinedButton(onClick = { viewModel.accessReset() }) { Text("Zerar") }
                    }
                    if (log.isNotEmpty()) Text(log, style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                val sachets by viewModel.sachets.collectAsStateWithLifecycle(initialValue = 0)
                val golden by viewModel.goldenSachets.collectAsStateWithLifecycle(initialValue = 0)
                val log by viewModel.log.collectAsStateWithLifecycle()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Economia", style = MaterialTheme.typography.titleMedium)
                    Text("Sach\u00eas: $sachets    Dourados: $golden")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.addCurrency(Currency.SACHET, 100) }) { Text("+100") }
                        OutlinedButton(onClick = { viewModel.addCurrency(Currency.GOLDEN, 100) }) { Text("+100 \u2728") }
                        OutlinedButton(onClick = { viewModel.spendCurrency(Currency.SACHET, 50) }) { Text("-50") }
                        OutlinedButton(onClick = { viewModel.resetEconomy() }) { Text("Zerar") }
                    }
                    OutlinedButton(onClick = { resultPreview = true }) { Text("Pr\u00e9via da tela de resultado") }
                    Text("Patinhas e figurinhas", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.awardPaw("daily_challenge") }) { Text("Patinha 1") }
                        OutlinedButton(onClick = { viewModel.awardPaw("mission_2") }) { Text("Patinha 2") }
                        OutlinedButton(onClick = { viewModel.showRetentionSummary() }) { Text("Resumo") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.awardSticker(false) }) { Text("Figurinha") }
                        OutlinedButton(onClick = { viewModel.awardSticker(true) }) { Text("Brilhante") }
                        OutlinedButton(onClick = { viewModel.resetRetention() }) { Text("Zerar") }
                    }
                    if (log.isNotEmpty()) Text(log, style = MaterialTheme.typography.bodySmall)
                }
            }

            item { Text("Data (TimeGuard)", style = MaterialTheme.typography.titleMedium) }
            item {
                val guard = viewModel.timeGuard
                Text(
                    "tick=$tick  ${guard.today()}  mês=${guard.currentMonth()}  " +
                            "deslocamento=${guard.debugOffsetDays}d  suspeito=${guard.isClockSuspicious()}"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.shiftDays(-1); tick++ }) { Text("-1 dia") }
                    OutlinedButton(onClick = { viewModel.shiftDays(1); tick++ }) { Text("+1 dia") }
                    OutlinedButton(onClick = { viewModel.shiftDays(30); tick++ }) { Text("+30 dias") }
                    OutlinedButton(onClick = { viewModel.resetDate(); tick++ }) { Text("Zerar") }
                }
            }

            item {
                Text(
                    "Temas (ativo: ${stringResource(active.nameRes)})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.unlockAllThemes() }) { Text("Desbloquear todos") }
                    OutlinedButton(onClick = { viewModel.resetThemes() }) { Text("Resetar") }
                }
            }
            items(ThemeCatalog.all, key = { it.id }) { theme ->
                val has = theme.id in owned
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CatIllustration(theme.cat, Modifier.size(48.dp))
                    Text(
                        "${stringResource(theme.nameRes)}  (${stringResource(theme.level.labelRes)})",
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    )
                    Checkbox(
                        checked = has,
                        enabled = theme.id != ThemeCatalog.PRETINHO,
                        onCheckedChange = { viewModel.toggleTheme(theme.id, has) }
                    )
                }
            }

            item {
                Text("Figurinhas — Coleção 1 (24 assets)", style = MaterialTheme.typography.titleMedium)
            }
            items(StickerCatalog.collection1.stickers, key = { it.id }) { sticker ->
                StickerRow(sticker)
            }
        }
    }
}

@Composable
private fun StickerRow(sticker: StickerDefinition) {
    val context = LocalContext.current
    fun resId(name: String) = context.resources.getIdentifier(name, "drawable", context.packageName)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        for (asset in listOf(sticker.assetNormal, sticker.assetShiny)) {
            val id = resId(asset)
            if (id != 0) {
                Image(painterResource(id), contentDescription = asset, modifier = Modifier.size(72.dp))
            } else {
                Text("?", modifier = Modifier.size(72.dp))
            }
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text("${sticker.id}  ${sticker.name(androidx.compose.ui.platform.LocalContext.current)}")
            Text(sticker.description(androidx.compose.ui.platform.LocalContext.current), style = MaterialTheme.typography.bodySmall)
        }
    }
}
