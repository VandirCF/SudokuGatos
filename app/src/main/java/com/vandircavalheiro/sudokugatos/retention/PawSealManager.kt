package com.vandircavalheiro.sudokugatos.retention

import android.util.Log
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.config.GameSettings
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.storage.StickerGrant
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.stickers.CollectionCalendar
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** O que aconteceu ao avaliar o mês depois de uma nova patinha. */
data class MonthEvaluation(
    /** Marcos de Sachês concedidos agora (25, 50, 60, 100). */
    val milestones: List<Int> = emptyList(),
    /** Figurinha do mês concedida agora (normal ou brilhante). */
    val sticker: StickerDefinition? = null,
    val shiny: Boolean = false,
    /** O mês chegou a 60% mas não há figurinha cadastrada para ele ("Em breve"). */
    val stickerMissing: Boolean = false
)

/**
 * Selos de Patinhas e marcos do mês (6.3, B9.2/B9.3): meta proporcional para quem começa no meio do
 * mês, marcos de 25%, 50%, 60% (figurinha normal + Sachês) e 100% (figurinha brilhante). O progresso
 * zera sozinho na virada do mês porque as patinhas são contadas por mês. Concessão idempotente e
 * protegida contra mudança de data do aparelho (B9.9): com o relógio suspeito não concede patinha.
 */
@Singleton
class PawSealManager(
    private val storage: StorageManager,
    private val economy: EconomyManager,
    private val store: RetentionStore,
    private val timeGuard: TimeGuard,
    private val stickers: StickerManager,
    private val settings: GameSettings,
    private val stickerFor: (YearMonth) -> StickerDefinition?
) {
    @Inject
    constructor(
        storage: StorageManager,
        economy: EconomyManager,
        store: RetentionStore,
        timeGuard: TimeGuard,
        stickers: StickerManager,
        settings: GameSettings = GameSettings()
    ) : this(storage, economy, store, timeGuard, stickers, settings, StickerCatalog::forMonth)

    /** Registra o primeiro dia em que o app foi aberto em cada mês (base da meta proporcional). */
    suspend fun noteAppOpen(day: LocalDate = timeGuard.today()) {
        val key = YearMonth.from(day).toString()
        store.update { state ->
            if (key in state.firstOpenDays) state else state.copy(firstOpenDays = state.firstOpenDays + (key to day.toString()))
        }
    }

    suspend fun goals(month: YearMonth): MonthGoals {
        val first = store.read().firstOpenDays[month.toString()]?.let(LocalDate::parse)
        return MonthGoals.of(month, first, settings.value)
    }

    fun pawCountFlow(month: YearMonth): Flow<Int> = storage.pawCountFlow(month)

    /**
     * Concede a patinha de ([missionId], [day]) se ainda não existe e o relógio não é suspeito, e
     * avalia o mês. Nulo quando nada foi concedido.
     */
    suspend fun award(missionId: String, day: LocalDate): MonthEvaluation? {
        if (timeGuard.isClockSuspicious()) {
            Log.w(TAG, "paw_skipped_suspicious_clock day=$day mission=$missionId")
            Analytics.track(AnalyticsEvent.SUSPICIOUS_DATE_CHANGE, "mission" to missionId)
            return null
        }
        if (!storage.awardPaw(missionId, day)) return null
        Analytics.track(AnalyticsEvent.PAW_SEAL_EARNED, "mission" to missionId)
        return evaluate(YearMonth.from(day))
    }

    /** Aplica os marcos do mês; repetir não concede de novo. */
    suspend fun evaluate(month: YearMonth): MonthEvaluation {
        val paws = storage.pawCount(month)
        val goals = goals(month)
        val granted = mutableListOf<Int>()
        suspend fun milestone(percent: Int, threshold: Int, sachets: Int) {
            if (goals.possible <= 0 || paws < threshold) return
            val result = economy.earn(
                Currency.SACHET, sachets, EconomySource.MONTHLY_CHALLENGE,
                idempotencyKey = "milestone:$month:$percent"
            )
            if (result is com.vandircavalheiro.sudokugatos.economy.EarnResult.Granted) {
                granted += percent
                Analytics.track(AnalyticsEvent.MONTHLY_MILESTONE_REACHED, "percent" to percent, "month" to month)
            }
        }
        val amounts = settings.value
        milestone(25, goals.milestone25, amounts.milestone25Sachets)
        milestone(50, goals.milestone50, amounts.milestone50Sachets)
        milestone(60, goals.stickerGoal, amounts.milestone60Sachets)

        var sticker: StickerDefinition? = null
        var shiny = false
        var missing = false
        val definition = stickerFor(month)
        if (goals.possible > 0 && !goals.warmUp && paws >= goals.stickerGoal) {
            if (definition == null) {
                missing = "sticker_missing:$month" !in alreadyLogged
                if (missing) {
                    alreadyLogged += "sticker_missing:$month"
                    Log.w(TAG, "sticker_missing month=$month")
                    Analytics.track(AnalyticsEvent.STICKER_MISSING_FOR_MONTH, "month" to month)
                }
            } else {
                when (storage.awardSticker(definition.id, shiny = false)) {
                    StickerGrant.NEW -> {
                        Analytics.track(AnalyticsEvent.STICKER_EARNED, "month" to month, "kind" to "normal")
                        sticker = definition
                        stickers.markUnseen(definition.id, shiny = false)
                    }
                    else -> Unit
                }
                if (paws >= goals.shinyGoal) {
                    val grant = storage.awardSticker(definition.id, shiny = true)
                    if (grant == StickerGrant.UPGRADED_TO_SHINY || grant == StickerGrant.NEW) {
                        Analytics.track(AnalyticsEvent.STICKER_EARNED, "month" to month, "kind" to "shiny")
                        sticker = definition
                        shiny = true
                        stickers.markUnseen(definition.id, shiny = true)
                    }
                }
            }
        }
        if (goals.possible > 0 && paws >= goals.shinyGoal) {
            economy.earn(
                Currency.SACHET, settings.value.milestone100Sachets, EconomySource.MONTHLY_CHALLENGE,
                idempotencyKey = "milestone:$month:100"
            ).let {
                if (it is com.vandircavalheiro.sudokugatos.economy.EarnResult.Granted) {
                    granted += 100
                    Analytics.track(AnalyticsEvent.MONTHLY_MILESTONE_REACHED, "percent" to 100, "month" to month)
                }
            }
        }
        if (sticker != null) stickers.evaluateAlbum()
        return MonthEvaluation(granted, sticker, shiny, missing)
    }

    /**
     * Rotina de abertura do app: registra os meses que terminaram sem figurinha (`sticker_month_missed`,
     * uma vez por mês, sem mensagem ao jogador) e emite o alerta de calendário quando faltam 60 dias
     * ou menos para o fim da última coleção cadastrada.
     */
    suspend fun housekeeping(today: LocalDate = timeGuard.today()) {
        val current = YearMonth.from(today)
        val collections = StickerCatalog.collections
        val owned = storage.stickers().map { it.stickerId }.toSet()
        val state = store.read()
        val missed = collections.flatMap { it.stickers }
            .filter { it.yearMonth.isBefore(current) && it.id !in owned && it.id !in state.missedMonthsLogged }
        missed.forEach { Analytics.track(AnalyticsEvent.STICKER_MONTH_MISSED, "month" to it.id) }
        val due = CollectionCalendar.alertDue(today, collections) && state.lastCalendarAlertDay != today.toString()
        if (due) {
            val daysLeft = CollectionCalendar.daysLeft(today, collections)
            Log.w(TAG, "calendar_alert: faltam $daysLeft dias para o fim da ultima colecao; cadastre a proxima (COLECAO_2_GUIA.md)")
            Analytics.track(
                AnalyticsEvent.COLLECTION_CALENDAR_ALERT, "days_left" to daysLeft,
                "last_month" to CollectionCalendar.lastMonth(collections)
            )
        }
        if (missed.isNotEmpty() || due) {
            store.update {
                it.copy(
                    missedMonthsLogged = it.missedMonthsLogged + missed.map { m -> m.id },
                    lastCalendarAlertDay = if (due) today.toString() else it.lastCalendarAlertDay
                )
            }
        }
    }

    private val alreadyLogged = mutableSetOf<String>()

    companion object {
        private const val TAG = "PawSealManager"
    }
}
