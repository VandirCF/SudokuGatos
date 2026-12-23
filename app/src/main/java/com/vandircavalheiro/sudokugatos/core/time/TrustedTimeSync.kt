package com.vandircavalheiro.sudokugatos.core.time

import android.os.SystemClock
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/** Busca a hora atual em uma fonte externa; nulo quando não há rede ou a resposta não serve. */
fun interface TrustedTimeSource {
    suspend fun fetchEpochMillis(): Long?
}

/**
 * Hora de rede sem servidor próprio: lê o cabeçalho `Date` de uma resposta https do Google.
 * A requisição não leva nenhum dado do jogador. A precisão é de segundos, suficiente para decidir o dia.
 */
class HttpDateTimeSource @Inject constructor() : TrustedTimeSource {
    override suspend fun fetchEpochMillis(): Long? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "HEAD"
                connection.connectTimeout = TIMEOUT_MILLIS
                connection.readTimeout = TIMEOUT_MILLIS
                connection.useCaches = false
                connection.instanceFollowRedirects = false
                val started = SystemClock.elapsedRealtime()
                connection.responseCode
                val roundTrip = SystemClock.elapsedRealtime() - started
                // 0 quando o cabeçalho não veio; metade da ida e volta aproxima o instante da resposta
                connection.date.takeIf { it > 0 }?.plus(roundTrip / 2)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private companion object {
        const val ENDPOINT = "https://www.google.com/generate_204"
        const val TIMEOUT_MILLIS = 4_000
    }
}

/**
 * Corrige a âncora do [TimeGuard] com hora de rede. Cobre o caso que o relógio monotônico não
 * enxerga: mudar a data do aparelho com o app fechado. Sem rede nada muda e vale o relógio local.
 */
@Singleton
class TrustedTimeSync(
    private val timeGuard: TimeGuard,
    private val source: TrustedTimeSource,
    private val elapsedMillis: () -> Long,
) {
    @Inject
    constructor(timeGuard: TimeGuard, source: HttpDateTimeSource) :
        this(timeGuard, source, { SystemClock.elapsedRealtime() })

    private val mutex = Mutex()
    private var lastSyncElapsed: Long? = null

    /** Verdadeiro quando a âncora foi corrigida nesta chamada. Repetições dentro de [MIN_INTERVAL_MILLIS] são ignoradas. */
    suspend fun sync(): Boolean = mutex.withLock {
        val last = lastSyncElapsed
        if (last != null && elapsedMillis() - last < MIN_INTERVAL_MILLIS) return@withLock false
        val trusted = source.fetchEpochMillis() ?: return@withLock false
        if (trusted < MIN_PLAUSIBLE_EPOCH_MILLIS) return@withLock false

        val before = timeGuard.nowMillis() - timeGuard.debugOffsetDays * TimeGuard.DAY_MILLIS
        val correction = trusted - before
        timeGuard.anchorTo(trusted)
        lastSyncElapsed = elapsedMillis()
        if (abs(correction) > TimeGuard.DEFAULT_TOLERANCE_MILLIS) {
            Analytics.track(AnalyticsEvent.SUSPICIOUS_DATE_CHANGE, "source" to "network")
        }
        true
    }

    companion object {
        const val MIN_INTERVAL_MILLIS = 10 * 60_000L

        /** 1º de janeiro de 2026 (UTC): respostas anteriores a isso são descartadas como inválidas. */
        const val MIN_PLAUSIBLE_EPOCH_MILLIS = 1_767_225_600_000L
    }
}
