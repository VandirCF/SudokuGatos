package com.kaajjo.libresudoku.ui.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaajjo.libresudoku.analytics.Analytics
import com.kaajjo.libresudoku.analytics.AnalyticsEvent
import com.kaajjo.libresudoku.billing.AccessManager
import com.kaajjo.libresudoku.billing.EntitlementManager
import com.kaajjo.libresudoku.ui.theme.cats.ThemeCatalog
import com.kaajjo.libresudoku.ui.theme.cats.ThemeManager
import com.kaajjo.libresudoku.ui.theme.cats.ThemeStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Avisos únicos: fim do teste, reembolso, expiração (B7) e a revelação do Pretinho. */
@HiltViewModel
class AccessOverlaysViewModel @Inject constructor(
    private val access: AccessManager,
    private val themes: ThemeManager,
    entitlement: EntitlementManager
) : ViewModel() {
    val message = entitlement.pendingMessage
    val ceremonyPending = themes.pretinhoCeremonyPending

    /** O Pretinho segue o destino dos gatos provisórios (B2): avisa na cerimônia. */
    val pretinhoProvisional = themes.provisionalIds.combine(themes.ownedIds) { provisional, _ ->
        ThemeCatalog.PRETINHO in provisional
    }

    fun dismissMessage() = access.dismissMessage()

    fun finishCeremony(useIt: Boolean) {
        Analytics.track(AnalyticsEvent.COLLECTION_COMPLETED, "theme" to ThemeCatalog.PRETINHO)
        viewModelScope.launch {
            themes.markPretinhoRevealed()
            if (useIt) themes.select(ThemeCatalog.PRETINHO)
        }
    }

    suspend fun ownsPretinho() = ThemeCatalog.PRETINHO in themes.ownedIds.first()
}
