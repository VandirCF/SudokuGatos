package com.kaajjo.libresudoku.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaajjo.libresudoku.core.time.TimeGuard
import com.kaajjo.libresudoku.data.storage.StickerGrant
import com.kaajjo.libresudoku.data.storage.StorageManager
import com.kaajjo.libresudoku.economy.Currency
import com.kaajjo.libresudoku.economy.EconomyManager
import com.kaajjo.libresudoku.economy.EconomySource
import com.kaajjo.libresudoku.stickers.StickerCatalog
import com.kaajjo.libresudoku.ui.theme.cats.ThemeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebugViewModel @Inject constructor(
    private val themeManager: ThemeManager,
    private val economy: EconomyManager,
    private val storage: StorageManager,
    val timeGuard: TimeGuard
) : ViewModel() {
    val ownedIds = themeManager.ownedIds
    val activeTheme = themeManager.activeTheme
    val sachets = economy.balanceFlow(Currency.SACHET)
    val goldenSachets = economy.balanceFlow(Currency.GOLDEN)

    private val _log = MutableStateFlow("")
    val log: StateFlow<String> = _log.asStateFlow()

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

    fun addCurrency(currency: Currency, amount: Int) = viewModelScope.launch {
        economy.earn(currency, amount, EconomySource.DEBUG)
        _log.value = "+$amount ${currency.id}"
    }

    fun spendCurrency(currency: Currency, amount: Int) = viewModelScope.launch {
        _log.value = "gastar $amount ${currency.id}: ${economy.spend(currency, amount, EconomySource.SPEND_DEBUG)}"
    }

    fun resetEconomy() = viewModelScope.launch {
        economy.resetAll()
        _log.value = "economia zerada"
    }

    fun awardPaw(missionId: String) = viewModelScope.launch {
        val month = timeGuard.currentMonth()
        val granted = storage.awardPaw(missionId)
        _log.value = "patinha $missionId em ${timeGuard.today()}: ${if (granted) "concedida" else "ja existia"}; " +
                "mes $month = ${storage.pawCount(month)}"
    }

    fun awardSticker(shiny: Boolean) = viewModelScope.launch {
        val sticker = StickerCatalog.forMonth(timeGuard.currentMonth()) ?: StickerCatalog.collection1.stickers.first()
        val result: StickerGrant = storage.awardSticker(sticker.id, shiny)
        _log.value = "figurinha ${sticker.id} (${if (shiny) "brilhante" else "normal"}): $result"
    }

    fun resetRetention() = viewModelScope.launch {
        storage.resetAll()
        _log.value = "patinhas e figurinhas zeradas"
    }

    fun showRetentionSummary() = viewModelScope.launch {
        val month = timeGuard.currentMonth()
        val stickers = storage.stickers().joinToString { "${it.stickerId}${if (it.shiny) "*" else ""}" }
        _log.value = "patinhas $month=${storage.pawCount(month)}; figurinhas=[$stickers]; " +
                "recompensas album=${storage.albumRewards().size}; " +
                "lancamentos invalidos=${economy.invalidEntryCount(Currency.SACHET)}"
    }
}
