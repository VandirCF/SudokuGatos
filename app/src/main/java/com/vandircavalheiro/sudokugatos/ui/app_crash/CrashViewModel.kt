package com.vandircavalheiro.sudokugatos.ui.app_crash

import androidx.lifecycle.ViewModel
import com.vandircavalheiro.sudokugatos.data.datastore.AppSettingsManager
import com.vandircavalheiro.sudokugatos.data.datastore.ThemeSettingsManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CrashViewModel @Inject constructor(
    themeSettingsManager: ThemeSettingsManager,
    appSettingsManager: AppSettingsManager,
    themeManager: ThemeManager
) : ViewModel() {
    val activeTheme = themeManager.activeTheme
    val darkTheme = themeSettingsManager.darkTheme
    val amoledBlack = themeSettingsManager.amoledBlack
    val firstLaunch = appSettingsManager.firstLaunch
    val monetSudokuBoard = themeSettingsManager.monetSudokuBoard
}