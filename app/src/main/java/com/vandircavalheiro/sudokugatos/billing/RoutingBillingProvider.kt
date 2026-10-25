package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import com.vandircavalheiro.sudokugatos.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Escolhe o provedor: no debug começa no simulado (os produtos do Play ainda não existem); no
 * release usa sempre o Google Play Billing. O menu de debug pode alternar.
 */
@Singleton
class RoutingBillingProvider @Inject constructor(
    private val play: PlayBillingProvider,
    val simulated: SimulatedBillingProvider
) : BillingProvider {
    @Volatile
    var useSimulated: Boolean = BuildConfig.DEBUG
        set(value) {
            field = value && BuildConfig.DEBUG
        }

    private val active: BillingProvider get() = if (useSimulated) simulated else play

    override val events: Flow<PurchaseEvent> = merge(play.events, simulated.events)

    override suspend fun products(ids: List<String>) = active.products(ids)
    override suspend fun launchPurchase(activity: Activity, productId: String) =
        active.launchPurchase(activity, productId)

    override suspend fun unconsumedPurchases() = active.unconsumedPurchases()
    override suspend fun consume(token: String) = active.consume(token)
}
