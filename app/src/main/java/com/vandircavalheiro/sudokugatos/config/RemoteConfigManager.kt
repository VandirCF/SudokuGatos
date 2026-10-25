package com.vandircavalheiro.sudokugatos.config

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vandircavalheiro.sudokugatos.BuildConfig
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Origem da configuração remota: devolve o JSON de [RemoteSettings] ou nulo se não houver. O app
 * traz uma fonte HTTP simples; o Firebase Remote Config (ou outro serviço) entra implementando esta
 * mesma interface, sem mexer no resto (ver COLECAO_2_GUIA.md).
 */
fun interface RemoteConfigSource {
    suspend fun fetch(): String?
}

/** Baixa o JSON de um endereço https definido em `BuildConfig.REMOTE_CONFIG_URL` (vazio = desligado). */
@Singleton
class HttpRemoteConfigSource @Inject constructor() : RemoteConfigSource {
    override suspend fun fetch(): String? {
        val address = BuildConfig.REMOTE_CONFIG_URL.takeIf { it.startsWith("https://") } ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                try {
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                    val bytes = connection.inputStream.use { it.readNBytes(MAX_BYTES + 1) }
                    if (bytes.size > MAX_BYTES) null else bytes.toString(Charsets.UTF_8)
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 8_000
        const val MAX_BYTES = 256 * 1024
    }
}

@Singleton
class RemoteConfigStore @Inject constructor(@ApplicationContext context: Context) {
    private val Context.remoteConfigStore: DataStore<Preferences> by preferencesDataStore(name = "remote_config")
    private val dataStore = context.remoteConfigStore
    private val rawKey = stringPreferencesKey("raw_json")
    private val fetchedKey = longPreferencesKey("fetched_at")

    suspend fun raw(): String? = dataStore.data.first()[rawKey]
    suspend fun fetchedAt(): Long = dataStore.data.first()[fetchedKey] ?: 0L

    suspend fun save(raw: String, fetchedAt: Long) {
        dataStore.edit {
            it[rawKey] = raw
            it[fetchedKey] = fetchedAt
        }
    }

    suspend fun touch(fetchedAt: Long) {
        dataStore.edit { it[fetchedKey] = fetchedAt }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }
}

/**
 * Remote Config (7.2): carrega a última configuração válida guardada no aparelho, tenta buscar uma
 * nova de tempos em tempos e só aplica o que passa na validação. Sem fonte ou sem rede o app segue
 * com o que já tem (os valores locais do [GameConfig] como último recurso).
 */
@Singleton
class RemoteConfigManager(
    private val settings: GameSettings,
    private val store: RemoteConfigStore,
    private val source: RemoteConfigSource,
    private val timeGuard: TimeGuard,
    private val scope: CoroutineScope
) {
    @Inject
    constructor(
        settings: GameSettings,
        store: RemoteConfigStore,
        source: HttpRemoteConfigSource,
        timeGuard: TimeGuard
    ) : this(settings, store, source, timeGuard, CoroutineScope(SupervisorJob() + Dispatchers.Default))

    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            store.raw()?.let { apply(it, persist = false) }
            refreshIfStale()
        }
    }

    /** Busca uma configuração nova se a guardada tem mais de [STALE_MILLIS]. */
    suspend fun refreshIfStale() {
        if (timeGuard.nowMillis() - store.fetchedAt() < STALE_MILLIS) return
        refresh()
    }

    suspend fun refresh(): ConfigApplyResult? {
        val raw = source.fetch() ?: return null
        return apply(raw, persist = true)
    }

    /** Valida e aplica [raw]. Recusado = nada muda e a anterior continua valendo. */
    suspend fun apply(raw: String, persist: Boolean = true): ConfigApplyResult {
        val (parsed, error) = GameSettings.parse(raw)
        if (parsed == null) {
            Log.w(TAG, "config recusada: $error")
            Analytics.track(AnalyticsEvent.REMOTE_CONFIG_APPLIED, "result" to "rejected", "reason" to error)
            return ConfigApplyResult.Rejected(error ?: "invalida")
        }
        settings.apply(parsed)
        if (persist) store.save(raw, timeGuard.nowMillis())
        Analytics.track(AnalyticsEvent.REMOTE_CONFIG_APPLIED, "result" to "applied", "collections" to parsed.collections.size)
        return ConfigApplyResult.Applied
    }

    /** Somente debug: volta aos valores locais e apaga a configuração guardada. */
    suspend fun debugReset() {
        store.clear()
        settings.reset()
    }

    companion object {
        private const val TAG = "RemoteConfig"
        const val STALE_MILLIS = 12L * 60 * 60 * 1000

        /**
         * Coleção de teste usada no menu de debug: duas figurinhas de Nov e Dez/2027 reaproveitando
         * os desenhos da Coleção 1, para ver uma coleção nova no Álbum sem alterar código.
         */
        val DEBUG_TEST_COLLECTION_JSON = """
            {
              "collections": [{
                "id": "colecao_teste",
                "stickers": [
                  {"id": "2027-11",
                   "name": {"pt": "Teste de Novembro", "es": "Prueba de Noviembre", "en": "November Test"},
                   "description": {"pt": "Figurinha de teste vinda da configuração.", "es": "Cromo de prueba venido de la configuración.", "en": "Test sticker coming from the configuration."},
                   "assetNormal": "sticker_c1_2026_11_normal", "assetShiny": "sticker_c1_2026_11_brilhante", "accent": "#D9B58A"},
                  {"id": "2027-12",
                   "name": {"pt": "Teste de Dezembro", "es": "Prueba de Diciembre", "en": "December Test"},
                   "description": {"pt": "Outra figurinha de teste.", "es": "Otro cromo de prueba.", "en": "Another test sticker."},
                   "assetNormal": "sticker_c1_2026_12_normal", "assetShiny": "sticker_c1_2026_12_brilhante", "accent": "#7CC6A4"}
                ]
              }]
            }
        """.trimIndent()
    }
}
