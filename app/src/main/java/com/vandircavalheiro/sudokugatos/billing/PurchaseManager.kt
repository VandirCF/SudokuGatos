package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EarnResult
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class PurchaseMessageType { COMPLETED, PENDING, CANCELED, FAILED, REFUNDED, STORE_UNAVAILABLE }

/** Mensagem para o jogador sobre uma compra (tom neutro, sem acusações; B7). */
data class PurchaseMessage(val type: PurchaseMessageType, val amount: Int = 0)

/**
 * Compras de Sachês Dourados (consumíveis). Regras: a compra paga é creditada **uma única vez**
 * (chave = token da compra) e só depois consumida; se o consumo falhar ou o app fechar no meio,
 * a recuperação ao abrir o app credita de novo sem duplicar e consome. Compra pendente não credita
 * até ser aprovada. Reembolso devolve no máximo o saldo existente (sem saldo negativo ou dívida).
 * Nenhuma compra concede patinhas ou figurinhas.
 */
@Singleton
class PurchaseManager(
    private val provider: BillingProvider,
    private val economy: EconomyManager,
    private val adGuard: AdGuard,
    private val scope: CoroutineScope
) {
    @Inject
    constructor(
        provider: BillingProvider,
        economy: EconomyManager,
        adGuard: AdGuard
    ) : this(provider, economy, adGuard, CoroutineScope(SupervisorJob() + Dispatchers.Main))

    private val _products = MutableStateFlow<Map<String, ProductInfo>>(emptyMap())
    val products: StateFlow<Map<String, ProductInfo>> = _products.asStateFlow()

    private val _messages = MutableSharedFlow<PurchaseMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<PurchaseMessage> = _messages.asSharedFlow()

    private var started = false

    /** Escuta os eventos da loja, carrega os preços e recupera compras que ficaram no meio. */
    fun start() {
        if (started) return
        started = true
        scope.launch { provider.events.collect { handle(it) } }
        scope.launch {
            refreshProducts()
            recoverPurchases()
        }
    }

    suspend fun refreshProducts() {
        _products.value = provider.products(GoldenPacks.all.map { it.productId }).associateBy { it.productId }
    }

    fun buy(activity: Activity, pack: GoldenPack) {
        scope.launch {
            if (_products.value[pack.productId] == null) refreshProducts()
            if (_products.value[pack.productId] == null) {
                _messages.tryEmit(PurchaseMessage(PurchaseMessageType.STORE_UNAVAILABLE))
                return@launch
            }
            provider.launchPurchase(activity, pack.productId)
        }
    }

    /** Credita e consome compras pagas que ainda não foram consumidas (ex.: o app fechou no meio). */
    suspend fun recoverPurchases() {
        provider.unconsumedPurchases().filter { !it.pending }.forEach { credit(it) }
    }

    private suspend fun handle(event: PurchaseEvent) {
        when (event) {
            is PurchaseEvent.Purchased -> credit(event.purchase)
            is PurchaseEvent.Pending -> _messages.tryEmit(PurchaseMessage(PurchaseMessageType.PENDING))
            PurchaseEvent.Canceled -> _messages.tryEmit(PurchaseMessage(PurchaseMessageType.CANCELED))
            is PurchaseEvent.Failed -> _messages.tryEmit(PurchaseMessage(PurchaseMessageType.FAILED))
            is PurchaseEvent.Refunded -> {
                val pack = GoldenPacks.find(event.productId) ?: return
                val debited = economy.revokeUpTo(Currency.GOLDEN, pack.goldenAmount, "golden_refund:${event.token}")
                _messages.tryEmit(PurchaseMessage(PurchaseMessageType.REFUNDED, debited))
            }
        }
    }

    private suspend fun credit(purchase: PurchaseInfo) {
        val pack = GoldenPacks.find(purchase.productId) ?: return
        val result = economy.earn(
            Currency.GOLDEN, pack.goldenAmount, EconomySource.GOLDEN_PURCHASE,
            relatedPurchaseToken = purchase.token, idempotencyKey = "golden_purchase:${purchase.token}"
        )
        provider.consume(purchase.token)
        adGuard.markPurchase()
        if (result is EarnResult.Granted) {
            _messages.tryEmit(PurchaseMessage(PurchaseMessageType.COMPLETED, pack.goldenAmount))
        }
    }
}
