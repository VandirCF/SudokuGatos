package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow

data class ProductInfo(val productId: String, val priceText: String)

data class PurchaseInfo(val token: String, val productId: String, val pending: Boolean)

sealed interface PurchaseEvent {
    data class Purchased(val purchase: PurchaseInfo) : PurchaseEvent
    data class Pending(val purchase: PurchaseInfo) : PurchaseEvent
    data object Canceled : PurchaseEvent
    data class Failed(val message: String) : PurchaseEvent

    /** Compra anulada/reembolsada. */
    data class Refunded(val token: String, val productId: String) : PurchaseEvent
}

/** Camada fina sobre o Google Play Billing, para o resto do app (e os testes) não depender do SDK. */
interface BillingProvider {
    val events: Flow<PurchaseEvent>

    /** Produtos disponíveis com o preço localizado; vazio se a loja não estiver disponível. */
    suspend fun products(ids: List<String>): List<ProductInfo>

    /** Abre o fluxo de compra; o resultado chega em [events]. */
    suspend fun launchPurchase(activity: Activity, productId: String)

    /** Compras pagas e ainda não consumidas (inclui as pendentes, marcadas como tal). */
    suspend fun unconsumedPurchases(): List<PurchaseInfo>

    /** Consome o produto para que possa ser comprado de novo. */
    suspend fun consume(token: String): Boolean
}
