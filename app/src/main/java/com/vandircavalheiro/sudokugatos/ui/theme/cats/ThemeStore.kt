package com.vandircavalheiro.sudokugatos.ui.theme.cats

import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.economy.SpendResult
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ThemePurchaseResult {
    data object Success : ThemePurchaseResult
    data class Insufficient(val currency: Currency, val missing: Int) : ThemePurchaseResult
    data object AlreadyOwned : ThemePurchaseResult

    /** Premium, coleção (Pretinho) e temas gratuitos não se compram com moedas. */
    data object NotPurchasable : ThemePurchaseResult
}

/**
 * Compra de temas no Gatil: Gateiro só com Sachês, Gateiro Especial só com Sachês Dourados; os
 * demais não são vendáveis. O gasto usa uma chave por tema, então repetir a compra (ou o app fechar
 * entre cobrar e liberar) nunca cobra duas vezes: [reconcile] libera o tema já pago.
 */
@Singleton
class ThemeStore @Inject constructor(
    private val economy: EconomyManager,
    private val themeManager: ThemeManager,
    private val adGuard: AdGuard
) {
    fun currencyFor(theme: ThemeDefinition): Currency? = when (theme.unlock) {
        ThemeUnlock.SACHETS -> Currency.SACHET
        ThemeUnlock.GOLDEN_SACHETS -> Currency.GOLDEN
        else -> null
    }

    suspend fun purchase(themeId: String): ThemePurchaseResult {
        val theme = ThemeCatalog.find(themeId) ?: return ThemePurchaseResult.NotPurchasable
        val currency = currencyFor(theme) ?: return ThemePurchaseResult.NotPurchasable
        val price = theme.price ?: return ThemePurchaseResult.NotPurchasable
        if (themeId in themeManager.ownedIds.first()) return ThemePurchaseResult.AlreadyOwned

        return when (val result = economy.spend(currency, price, EconomySource.SPEND_THEME, purchaseKey(themeId))) {
            is SpendResult.Success -> {
                Analytics.track(AnalyticsEvent.THEME_UNLOCKED, "theme" to themeId, "currency" to currency.id)
                themeManager.unlock(themeId)
                adGuard.markPurchase()
                ThemePurchaseResult.Success
            }
            is SpendResult.Insufficient -> ThemePurchaseResult.Insufficient(currency, result.missing)
            SpendResult.Invalid -> ThemePurchaseResult.NotPurchasable
        }
    }

    /** Libera temas cujo gasto já foi registrado mas que não chegaram a ser liberados. */
    suspend fun reconcile() {
        val owned = themeManager.ownedIds.first()
        ThemeCatalog.all
            .filter { currencyFor(it) != null && it.id !in owned }
            .filter { economy.hasEntry(purchaseKey(it.id)) }
            .forEach { themeManager.unlock(it.id) }
    }

    /** Progresso do Pretinho: quantos dos 8 gatos já foram adotados. */
    fun adoptedProgress(owned: Set<String>): Pair<Int, Int> {
        val collectable = ThemeCatalog.collectable
        return collectable.count { it.id in owned } to collectable.size
    }

    /**
     * Somente para o menu de debug: apaga o registro das compras de tema (e devolve os Sachês gastos). Sem isso,
     * [reconcile] voltaria a liberar os temas já comprados na próxima abertura do app.
     */
    suspend fun resetPurchases() = economy.deleteByKeyPrefix(PURCHASE_PREFIX)

    private fun purchaseKey(themeId: String) = "$PURCHASE_PREFIX$themeId"

    private companion object {
        const val PURCHASE_PREFIX = "theme_purchase:"
    }
}
