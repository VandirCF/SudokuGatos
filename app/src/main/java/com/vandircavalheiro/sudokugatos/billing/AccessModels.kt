package com.vandircavalheiro.sudokugatos.billing

import com.vandircavalheiro.sudokugatos.config.GameConfig

enum class PremiumPlan(val basePlanId: String, val goldenBonus: Int, val periodDays: Int) {
    MONTHLY(GameConfig.BASE_PLAN_MONTHLY, GameConfig.PREMIUM_MONTHLY_GOLDEN_BONUS, 30),
    YEARLY(GameConfig.BASE_PLAN_YEARLY, GameConfig.PREMIUM_YEARLY_GOLDEN_BONUS, 365);

    companion object {
        fun fromBasePlan(id: String?) = entries.firstOrNull { it.basePlanId == id } ?: MONTHLY
    }
}

/** Estados do Premium para o jogador (B4). */
enum class PremiumState {
    NEVER_SUBSCRIBED,
    TRIAL,
    ACTIVE,
    GRACE_PERIOD,
    ON_HOLD,
    CANCELED_ACTIVE,
    EXPIRED,
    TRIAL_ENDED_UNPAID,
    REFUNDED;

    /** Estados em que os benefícios ativos valem (sem interstitials, +25%, selo...). */
    val benefitsActive: Boolean get() = this == TRIAL || this == ACTIVE || this == GRACE_PERIOD || this == CANCELED_ACTIVE
}

/** Situação da assinatura informada pela loja. */
enum class StoreSubState { ACTIVE, GRACE_PERIOD, ON_HOLD, CANCELED_ACTIVE, ENDED }

/**
 * Retrato da assinatura na loja. Sem servidor, parte dos campos é inferida no aparelho (ver
 * PROGRESSO.md, limitações): o provedor simulado informa tudo com precisão.
 *
 * - [cycleCount]: ciclos iniciados (o 1º começa na assinatura, inclusive durante o teste grátis).
 * - [firstChargeMillis]: quando a 1ª cobrança real foi confirmada; nulo durante o teste e se nunca cobrou.
 * - [refundedCycles]: ciclos (1-based) reembolsados.
 */
data class SubscriptionSnapshot(
    val token: String,
    val plan: PremiumPlan,
    val state: StoreSubState,
    val startMillis: Long,
    val inTrial: Boolean,
    val trialEndMillis: Long?,
    val firstChargeMillis: Long?,
    val cycleCount: Int,
    val refundedCycles: Set<Int> = emptySet(),
    val cycleStartMillis: List<Long> = emptyList()
) {
    val firstChargeRefunded: Boolean get() = 1 in refundedCycles && firstChargeMillis != null
}

/** Compra única "Sem Anúncios". */
data class NoAdsSnapshot(val token: String, val acknowledged: Boolean)

data class AccessSnapshot(
    val noAds: NoAdsSnapshot?,
    val subscription: SubscriptionSnapshot?,
    val storeAvailable: Boolean = true,
    /** Starter Pack comprado (produto único, uma vez por conta). */
    val starterPack: NoAdsSnapshot? = null
)

/** Preço localizado de um produto de acesso; [trialAvailable] vale para o anual de quem nunca assinou. */
data class AccessProduct(
    val id: String,
    val priceText: String,
    val trialAvailable: Boolean = false,
    /** Preço do anual dividido por 12, já formatado (só no anual). */
    val perMonthText: String? = null,
    /** Preço com desconto para quem tem Sem Anúncios, quando a oferta existe. */
    val discountPriceText: String? = null
)

sealed interface AccessEvent {
    /** Algo mudou na loja (compra, renovação, reembolso...): reconsultar o retrato. */
    data object Changed : AccessEvent
    data object Pending : AccessEvent
    data object Canceled : AccessEvent
    data class Failed(val message: String) : AccessEvent
}
