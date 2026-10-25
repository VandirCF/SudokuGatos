package com.vandircavalheiro.sudokugatos.ui.premium

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.billing.AccessManager
import com.vandircavalheiro.sudokugatos.billing.EntitlementManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeStore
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
