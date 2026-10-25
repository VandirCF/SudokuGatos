package com.vandircavalheiro.sudokugatos.ui.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.billing.EntitlementMessage
import com.vandircavalheiro.sudokugatos.billing.EntitlementMessageKind
import com.vandircavalheiro.sudokugatos.ui.theme.LocalCatTheme
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeVictoryEffect

/**
 * Avisos que aparecem uma única vez por cima do app: fim do teste grátis, reembolso e expiração
 * (B7.3 a B7.5) e a cerimônia de revelação do Pretinho. Não aparecem durante uma partida.
 */
@Composable
fun AccessOverlays(
    enabled: Boolean,
    onSeePlans: () -> Unit,
    viewModel: AccessOverlaysViewModel = hiltViewModel()
) {
    if (!enabled) return
    val message by viewModel.message.collectAsStateWithLifecycle()
    val ceremony by viewModel.ceremonyPending.collectAsStateWithLifecycle(initialValue = false)
    val provisional by viewModel.pretinhoProvisional.collectAsStateWithLifecycle(initialValue = false)

    val current = message
    if (current != null) {
        EntitlementMessageDialog(
            message = current,
            onUnderstood = viewModel::dismissMessage,
            onSecondary = {
                viewModel.dismissMessage()
                onSeePlans()
            }
        )
    } else if (ceremony) {
        PretinhoCeremonyDialog(
            provisional = provisional,
            onUse = { viewModel.finishCeremony(useIt = true) },
            onLater = { viewModel.finishCeremony(useIt = false) }
        )
    }
}

/** Mensagens B7.3 a B7.5: tom gentil, só o que mudou, botão principal "Entendi". */
@Composable
fun EntitlementMessageDialog(
    message: EntitlementMessage,
    onUnderstood: () -> Unit,
    onSecondary: () -> Unit
) {
    Dialog(onDismissRequest = onUnderstood) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CatIllustration(LocalCatTheme.current.cat, Modifier.height(88.dp))
                val title = when (message.kind) {
                    EntitlementMessageKind.TRIAL_ENDED -> R.string.entitlement_trial_ended_title
                    EntitlementMessageKind.REFUNDED -> R.string.entitlement_refunded_title
                    EntitlementMessageKind.EXPIRED -> R.string.entitlement_expired_title
                }
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                when (message.kind) {
                    EntitlementMessageKind.TRIAL_ENDED -> {
                        Body(R.string.entitlement_trial_ended_body)
                        Body(R.string.entitlement_kept)
                        Body(R.string.entitlement_trial_ended_footer)
                    }
                    EntitlementMessageKind.REFUNDED -> {
                        Body(R.string.entitlement_refunded_body)
                        RemovedItems(message)
                        Body(R.string.entitlement_kept)
                        Body(R.string.entitlement_refunded_footer)
                    }
                    EntitlementMessageKind.EXPIRED -> {
                        Body(R.string.entitlement_expired_body)
                        Body(
                            if (message.hasNoAds) R.string.entitlement_expired_renew_noads
                            else R.string.entitlement_expired_renew
                        )
                    }
                }
                Button(onClick = onUnderstood, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.entitlement_understood))
                }
                // convite discreto, secundário
                TextButton(onClick = onSecondary) {
                    Text(
                        stringResource(
                            when (message.kind) {
                                EntitlementMessageKind.TRIAL_ENDED -> R.string.entitlement_action_plans
                                EntitlementMessageKind.REFUNDED -> R.string.entitlement_action_discover
                                EntitlementMessageKind.EXPIRED -> R.string.entitlement_action_renew
                            }
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun Body(resId: Int) {
    Text(
        text = stringResource(resId),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Lista apenas o que realmente foi removido daquele jogador (B7.4). */
@Composable
private fun RemovedItems(message: EntitlementMessage) {
    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        message.removedThemeIds.forEach { id ->
            ThemeCatalog.find(id)?.let {
                Text(stringResource(R.string.entitlement_item_theme, stringResource(it.nameRes)))
            }
        }
        if (message.removedGolden > 0) Text(stringResource(R.string.entitlement_item_golden, message.removedGolden))
        if (message.removedSachets > 0) Text(stringResource(R.string.entitlement_item_sachets, message.removedSachets))
    }
}

/** Revelação do Pretinho (B2): animação, mensagem comemorativa e a conquista "Mestre do Gatil". */
@Composable
fun PretinhoCeremonyDialog(provisional: Boolean, onUse: () -> Unit, onLater: () -> Unit) {
    val pretinho = ThemeCatalog.find(ThemeCatalog.PRETINHO) ?: return
    Dialog(onDismissRequest = onLater) {
        Surface(shape = RoundedCornerShape(28.dp), color = pretinho.palette(true).surface) {
            androidx.compose.foundation.layout.Box {
                ThemeVictoryEffect(pretinho, Modifier.matchParentSize())
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatIllustration(pretinho.cat, Modifier.height(130.dp), animated = true)
                    val textColor = pretinho.palette(true).text
                    Text(
                        text = stringResource(R.string.ceremony_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = pretinho.palette(true).primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.ceremony_text),
                        textAlign = TextAlign.Center,
                        color = textColor
                    )
                    Text(
                        text = stringResource(R.string.ceremony_achievement),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = pretinho.palette(true).accent
                    )
                    if (provisional) {
                        Text(
                            text = stringResource(R.string.ceremony_provisional),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = pretinho.palette(true).textSecondary
                        )
                    }
                    Button(onClick = onUse, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ceremony_use))
                    }
                    OutlinedButton(onClick = onLater, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ceremony_later))
                    }
                }
            }
        }
    }
}
