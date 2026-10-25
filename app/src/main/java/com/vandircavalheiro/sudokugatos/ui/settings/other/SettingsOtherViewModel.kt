package com.vandircavalheiro.sudokugatos.ui.settings.other

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.datastore.AppSettingsManager
import com.vandircavalheiro.sudokugatos.data.datastore.TipCardsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsOtherViewModel @Inject constructor(
    private val settings: AppSettingsManager,
    private val tipCardsDataStore: TipCardsDataStore,
    private val appDatabase: AppDatabase,
    private val analyticsSettings: com.vandircavalheiro.sudokugatos.analytics.AnalyticsSettings
) : ViewModel() {
    /** Estatísticas anônimas (padrão ligado): o jogador pode desligar a qualquer momento. */
    private val _analyticsEnabled = kotlinx.coroutines.flow.MutableStateFlow(analyticsSettings.enabled)
    val analyticsEnabled: kotlinx.coroutines.flow.StateFlow<Boolean> = _analyticsEnabled

    fun updateAnalyticsEnabled(enabled: Boolean) {
        analyticsSettings.enabled = enabled
        _analyticsEnabled.value = enabled
    }

    val saveLastSelectedDifficultyType = settings.saveSelectedGameDifficultyType
    fun updateSaveLastSelectedDifficultyType(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.IO) {
            settings.setSaveSelectedGameDifficultyType(enabled)
        }

    val keepScreenOn = settings.keepScreenOn
    fun updateKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            settings.setKeepScreenOn(enabled)
        }
    }

    fun resetTipCards() {
        viewModelScope.launch {
            tipCardsDataStore.setStreakCard(true)
            tipCardsDataStore.setRecordCard(true)
        }
    }

    fun deleteAllTables() {
        viewModelScope.launch(Dispatchers.IO) {
            appDatabase.clearAllTables()
        }
    }
}
