package com.kaajjo.libresudoku.economy

import androidx.room.withTransaction
import com.kaajjo.libresudoku.core.time.TimeGuard
import com.kaajjo.libresudoku.data.database.AppDatabase
import com.kaajjo.libresudoku.data.database.dao.EconomyDao
import com.kaajjo.libresudoku.data.database.model.EconomyEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class Currency(val id: String) {
    /** Sachês 🐟: moeda comum, ganha jogando. */
    SACHET("sachet"),

    /** Sachês Dourados ✨🐟: moeda premium, só por compra real ou bônus de produtos pagos. */
    GOLDEN("golden"),

    /** Dicas: estoque que a dica da partida consome (comprável com Sachês ou ganha com anúncio). */
    HINT("hint")
}

/** Origem de cada lançamento (B4). Os ids são gravados no banco; não renomear. */
enum class EconomySource(val id: String) {
    GAMEPLAY("gameplay"),
    REWARD_AD("reward_ad"),
    GOLDEN_PURCHASE("golden_purchase"),
    PREMIUM_UNLOCK("premium_unlock"),
    PREMIUM_BONUS("premium_bonus"),
    PREMIUM_CYCLE_BONUS("premium_cycle_bonus"),
    COLLECTION("collection"),
    STARTER_PACK("starter_pack"),
    NO_ADS_PURCHASE("no_ads_purchase"),
    MONTHLY_CHALLENGE("monthly_challenge"),
    ALBUM_REWARD("album_reward"),
    DEBUG("debug"),

    // gastos
    SPEND_LIFE("spend_life"),
    SPEND_HINT("spend_hint"),
    SPEND_THEME("spend_theme"),
    SPEND_STREAK_PROTECTION("spend_streak_protection"),
    SPEND_DEBUG("spend_debug")
}

sealed interface EarnResult {
    data class Granted(val newBalance: Int) : EarnResult
    data object Duplicate : EarnResult
    data object Invalid : EarnResult
}

sealed interface SpendResult {
    data class Success(val newBalance: Int) : SpendResult
    data class Insufficient(val balance: Int, val missing: Int) : SpendResult
    data object Invalid : SpendResult
}

/**
 * Saldos de Sachês e Sachês Dourados como livro-razão com origem, status provisório e assinatura
 * (B4). Operações são atômicas e o saldo nunca fica negativo.
 */
@Singleton
class EconomyManager @Inject constructor(
    private val database: AppDatabase,
    private val dao: EconomyDao,
    private val timeGuard: TimeGuard
) {
    fun balanceFlow(currency: Currency): Flow<Int> =
        dao.entriesFlow(currency.id).map(::balanceOf).distinctUntilChanged()

    suspend fun balance(currency: Currency): Int = balanceOf(dao.entries(currency.id))

    /** Quantidade de lançamentos com assinatura inválida (ignorados no saldo). */
    suspend fun invalidEntryCount(currency: Currency): Int = dao.entries(currency.id).count { !it.isValid() }

    suspend fun earn(
        currency: Currency,
        amount: Int,
        source: EconomySource,
        provisional: Boolean = false,
        relatedPurchaseToken: String? = null,
        idempotencyKey: String? = null
    ): EarnResult {
        if (amount <= 0) return EarnResult.Invalid
        return database.withTransaction {
            val entry = EconomyEntry.create(
                currency = currency.id, amount = amount, source = source.id, provisional = provisional,
                relatedPurchaseToken = relatedPurchaseToken, grantedAt = timeGuard.nowMillis(),
                idempotencyKey = idempotencyKey
            )
            if (dao.insert(entry) == -1L) EarnResult.Duplicate
            else EarnResult.Granted(balanceOf(dao.entries(currency.id)))
        }
    }

    suspend fun spend(currency: Currency, amount: Int, source: EconomySource): SpendResult {
        if (amount <= 0) return SpendResult.Invalid
        return database.withTransaction {
            val balance = balanceOf(dao.entries(currency.id))
            if (balance < amount) {
                SpendResult.Insufficient(balance = balance, missing = amount - balance)
            } else {
                dao.insert(
                    EconomyEntry.create(
                        currency = currency.id, amount = -amount, source = source.id, provisional = false,
                        relatedPurchaseToken = null, grantedAt = timeGuard.nowMillis(), idempotencyKey = null
                    )
                )
                SpendResult.Success(balance - amount)
            }
        }
    }

    /** Somente para o menu de debug. */
    suspend fun resetAll() = dao.clear()

    private fun balanceOf(entries: List<EconomyEntry>): Int =
        entries.filter { it.isValid() }.sumOf { it.amount }.coerceAtLeast(0)
}
