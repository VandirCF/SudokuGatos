package com.kaajjo.libresudoku.ui.retention

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaajjo.libresudoku.analytics.Analytics
import com.kaajjo.libresudoku.analytics.AnalyticsEvent
import com.kaajjo.libresudoku.core.qqwing.GameDifficulty
import com.kaajjo.libresudoku.core.time.TimeGuard
import com.kaajjo.libresudoku.data.storage.StorageManager
import com.kaajjo.libresudoku.economy.Currency
import com.kaajjo.libresudoku.economy.SpendResult
import com.kaajjo.libresudoku.retention.DailyChallengeManager
import com.kaajjo.libresudoku.retention.MissionKind
import com.kaajjo.libresudoku.retention.MissionManager
import com.kaajjo.libresudoku.retention.MissionStatus
import com.kaajjo.libresudoku.retention.MonthGoals
import com.kaajjo.libresudoku.retention.PawSealManager
import com.kaajjo.libresudoku.retention.RetentionStore
import com.kaajjo.libresudoku.stickers.StickerCatalog
import com.kaajjo.libresudoku.stickers.StickerDefinition
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class DailyCardState(
    val difficulty: GameDifficulty,
    val completed: Boolean,
    val streak: Int,
    val protections: Int,
    val missionReward: Int,
    val protectionSachets: Int,
    val protectionGolden: Int
)

data class MonthCardState(
    val month: YearMonth,
    val sticker: StickerDefinition?,
    val nextSticker: StickerDefinition?,
    val paws: Int,
    val goals: MonthGoals,
    val hasNormal: Boolean,
    val hasShiny: Boolean,
    val daysLeft: Int
)

data class RetentionHomeState(
    val today: LocalDate,
    val daily: DailyCardState,
    val month: MonthCardState,
    val missions: List<MissionStatus>
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RetentionHomeViewModel @Inject constructor(
    private val daily: DailyChallengeManager,
    private val missions: MissionManager,
    private val paws: PawSealManager,
    private val store: RetentionStore,
    storage: StorageManager,
    private val timeGuard: TimeGuard,
    private val settings: com.kaajjo.libresudoku.config.GameSettings
) : ViewModel() {
    private val _preparing = MutableStateFlow(false)
    val preparing: StateFlow<Boolean> = _preparing.asStateFlow()

    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    val state: Flow<RetentionHomeState> = combine(
        store.flow,
        timeGuard.todayFlow(),
        timeGuard.todayFlow().flatMapLatest { paws.pawCountFlow(YearMonth.from(it)) },
        storage.stickersFlow()
    ) { state, today, pawCount, awards ->
        val month = YearMonth.from(today)
        val first = state.firstOpenDays[month.toString()]?.let(LocalDate::parse)
        val goals = MonthGoals.of(month, first, settings.value)
        val sticker = StickerCatalog.forMonth(month)
        val award = sticker?.let { s -> awards.firstOrNull { it.stickerId == s.id } }
        val todayState = if (state.missionsDay == today.toString()) state else state.copy(
            m1Done = false, m2Done = false, m1Doubled = false, m2Doubled = false, gamesToday = 0,
            mission2Id = state.mission2Id
        )
        RetentionHomeState(
            today = today,
            daily = DailyCardState(
                difficulty = daily.difficultyFor(today),
                completed = state.dailyCompletedDay == today.toString(),
                streak = daily.visibleStreak(state),
                protections = state.protections,
                missionReward = settings.value.missionSachetReward,
                protectionSachets = settings.value.streakProtectionCostSachets,
                protectionGolden = settings.value.streakProtectionCostGolden
            ),
            month = MonthCardState(
                month = month, sticker = sticker, nextSticker = StickerCatalog.forMonth(month.plusMonths(1)),
                paws = pawCount, goals = goals, hasNormal = award != null, hasShiny = award?.shiny == true,
                daysLeft = month.lengthOfMonth() - today.dayOfMonth
            ),
            missions = missions.statuses(todayState)
        )
    }

    /** Chamado ao abrir a Home e quando o dia vira: prepara o estado das missões de hoje. */
    fun ensureToday() {
        viewModelScope.launch {
            val day = timeGuard.today()
            paws.noteAppOpen(day)
            missions.ensureDay(day)
        }
    }

    /** Gera (ou recupera) o tabuleiro de hoje e devolve o id para abrir a partida. */
    fun startDaily(onReady: (Long) -> Unit) {
        if (_preparing.value) return
        _preparing.value = true
        _failed.value = false
        Analytics.track(AnalyticsEvent.DAILY_CHALLENGE_STARTED)
        viewModelScope.launch {
            runCatching { daily.ensureTodayBoard() }
                .onSuccess { onReady(it) }
                .onFailure { _failed.value = true }
            _preparing.value = false
        }
    }

    fun dismissFailure() {
        _failed.value = false
    }

    fun buyProtection(currency: Currency, onResult: (SpendResult?) -> Unit) {
        viewModelScope.launch { onResult(daily.buyProtection(currency)) }
    }

    /** Anúncio recompensado concluído: dobra os Sachês da missão (nunca a patinha). */
    fun doubleMission(kind: MissionKind) {
        viewModelScope.launch { missions.doubleSachets(kind, timeGuard.today()) }
    }
}
