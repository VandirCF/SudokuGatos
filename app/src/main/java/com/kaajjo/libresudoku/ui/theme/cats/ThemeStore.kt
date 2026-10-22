package com.kaajjo.libresudoku.ui.theme.cats

import com.kaajjo.libresudoku.ads.AdGuard
import com.kaajjo.libresudoku.analytics.Analytics
import com.kaajjo.libresudoku.analytics.AnalyticsEvent
import com.kaajjo.libresudoku.economy.Currency
import com.kaajjo.libresudoku.economy.EconomyManager
import com.kaajjo.libresudoku.economy.EconomySource
import com.kaajjo.libresudoku.economy.SpendResult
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

    private fun purchaseKey(themeId: String) = "theme_purchase:$themeId"
}
