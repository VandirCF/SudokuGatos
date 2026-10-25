package com.vandircavalheiro.sudokugatos.ui.settings.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.data.datastore.AppSettingsManager
import com.vandircavalheiro.sudokugatos.data.datastore.ThemeSettingsManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class SettingsAppearanceViewModel @Inject constructor(
    private val themeSettings: ThemeSettingsManager,
    private val settings: AppSettingsManager,
    private val themeManager: ThemeManager
) : ViewModel() {
    val darkTheme by lazy {
        themeSettings.darkTheme
    }

    fun updateDarkTheme(value: Int) =
        viewModelScope.launch(Dispatchers.IO) {
            themeSettings.setDarkTheme(value)
        }

    val amoledBlack by lazy {
        themeSettings.amoledBlack
    }

    fun updateAmoledBlack(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.IO) {
            themeSettings.setAmoledBlack(enabled)
        }

    val dateFormat = settings.dateFormat
    fun updateDateFormat(format: String) {
        viewModelScope.launch(Dispatchers.IO) {
            settings.setDateFormat(format)
        }
    }

    val activeTheme = themeManager.activeTheme
    val ownedIds = themeManager.ownedIds

    fun selectTheme(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            themeManager.select(id)
        }
    }

    fun checkCustomDateFormat(pattern: String): Boolean {
        return try {
            DateTimeFormatter.ofPattern(pattern)
            true
        } catch (e: Exception) {
            false
        }
    }
}