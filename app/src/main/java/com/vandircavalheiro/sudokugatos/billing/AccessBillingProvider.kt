package com.vandircavalheiro.sudokugatos.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow

/** Camada fina sobre o Play Billing para Sem Anúncios (não consumível) e Premium (assinatura). */
interface AccessBillingProvider {
    val events: Flow<AccessEvent>

    /** Produtos com preço localizado, indexados por id (`no_ads`, base plans); vazio se a loja estiver indisponível. */
    suspend fun products(): Map<String, AccessProduct>

    suspend fun launchNoAds(activity: Activity)

    /** Abre a compra do Starter Pack (produto in-app único). */
    suspend fun launchStarterPack(activity: Activity)

    /** [useNoAdsDiscount]: usa a oferta de desenvolvedor para quem já tem Sem Anúncios. */
    suspend fun launchSubscription(activity: Activity, plan: PremiumPlan, useNoAdsDiscount: Boolean)

    /** Estado atual das compras (também usado para restaurar compras). */
    suspend fun snapshot(): AccessSnapshot

    /** Confirma (acknowledge) a compra ou assinatura dentro do prazo. */
    suspend fun acknowledge(token: String): Boolean

    /** Endereço para gerenciar/cancelar a assinatura na Google Play. */
    fun manageSubscriptionUrl(): String
}
