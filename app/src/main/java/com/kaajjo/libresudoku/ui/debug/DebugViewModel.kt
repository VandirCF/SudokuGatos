package com.kaajjo.libresudoku.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaajjo.libresudoku.core.time.TimeGuard
import com.kaajjo.libresudoku.ui.theme.cats.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebugViewModel @Inject constructor(
    private val themeManager: ThemeManager,
    val timeGuard: TimeGuard
) : ViewModel() {
    val ownedIds = themeManager.ownedIds
    val activeTheme = themeManager.activeTheme

    fun unlockAllThemes() = viewModelScope.launch { themeManager.unlockAll() }
    fun resetThemes() = viewModelScope.launch { themeManager.resetUnlocks() }
    fun toggleTheme(id: String, owned: Boolean) = viewModelScope.launch {
        if (owned) themeManager.removeUnlock(id) else themeManager.unlock(id)
    }

    fun shiftDays(days: Long) {
        timeGuard.debugOffsetDays += days
    }

    fun resetDate() {
        timeGuard.debugOffsetDays = 0
    }
}
