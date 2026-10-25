package com.vandircavalheiro.sudokugatos.ads

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Contadores persistidos da política de anúncios (carência de novos jogadores, N partidas, limites diários). */
@Singleton
class AdsStateStore @Inject constructor(@ApplicationContext context: Context) {
    private val Context.adsStore: DataStore<Preferences> by preferencesDataStore(name = "ads_state")
    private val store = context.adsStore

    private val completedKey = intPreferencesKey("completed_games")
    private val sinceLastKey = intPreferencesKey("games_since_last_interstitial")
    private val lastShownKey = longPreferencesKey("last_interstitial_millis")
    private val shownTodayKey = intPreferencesKey("interstitials_today")
    private val shownDateKey = stringPreferencesKey("interstitials_today_date")
    private val rewardedTodayKey = intPreferencesKey("rewarded_today")
    private val rewardedDateKey = stringPreferencesKey("rewarded_today_date")

    suspend fun load(): AdsCounters {
        val p = store.data.first()
        return AdsCounters(
            completedGames = p[completedKey] ?: 0,
            gamesSinceLastInterstitial = p[sinceLastKey] ?: 0,
            lastInterstitialMillis = p[lastShownKey],
            interstitialsToday = p[shownTodayKey] ?: 0,
            interstitialsTodayDate = p[shownDateKey],
            rewardedToday = p[rewardedTodayKey] ?: 0,
            rewardedTodayDate = p[rewardedDateKey]
        )
    }

    suspend fun recordGameCompleted() {
        store.edit {
            it[completedKey] = (it[completedKey] ?: 0) + 1
            it[sinceLastKey] = (it[sinceLastKey] ?: 0) + 1
        }
    }

    suspend fun recordInterstitialShown(nowMillis: Long, today: String) {
        store.edit {
            it[sinceLastKey] = 0
            it[lastShownKey] = nowMillis
            it[shownTodayKey] = if (it[shownDateKey] == today) (it[shownTodayKey] ?: 0) + 1 else 1
            it[shownDateKey] = today
        }
    }

    suspend fun recordRewardedEarned(today: String) {
        store.edit {
            it[rewardedTodayKey] = if (it[rewardedDateKey] == today) (it[rewardedTodayKey] ?: 0) + 1 else 1
            it[rewardedDateKey] = today
        }
    }

    /** Somente para o menu de debug. */
    suspend fun reset() {
        store.edit { it.clear() }
    }
}
