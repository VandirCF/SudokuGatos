package com.kaajjo.libresudoku.ui.themes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaajjo.libresudoku.ui.theme.cats.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemesViewModel @Inject constructor(
    private val themeManager: ThemeManager
) : ViewModel() {
    val activeTheme = themeManager.activeTheme
    val ownedIds = themeManager.ownedIds

    fun select(id: String) {
        viewModelScope.launch { themeManager.select(id) }
    }
}
