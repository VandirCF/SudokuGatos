package com.kaajjo.libresudoku.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Única fonte de verdade sobre direitos de compra (B3/B4): `adsRemoved = ownsNoAds || isPremiumActive`.
 * Nenhuma tela consulta o billing diretamente. Na Fase 3 ainda não há compras, então tudo é `false`;
 * a Fase 5 liga o Google Play Billing a esta classe sem mudar quem a consome.
 */
@Singleton
class EntitlementManager @Inject constructor() {
    private val _ownsNoAds = MutableStateFlow(false)
    val ownsNoAds: StateFlow<Boolean> = _ownsNoAds.asStateFlow()

    private val _isPremiumActive = MutableStateFlow(false)
    val isPremiumActive: StateFlow<Boolean> = _isPremiumActive.asStateFlow()

    private val _adsRemoved = MutableStateFlow(false)
    val adsRemoved: StateFlow<Boolean> = _adsRemoved.asStateFlow()

    /** Somente para o menu de debug: simula Sem Anúncios ligado/desligado. */
    fun debugSetOwnsNoAds(value: Boolean) {
        _ownsNoAds.value = value
        recompute()
    }

    private fun recompute() {
        _adsRemoved.value = _ownsNoAds.value || _isPremiumActive.value
    }
}
