package com.vandircavalheiro.sudokugatos.billing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Mensagem única ao jogador após o fim do teste, reembolso ou expiração (B7.3 a B7.5). */
enum class EntitlementMessageKind { TRIAL_ENDED, REFUNDED, EXPIRED }

data class EntitlementMessage(
    val kind: EntitlementMessageKind,
    /** Ids dos temas que voltaram para o Gatil (só o que realmente mudou). */
    val removedThemeIds: List<String> = emptyList(),
    val removedGolden: Int = 0,
    val removedSachets: Int = 0,
    /** Com Sem Anúncios a mensagem de expiração não cita anúncios. */
    val hasNoAds: Boolean = false
)

/**
 * Única fonte de verdade sobre direitos de compra (B3/B4): `adsRemoved = ownsNoAds || isPremiumActive`.
 * Nenhuma tela consulta o billing diretamente. Quem calcula e publica o estado a partir da loja é o
 * [AccessManager]; aqui ficam apenas os fluxos observáveis.
 */
@Singleton
class EntitlementManager @Inject constructor() {
    private val _ownsNoAds = MutableStateFlow(false)
    val ownsNoAds: StateFlow<Boolean> = _ownsNoAds.asStateFlow()

    private val _premiumState = MutableStateFlow(PremiumState.NEVER_SUBSCRIBED)
    val premiumState: StateFlow<PremiumState> = _premiumState.asStateFlow()

    private val _isPremiumActive = MutableStateFlow(false)
    val isPremiumActive: StateFlow<Boolean> = _isPremiumActive.asStateFlow()

    private val _adsRemoved = MutableStateFlow(false)
    val adsRemoved: StateFlow<Boolean> = _adsRemoved.asStateFlow()

    /** Verdadeiro enquanto os ganhos de origem Premium ainda são provisórios (antes do 1º ciclo pago). */
    private val _premiumProvisional = MutableStateFlow(false)
    val premiumProvisional: StateFlow<Boolean> = _premiumProvisional.asStateFlow()

    private val _premiumToken = MutableStateFlow<String?>(null)
    val premiumToken: StateFlow<String?> = _premiumToken.asStateFlow()

    private val _premiumPlan = MutableStateFlow<PremiumPlan?>(null)
    val premiumPlan: StateFlow<PremiumPlan?> = _premiumPlan.asStateFlow()

    private val _pendingMessage = MutableStateFlow<EntitlementMessage?>(null)
    val pendingMessage: StateFlow<EntitlementMessage?> = _pendingMessage.asStateFlow()

    /** Comprou o Starter Pack (oferta única: some depois de comprado). */
    private val _ownsStarterPack = MutableStateFlow(false)
    val ownsStarterPack: StateFlow<Boolean> = _ownsStarterPack.asStateFlow()

    /** Já houve alguma assinatura (para esconder o teste grátis e mostrar "renovar"). */
    private val _everSubscribed = MutableStateFlow(false)
    val everSubscribed: StateFlow<Boolean> = _everSubscribed.asStateFlow()

    /** Publica o estado calculado pelo [AccessManager]. */
    internal fun publish(
        ownsNoAds: Boolean,
        state: PremiumState,
        provisional: Boolean,
        token: String?,
        plan: PremiumPlan?,
        everSubscribed: Boolean,
        starterPack: Boolean = false
    ) {
        _ownsStarterPack.value = starterPack
        _ownsNoAds.value = ownsNoAds
        _premiumState.value = state
        _isPremiumActive.value = state.benefitsActive
        _premiumProvisional.value = state.benefitsActive && provisional
        _premiumToken.value = token
        _premiumPlan.value = plan
        _everSubscribed.value = everSubscribed
        recompute()
    }

    internal fun setPendingMessage(message: EntitlementMessage?) {
        _pendingMessage.value = message
    }

    /** Somente para o menu de debug: simula Sem Anúncios ligado/desligado. */
    fun debugSetOwnsNoAds(value: Boolean) {
        _ownsNoAds.value = value
        recompute()
    }

    private fun recompute() {
        _adsRemoved.value = _ownsNoAds.value || _isPremiumActive.value
    }
}
