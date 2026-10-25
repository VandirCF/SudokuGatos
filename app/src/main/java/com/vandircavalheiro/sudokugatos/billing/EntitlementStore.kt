package com.vandircavalheiro.sudokugatos.billing

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vandircavalheiro.sudokugatos.economy.ComparisonCounter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Registro local dos direitos (para abrir o app offline com o estado certo e não repetir mensagens). */
data class AccessRecord(
    val ownsNoAds: Boolean = false,
    val token: String? = null,
    val plan: PremiumPlan? = null,
    val everSubscribed: Boolean = false,
    /** A 1ª cobrança foi confirmada e ficou sem reembolso: os ganhos Premium são permanentes. */
    val promoted: Boolean = false,
    /** A cobrança real já aconteceu em algum momento (para saber como a assinatura acabou). */
    val charged: Boolean = false,
    val lastState: PremiumState = PremiumState.NEVER_SUBSCRIBED,
    /** Fim já tratado no formato token e tipo, para não reverter nem avisar duas vezes. */
    val handledTerminal: String? = null,
    val handledCycleRefunds: Set<String> = emptySet(),
    val pendingMessage: EntitlementMessage? = null,
    /** Token do Starter Pack comprado (nulo se não tem). */
    val starterToken: String? = null
)

@Singleton
class EntitlementStore @Inject constructor(@ApplicationContext context: Context) : ComparisonCounter {
    private val Context.entitlementStore: DataStore<Preferences> by preferencesDataStore(name = "entitlements")
    private val dataStore = context.entitlementStore

    private val noAds = booleanPreferencesKey("owns_no_ads")
    private val token = stringPreferencesKey("sub_token")
    private val plan = stringPreferencesKey("sub_plan")
    private val ever = booleanPreferencesKey("ever_subscribed")
    private val promoted = booleanPreferencesKey("promoted")
    private val charged = booleanPreferencesKey("charged")
    private val lastState = stringPreferencesKey("last_state")
    private val handled = stringPreferencesKey("handled_terminal")
    private val handledRefunds = stringPreferencesKey("handled_cycle_refunds")
    private val message = stringPreferencesKey("pending_message")
    private val starter = stringPreferencesKey("starter_token")
    private val comparisonCounter = intPreferencesKey("comparison_counter")

    suspend fun load(): AccessRecord {
        val p = dataStore.data.first()
        return AccessRecord(
            ownsNoAds = p[noAds] ?: false,
            token = p[token],
            plan = p[plan]?.let { runCatching { PremiumPlan.valueOf(it) }.getOrNull() },
            everSubscribed = p[ever] ?: false,
            promoted = p[promoted] ?: false,
            charged = p[charged] ?: false,
            lastState = p[lastState]?.let { runCatching { PremiumState.valueOf(it) }.getOrNull() }
                ?: PremiumState.NEVER_SUBSCRIBED,
            handledTerminal = p[handled],
            handledCycleRefunds = p[handledRefunds].orEmpty().split(",").filter { it.isNotEmpty() }.toSet(),
            pendingMessage = decode(p[message]),
            starterToken = p[starter]
        )
    }

    suspend fun save(record: AccessRecord) {
        dataStore.edit { p ->
            p[noAds] = record.ownsNoAds
            if (record.token != null) p[token] = record.token else p.remove(token)
            if (record.plan != null) p[plan] = record.plan.name else p.remove(plan)
            p[ever] = record.everSubscribed
            p[promoted] = record.promoted
            p[charged] = record.charged
            p[lastState] = record.lastState.name
            if (record.handledTerminal != null) p[handled] = record.handledTerminal else p.remove(handled)
            p[handledRefunds] = record.handledCycleRefunds.joinToString(",")
            if (record.pendingMessage != null) p[message] = encode(record.pendingMessage) else p.remove(message)
            if (record.starterToken != null) p[starter] = record.starterToken else p.remove(starter)
        }
    }

    /** Conta uma partida concluída sem Premium e diz se é hora do comparativo (a cada N partidas). */
    override suspend fun shouldShowComparison(frequency: Int): Boolean {
        var show = false
        dataStore.edit { p ->
            val next = (p[comparisonCounter] ?: 0) + 1
            show = frequency > 0 && next % frequency == 0
            p[comparisonCounter] = if (frequency > 0) next % frequency else 0
        }
        return show
    }

    suspend fun reset() {
        dataStore.edit { it.clear() }
    }

    private fun encode(m: EntitlementMessage) =
        listOf(m.kind.name, m.removedThemeIds.joinToString(","), m.removedGolden, m.removedSachets, m.hasNoAds)
            .joinToString("|")

    private fun decode(raw: String?): EntitlementMessage? {
        val parts = raw?.split("|") ?: return null
        if (parts.size < 5) return null
        val kind = runCatching { EntitlementMessageKind.valueOf(parts[0]) }.getOrNull() ?: return null
        return EntitlementMessage(
            kind, parts[1].split(",").filter { it.isNotEmpty() },
            parts[2].toIntOrNull() ?: 0, parts[3].toIntOrNull() ?: 0, parts[4].toBoolean()
        )
    }
}
