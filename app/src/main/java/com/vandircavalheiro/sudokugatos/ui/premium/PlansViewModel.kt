package com.vandircavalheiro.sudokugatos.ui.premium

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.billing.AccessManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.billing.PremiumPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlansViewModel @Inject constructor(
    private val access: AccessManager,
    entitlement: EntitlementManager
) : ViewModel() {
    val products = access.products
    val messages = access.messages
    val premiumState = entitlement.premiumState
    val premiumPlan = entitlement.premiumPlan
    val ownsNoAds = entitlement.ownsNoAds
    val everSubscribed = entitlement.everSubscribed

    fun load() {
        Analytics.track(AnalyticsEvent.PREMIUM_OFFER_VIEWED)
        Analytics.track(AnalyticsEvent.NO_ADS_VIEWED)
        viewModelScope.launch { access.refreshProducts() }
    }

    fun subscribe(activity: Activity, plan: PremiumPlan) = access.subscribe(activity, plan)
    fun buyNoAds(activity: Activity) = access.buyNoAds(activity)

    /** "Restaurar compras": consulta a loja de novo e aplica o que encontrar. */
    fun restore(onDone: () -> Unit) {
        viewModelScope.launch {
            access.refresh()
            onDone()
        }
    }

    fun manageUrl() = access.manageSubscriptionUrl()
}
