package com.vandircavalheiro.sudokugatos.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bloqueios do interstitial (B8.1). Telas de cerimônia de revelação (figurinha, tema, Pretinho) e o
 * Álbum chamam [ProtectedFromAds]; revelações, compras e rewarded registram o momento para que um
 * interstitial não apareça logo depois.
 */
@Singleton
class AdGuard @Inject constructor(private val timeGuard: TimeGuard) {
    private val protectedCount = AtomicInteger(0)

    @Volatile
    var lastBlockingEventMillis: Long? = null
        private set

    val protectedScreens: Int get() = protectedCount.get()

    fun enterProtectedScreen() {
        protectedCount.incrementAndGet()
    }

    fun exitProtectedScreen() {
        protectedCount.updateAndGet { (it - 1).coerceAtLeast(0) }
        markBlockingEvent()
    }

    /** Revelação de figurinha, tema ou Pretinho concluída. */
    fun markReveal() = markBlockingEvent()

    /** Compra concluída. */
    fun markPurchase() = markBlockingEvent()

    /** Anúncio recompensado exibido. */
    fun markRewardedWatched() = markBlockingEvent()

    private fun markBlockingEvent() {
        lastBlockingEventMillis = timeGuard.nowMillis()
    }

    /** Somente debug. */
    fun debugReset() {
        protectedCount.set(0)
        lastBlockingEventMillis = null
    }
}

val LocalAdGuard = staticCompositionLocalOf<AdGuard?> { null }

/** Marca a tela como protegida enquanto estiver na composição (cerimônias, Álbum). */
@Composable
fun ProtectedFromAds(guard: AdGuard?) {
    DisposableEffect(guard) {
        guard?.enterProtectedScreen()
        onDispose { guard?.exitProtectedScreen() }
    }
}
