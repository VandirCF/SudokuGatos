package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Modo de teste do Gatil: simula a loja (sucesso, pendente, cancelada, erro, reembolso e falha ao
 * consumir) sem depender dos produtos na Play Console. Usado nos builds de debug e nos testes.
 */
@Singleton
class SimulatedBillingProvider @Inject constructor() : BillingProvider {
    enum class Outcome { SUCCESS, PENDING, CANCELED, ERROR }

    private val _events = MutableSharedFlow<PurchaseEvent>(extraBufferCapacity = 16)
    override val events: Flow<PurchaseEvent> = _events

    @Volatile
    var nextOutcome: Outcome = Outcome.SUCCESS

    /** Quando verdadeiro, o consumo falha (a compra fica pendente de consumo até a recuperação). */
    @Volatile
    var failConsume: Boolean = false

    private val unconsumed = mutableListOf<PurchaseInfo>()
    private val history = mutableListOf<PurchaseInfo>()
    private var counter = 0

    override suspend fun products(ids: List<String>): List<ProductInfo> =
        GoldenPacks.all.filter { it.productId in ids }.map { ProductInfo(it.productId, it.fallbackPrice) }

    override suspend fun launchPurchase(activity: Activity, productId: String) {
        launchSimulated(productId)
    }

    /** Variante sem Activity, usada pelos testes. */
    fun launchSimulated(productId: String) {
        when (nextOutcome) {
            Outcome.SUCCESS -> {
                val purchase = PurchaseInfo("sim-${++counter}", productId, pending = false)
                unconsumed += purchase
                history += purchase
                _events.tryEmit(PurchaseEvent.Purchased(purchase))
            }
            Outcome.PENDING -> {
                val purchase = PurchaseInfo("sim-${++counter}", productId, pending = true)
                unconsumed += purchase
                _events.tryEmit(PurchaseEvent.Pending(purchase))
            }
            Outcome.CANCELED -> _events.tryEmit(PurchaseEvent.Canceled)
            Outcome.ERROR -> _events.tryEmit(PurchaseEvent.Failed("simulated error"))
        }
    }

    /** Aprova as compras pendentes, como acontece quando o pagamento é confirmado depois. */
    fun completePending() {
        val approved = unconsumed.filter { it.pending }.map { it.copy(pending = false) }
        approved.forEach { purchase ->
            unconsumed.removeAll { it.token == purchase.token }
            unconsumed += purchase
            history += purchase
            _events.tryEmit(PurchaseEvent.Purchased(purchase))
        }
    }

    /** Simula o reembolso da última compra concluída. */
    fun refundLast(): Boolean {
        val purchase = history.lastOrNull() ?: return false
        _events.tryEmit(PurchaseEvent.Refunded(purchase.token, purchase.productId))
        return true
    }

    override suspend fun unconsumedPurchases(): List<PurchaseInfo> = unconsumed.toList()

    override suspend fun consume(token: String): Boolean {
        if (failConsume) return false
        return unconsumed.removeAll { it.token == token }
    }

    fun reset() {
        unconsumed.clear()
        history.clear()
        nextOutcome = Outcome.SUCCESS
        failConsume = false
    }
}
