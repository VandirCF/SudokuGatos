package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import javax.inject.Inject
import javax.inject.Singleton

/** Mesma regra do [RoutingBillingProvider]: simulado no debug (até alternar), Play no release. */
@Singleton
class RoutingAccessProvider @Inject constructor(
    private val play: PlayAccessProvider,
    val simulated: SimulatedAccessProvider,
    private val mode: RoutingBillingProvider
) : AccessBillingProvider {
    private val active: AccessBillingProvider get() = if (mode.useSimulated) simulated else play

    override val events: Flow<AccessEvent> = merge(play.events, simulated.events)

    override suspend fun products() = active.products()
    override suspend fun launchNoAds(activity: Activity) = active.launchNoAds(activity)
    override suspend fun launchStarterPack(activity: Activity) = active.launchStarterPack(activity)
    override suspend fun launchSubscription(activity: Activity, plan: PremiumPlan, useNoAdsDiscount: Boolean) =
        active.launchSubscription(activity, plan, useNoAdsDiscount)

    override suspend fun snapshot() = active.snapshot()
    override suspend fun acknowledge(token: String) = active.acknowledge(token)
    override fun manageSubscriptionUrl() = active.manageSubscriptionUrl()
}
