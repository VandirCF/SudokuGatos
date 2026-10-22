package com.kaajjo.libresudoku.retention

import android.util.Log
import com.kaajjo.libresudoku.config.GameConfig
import com.kaajjo.libresudoku.core.time.TimeGuard
import com.kaajjo.libresudoku.data.storage.StickerGrant
import com.kaajjo.libresudoku.data.storage.StorageManager
import com.kaajjo.libresudoku.economy.Currency
import com.kaajjo.libresudoku.economy.EconomyManager
import com.kaajjo.libresudoku.economy.EconomySource
import com.kaajjo.libresudoku.stickers.StickerCatalog
import com.kaajjo.libresudoku.stickers.StickerDefinition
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
    private val stickerFor: (YearMonth) -> StickerDefinition?
) {
    @Inject
    constructor(
        storage: StorageManager,
        economy: EconomyManager,
        store: RetentionStore,
        timeGuard: TimeGuard,
        stickers: StickerManager
    ) : this(storage, economy, store, timeGuard, stickers, StickerCatalog::forMonth)

    /** Registra o primeiro dia em que o app foi aberto em cada mês (base da meta proporcional). */
    suspend fun noteAppOpen(day: LocalDate = timeGuard.today()) {
        val key = YearMonth.from(day).toString()
        store.update { state ->
            if (key in state.firstOpenDays) state else state.copy(firstOpenDays = state.firstOpenDays + (key to day.toString()))
        }
    }

    suspend fun goals(month: YearMonth): MonthGoals {
        val first = store.read().firstOpenDays[month.toString()]?.let(LocalDate::parse)
        return MonthGoals.of(month, first)
    }

    fun pawCountFlow(month: YearMonth): Flow<Int> = storage.pawCountFlow(month)

    /**
     * Concede a patinha de ([missionId], [day]) se ainda não existe e o relógio não é suspeito, e
     * avalia o mês. Nulo quando nada foi concedido.
     */
    suspend fun award(missionId: String, day: LocalDate): MonthEvaluation? {
        if (timeGuard.isClockSuspicious()) {
            Log.w(TAG, "paw_skipped_suspicious_clock day=$day mission=$missionId")
            return null
        }
        if (!storage.awardPaw(missionId, day)) return null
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
            if (result is com.kaajjo.libresudoku.economy.EarnResult.Granted) granted += percent
        }
        milestone(25, goals.milestone25, GameConfig.MILESTONE_25_SACHETS)
        milestone(50, goals.milestone50, GameConfig.MILESTONE_50_SACHETS)
        milestone(60, goals.stickerGoal, GameConfig.MILESTONE_60_SACHETS)

        var sticker: StickerDefinition? = null
        var shiny = false
        var missing = false
        val definition = stickerFor(month)
        if (goals.possible > 0 && !goals.warmUp && paws >= goals.stickerGoal) {
            if (definition == null) {
                missing = "sticker_missing:$month" !in alreadyLogged
                if (missing) {
                    alreadyLogged += "sticker_missing:$month"
                    Log.w(TAG, "sticker_missing month=$month") // analytics: Fase 7
                }
            } else {
                when (storage.awardSticker(definition.id, shiny = false)) {
                    StickerGrant.NEW -> {
                        sticker = definition
                        stickers.markUnseen(definition.id, shiny = false)
                    }
                    else -> Unit
                }
                if (paws >= goals.shinyGoal) {
                    val grant = storage.awardSticker(definition.id, shiny = true)
                    if (grant == StickerGrant.UPGRADED_TO_SHINY || grant == StickerGrant.NEW) {
                        sticker = definition
                        shiny = true
                        stickers.markUnseen(definition.id, shiny = true)
                    }
                }
            }
        }
        if (goals.possible > 0 && paws >= goals.shinyGoal) {
            economy.earn(
                Currency.SACHET, GameConfig.MILESTONE_100_SACHETS, EconomySource.MONTHLY_CHALLENGE,
                idempotencyKey = "milestone:$month:100"
            ).let { if (it is com.kaajjo.libresudoku.economy.EarnResult.Granted) granted += 100 }
        }
        if (sticker != null) stickers.evaluateAlbum()
        return MonthEvaluation(granted, sticker, shiny, missing)
    }

    private val alreadyLogged = mutableSetOf<String>()

    companion object {
        private const val TAG = "PawSealManager"
    }
}
