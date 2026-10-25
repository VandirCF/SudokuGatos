package com.vandircavalheiro.sudokugatos.retention

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Estado local de retenção (Fase 6): Desafio Diário, sequência, missões do dia, primeiro dia de cada
 * mês, cerimônias pendentes, conquistas, contadores e preferência de notificações. As patinhas,
 * figurinhas e recompensas do Álbum ficam no banco, assinadas (StorageManager); aqui só o que é
 * derivado ou de conveniência. Datas são ISO (yyyy-MM-dd) pelo TimeGuard.
 */
@Serializable
data class RetentionState(
    // Desafio Diário
    val dailyDay: String? = null,
    val dailyUid: Long = 0,
    val dailyDifficulty: String? = null,
    val dailyCompletedDay: String? = null,
    // Sequência 🔥
    val streakCount: Int = 0,
    val streakMax: Int = 0,
    val streakLastDay: String? = null,
    val streakStartDay: String? = null,
    val protections: Int = 0,
    // Missões do dia
    val missionsDay: String? = null,
    val mission2Id: String? = null,
    val previousMission2Id: String? = null,
    val m1Done: Boolean = false,
    val m2Done: Boolean = false,
    val m1Doubled: Boolean = false,
    val m2Doubled: Boolean = false,
    val gamesToday: Int = 0,
    // Mês: primeiro dia em que o jogador abriu o app (para metas proporcionais)
    val firstOpenDays: Map<String, String> = emptyMap(),
    // Cerimônias pendentes, no formato "id:normal" ou "id:shiny", e recompensas do Álbum ainda não vistas
    val unseenStickers: Set<String> = emptySet(),
    val unseenAlbumRewards: Set<String> = emptySet(),
    // Conquistas: id para data (epoch ms) e as ainda não vistas
    val achievements: Map<String, Long> = emptyMap(),
    val unseenAchievements: Set<String> = emptySet(),
    // Contadores
    val completedTotal: Int = 0,
    val abandonedTotal: Int = 0,
    val perfectTotal: Int = 0,
    val challengeCompleted: Int = 0,
    // Notificações opcionais (desligadas por padrão), com limite semanal
    val notificationsEnabled: Boolean = false,
    val notificationWeek: String? = null,
    val notificationsThisWeek: Int = 0,
    // Registros de analytics já feitos (para não repetir)
    val missedMonthsLogged: Set<String> = emptySet(),
    val lastCalendarAlertDay: String? = null,
    // Starter Pack (7.3)
    val starterPackFirstViewDay: String? = null,
    val starterPackViews: Int = 0,
    val starterPackLastViewDay: String? = null,
    val starterPackPurchased: Boolean = false
)

@Singleton
class RetentionStore @Inject constructor(@ApplicationContext context: Context) {
    private val Context.retentionDataStore: DataStore<Preferences> by preferencesDataStore(name = "retention_state")
    private val dataStore = context.retentionDataStore
    private val key = stringPreferencesKey("state_json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun decode(raw: String?): RetentionState =
        raw?.let { runCatching { json.decodeFromString<RetentionState>(it) }.getOrNull() } ?: RetentionState()

    val flow: Flow<RetentionState> = dataStore.data.map { decode(it[key]) }.distinctUntilChanged()

    suspend fun read(): RetentionState = decode(dataStore.data.first()[key])

    /** Edição atômica: o bloco recebe o estado atual e devolve o novo. */
    suspend fun update(block: (RetentionState) -> RetentionState): RetentionState {
        var result = RetentionState()
        dataStore.edit { prefs ->
            result = block(decode(prefs[key]))
            prefs[key] = json.encodeToString(RetentionState.serializer(), result)
        }
        return result
    }

    /** Somente para o menu de debug. */
    suspend fun reset() {
        dataStore.edit { it.remove(key) }
    }
}
