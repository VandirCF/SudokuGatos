package com.vandircavalheiro.sudokugatos.ui.premium

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.billing.AccessMessageType
import com.vandircavalheiro.sudokugatos.billing.AccessProduct
import com.vandircavalheiro.sudokugatos.billing.PremiumPlan
import com.vandircavalheiro.sudokugatos.billing.PremiumState
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.theme.cats.CatIllustration
import com.vandircavalheiro.sudokugatos.ui.theme.LocalCatTheme
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Tela de planos (B3/B7.1). Anual pré-selecionado, sem contagem regressiva falsa e com o botão de
 * fechar sempre visível. Não lista figurinhas, patinhas nem metas como benefício: são iguais para todos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Destination(style = AnimatedNavigation::class)
@Composable
fun PlansScreen(
    viewModel: PlansViewModel = hiltViewModel(),
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val state by viewModel.premiumState.collectAsStateWithLifecycle()
    val activePlan by viewModel.premiumPlan.collectAsStateWithLifecycle()
    val ownsNoAds by viewModel.ownsNoAds.collectAsStateWithLifecycle()
    val everSubscribed by viewModel.everSubscribed.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(PremiumPlan.YEARLY) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Lembrete pós-assinatura: o Android não avisa o app quando ele é desinstalado, então o aviso de que
    // desinstalar não cancela a cobrança é dado aqui, logo depois da contratação.
    var subscribedReminder by remember { mutableStateOf<AccessMessageType?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect {
            if (it == AccessMessageType.PREMIUM_ACTIVE || it == AccessMessageType.TRIAL_ACTIVE) subscribedReminder = it
            snackbar.showSnackbar(accessMessageText(context, it))
        }
    }

    subscribedReminder?.let { type ->
        AlertDialog(
            onDismissRequest = { subscribedReminder = null },
            title = { Text(stringResource(R.string.premium_reminder_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.premium_reminder_uninstall))
                    if (type == AccessMessageType.TRIAL_ACTIVE) Text(stringResource(R.string.premium_reminder_trial))
                }
            },
            confirmButton = {
                TextButton(onClick = { subscribedReminder = null }) { Text(stringResource(R.string.entitlement_understood)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    subscribedReminder = null
                    openUrl(context, viewModel.manageUrl())
                }) { Text(stringResource(R.string.premium_manage)) }
            }
        )
    }

    val yearly = products[GameConfig.BASE_PLAN_YEARLY]
    val monthly = products[GameConfig.BASE_PLAN_MONTHLY]
    val noAds = products[GameConfig.PRODUCT_NO_ADS]
    // Quem tem Sem Anúncios assina com a oferta de desconto (ela tem prioridade sobre o teste grátis).
    val yearlyDiscount = if (ownsNoAds) yearly?.discountPriceText else null
    val trial = yearly?.trialAvailable == true && !everSubscribed && selected == PremiumPlan.YEARLY && yearlyDiscount == null
    val subscribed = state == PremiumState.TRIAL || state == PremiumState.ACTIVE || state == PremiumState.GRACE_PERIOD ||
        state == PremiumState.CANCELED_ACTIVE || state == PremiumState.ON_HOLD

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.premium_title)) },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_round_arrow_back_24),
                            contentDescription = stringResource(R.string.premium_close)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatIllustration(LocalCatTheme.current.cat, Modifier.height(96.dp))

            if (subscribed) {
                ActiveCard(state, activePlan) { openUrl(context, viewModel.manageUrl()) }
            } else {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlanCard(
                        title = stringResource(R.string.premium_yearly),
                        priceLine = yearly?.priceText?.let { stringResource(R.string.premium_price_year, it) },
                        extraLine = yearly?.perMonthText?.let { stringResource(R.string.premium_per_month, it) },
                        badge = stringResource(R.string.premium_best_option),
                        trialBadge = if (yearly?.trialAvailable == true && !everSubscribed) {
                            stringResource(R.string.premium_trial_badge)
                        } else null,
                        discount = yearly.discountLine(ownsNoAds),
                        selected = selected == PremiumPlan.YEARLY,
                        onSelect = { selected = PremiumPlan.YEARLY }
                    )
                    PlanCard(
                        title = stringResource(R.string.premium_monthly),
                        priceLine = monthly?.priceText?.let { stringResource(R.string.premium_price_month, it) },
                        extraLine = null,
                        badge = null,
                        trialBadge = null,
                        discount = monthly.discountLine(ownsNoAds),
                        selected = selected == PremiumPlan.MONTHLY,
                        onSelect = { selected = PremiumPlan.MONTHLY }
                    )
                }

                val product = if (selected == PremiumPlan.YEARLY) yearly else monthly
                Button(
                    onClick = { activity?.let { viewModel.subscribe(it, selected) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = stringResource(if (trial) R.string.premium_cta_trial else R.string.premium_cta_subscribe),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (product != null) {
                    val discount = if (ownsNoAds) product.discountPriceText else null
                    val yearlySelected = selected == PremiumPlan.YEARLY
                    // Dever de informação (CDC arts. 6º, III, e 31): preço, quando começa a cobrança e renovação automática.
                    Text(
                        text = when {
                            trial -> {
                                val date = LocalDate.now().plusDays(GameConfig.YEARLY_TRIAL_DAYS.toLong())
                                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                                stringResource(R.string.premium_first_charge, product.priceText, date)
                            }
                            discount != null -> stringResource(
                                if (yearlySelected) R.string.premium_discount_billing_year
                                else R.string.premium_discount_billing_month,
                                discount, product.priceText
                            )
                            else -> {
                                val period = stringResource(
                                    if (yearlySelected) R.string.premium_price_year else R.string.premium_price_month,
                                    product.priceText
                                )
                                stringResource(R.string.premium_billing_info, period)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.premium_renewal_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            BenefitsCard()

            // Sem Anúncios: alternativa de compra única, sem os benefícios do Premium.
            NoAdsSection(noAds, ownsNoAds) { activity?.let { viewModel.buyNoAds(it) } }

            Text(
                text = stringResource(R.string.premium_transparency),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = { openUrl(context, viewModel.manageUrl()) }) {
                Text(stringResource(R.string.premium_manage))
            }
            TextButton(onClick = {
                viewModel.restore {
                    scope.launch { snackbar.showSnackbar(context.getString(R.string.premium_restore_done)) }
                }
            }) { Text(stringResource(R.string.premium_restore)) }
            TextButton(onClick = {
                openUrl(context, com.vandircavalheiro.sudokugatos.core.WITHDRAWAL_RIGHT_URL)
            }) { Text(stringResource(R.string.legal_withdrawal_right)) }
            TextButton(onClick = {
                openUrl(context, com.vandircavalheiro.sudokugatos.core.TERMS_OF_SERVICE_URL)
            }) { Text(stringResource(R.string.legal_terms_of_service)) }
            TextButton(onClick = {
                openUrl(context, com.vandircavalheiro.sudokugatos.core.PRIVACY_POLICY_URL)
            }) { Text(stringResource(R.string.legal_privacy_policy)) }
            TextButton(onClick = { navigator.popBackStack() }) { Text(stringResource(R.string.premium_close)) }
        }
    }
}

private fun AccessProduct?.discountLine(ownsNoAds: Boolean): String? =
    if (ownsNoAds) this?.discountPriceText else null

@Composable
private fun PlanCard(
    title: String,
    priceLine: String?,
    extraLine: String?,
    badge: String?,
    trialBadge: String?,
    discount: String?,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(selected = selected, onClick = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (badge != null) {
                    Text(
                        text = "⭐ $badge",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = priceLine ?: stringResource(R.string.gatil_price_unavailable),
                    style = MaterialTheme.typography.titleSmall
                )
                if (extraLine != null) {
                    Text(extraLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (trialBadge != null) {
                    Text(trialBadge, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                if (discount != null) {
                    Text(
                        stringResource(R.string.premium_discount_price, discount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveCard(state: PremiumState, plan: PremiumPlan?, onManage: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.premium_active_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (plan != null) {
                Text(stringResource(if (plan == PremiumPlan.YEARLY) R.string.premium_active_yearly else R.string.premium_active_monthly))
            }
            val note = when (state) {
                PremiumState.TRIAL -> R.string.premium_active_trial
                PremiumState.ON_HOLD -> R.string.premium_state_hold
                PremiumState.GRACE_PERIOD -> R.string.premium_state_grace
                PremiumState.CANCELED_ACTIVE -> R.string.premium_state_canceled
                else -> null
            }
            if (note != null) Text(stringResource(note), style = MaterialTheme.typography.bodyMedium)
            if (state == PremiumState.TRIAL) {
                Text(stringResource(R.string.premium_trial_info), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = onManage) { Text(stringResource(R.string.premium_manage)) }
        }
    }
}

@Composable
private fun BenefitsCard() {
    val items = listOf(
        R.string.premium_benefit_no_ads, R.string.premium_benefit_bonus, R.string.premium_benefit_epics,
        R.string.premium_benefit_golden, R.string.premium_benefit_stats, R.string.premium_benefit_crown,
        R.string.premium_benefit_content
    )
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.premium_benefits_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            items.forEach { Text("🐾  " + stringResource(it), style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun NoAdsSection(product: AccessProduct?, owned: Boolean, onBuy: () -> Unit) {
    HorizontalDivider()
    Text(stringResource(R.string.premium_or_only), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (owned) {
        Text("🚫 " + stringResource(R.string.premium_no_ads_owned), fontWeight = FontWeight.Bold)
        Text(
            stringResource(R.string.premium_no_ads_owned_info),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    } else {
        OutlinedButton(onClick = onBuy, modifier = Modifier.fillMaxWidth()) {
            Text("🚫 " + stringResource(R.string.premium_no_ads_title) + " — " +
                (product?.priceText?.let { stringResource(R.string.premium_no_ads_price, it) }
                    ?: stringResource(R.string.gatil_price_unavailable)))
        }
    }
    Spacer(Modifier.size(2.dp))
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

fun accessMessageText(context: Context, type: AccessMessageType): String = context.getString(
    when (type) {
        AccessMessageType.PENDING -> R.string.purchase_pending
        AccessMessageType.CANCELED -> R.string.purchase_canceled
        AccessMessageType.FAILED -> R.string.purchase_failed
        AccessMessageType.STORE_UNAVAILABLE -> R.string.purchase_store_unavailable
        AccessMessageType.NO_ADS_ACTIVE -> R.string.premium_msg_noads
        AccessMessageType.PREMIUM_ACTIVE -> R.string.premium_msg_premium
        AccessMessageType.TRIAL_ACTIVE -> R.string.premium_msg_trial
        AccessMessageType.STARTER_PACK_ACTIVE -> R.string.starter_msg_active
    }
)
