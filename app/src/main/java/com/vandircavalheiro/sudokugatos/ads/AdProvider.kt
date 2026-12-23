package com.vandircavalheiro.sudokugatos.ads

import android.app.Activity
import android.content.Context

/** Camada fina sobre o SDK de anúncios, para a lógica do [AdManager] poder ser testada sem o SDK. */
interface AdProvider {
    /**
     * Configura o público antes de [initialize]: anúncios sempre com classificação livre e, para menores de
     * 13 anos, tratados como direcionados a crianças (sem personalização).
     */
    fun configureAudience(childDirected: Boolean) {}

    fun initialize(context: Context, onDone: () -> Unit)

    val interstitialReady: Boolean
    fun loadInterstitial(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit)

    /** Consome o interstitial carregado; `onClosed(true)` se foi exibido e fechado, `false` se falhou ao exibir. */
    fun showInterstitial(activity: Activity, onClosed: (shown: Boolean) -> Unit)

    val rewardedReady: Boolean
    fun loadRewarded(context: Context, onLoaded: () -> Unit, onFailed: (String) -> Unit)

    /**
     * `onEarned` dispara só quando o jogador cumpriu o anúncio; `onClosed(shown)` ao fechar ou falhar.
     */
    fun showRewarded(activity: Activity, onEarned: () -> Unit, onClosed: (shown: Boolean) -> Unit)
}
