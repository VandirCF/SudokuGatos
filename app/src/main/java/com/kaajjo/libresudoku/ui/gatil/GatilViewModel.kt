package com.kaajjo.libresudoku.ui.gatil

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaajjo.libresudoku.analytics.Analytics
import com.kaajjo.libresudoku.analytics.AnalyticsEvent
import com.kaajjo.libresudoku.billing.EntitlementManager
import com.kaajjo.libresudoku.billing.GoldenPack
import com.kaajjo.libresudoku.billing.PurchaseManager
import com.kaajjo.libresudoku.economy.Currency
import com.kaajjo.libresudoku.economy.EconomyManager
import com.kaajjo.libresudoku.economy.RewardManager
import com.kaajjo.libresudoku.ui.theme.cats.ThemeManager
import com.kaajjo.libresudoku.ui.theme.cats.ThemePurchaseResult
import com.kaajjo.libresudoku.ui.theme.cats.ThemeStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface GatilEvent {
    data class Adopted(val themeId: String) : GatilEvent
    data class Insufficient(val themeId: String, val currency: Currency, val missing: Int) : GatilEvent
}

@HiltViewModel
class GatilViewModel @Inject constructor(
    private val themeManager: ThemeManager,
    private val themeStore: ThemeStore,
    private val purchaseManager: PurchaseManager,
    private val rewardManager: RewardManager,
    entitlement: EntitlementManager,
    economy: EconomyManager
) : ViewModel() {
    val activeTheme = themeManager.activeTheme
    val ownedIds = themeManager.ownedIds
    val provisionalIds = themeManager.provisionalIds
    val premiumState = entitlement.premiumState
    val sachets = economy.balanceFlow(Currency.SACHET)
    val goldenSachets = economy.balanceFlow(Currency.GOLDEN)
    val products = purchaseManager.products
    val purchaseMessages = purchaseManager.messages

    private val _events = MutableSharedFlow<GatilEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<GatilEvent> = _events.asSharedFlow()

    fun adoptedProgress(owned: Set<String>) = themeStore.adoptedProgress(owned)

    fun currencyFor(themeId: String) =
        com.kaajjo.libresudoku.ui.theme.cats.ThemeCatalog.find(themeId)?.let(themeStore::currencyFor)

    fun select(id: String) {
        Analytics.track(AnalyticsEvent.THEME_SELECTED, "theme" to id)
        viewModelScope.launch { themeManager.select(id) }
    }

    fun previewed(id: String) {
        Analytics.track(AnalyticsEvent.THEME_PREVIEWED, "theme" to id)
    }

    fun purchaseTheme(id: String) {
        viewModelScope.launch {
            when (val result = themeStore.purchase(id)) {
                ThemePurchaseResult.Success -> _events.tryEmit(GatilEvent.Adopted(id))
                is ThemePurchaseResult.Insufficient ->
                    _events.tryEmit(GatilEvent.Insufficient(id, result.currency, result.missing))
                ThemePurchaseResult.AlreadyOwned, ThemePurchaseResult.NotPurchasable -> Unit
            }
        }
    }

    fun buyPack(activity: Activity, pack: GoldenPack) = purchaseManager.buy(activity, pack)

    fun refreshProducts() {
        viewModelScope.launch { purchaseManager.refreshProducts() }
    }

    /** Anúncio recompensado concluído: pequena quantia de Sachês (B8.2). */
    fun storeRewardEarned() {
        viewModelScope.launch { rewardManager.grantStoreSachets() }
    }
}
