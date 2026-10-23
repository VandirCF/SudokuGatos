package com.vandircavalheiro.sudokugatos.economy

import androidx.room.withTransaction
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.database.dao.EconomyDao
import com.vandircavalheiro.sudokugatos.data.database.model.EconomyEntry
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
    MISSION_REWARD("mission_reward"),
    STREAK_REWARD("streak_reward"),
    DEBUG("debug"),

    // gastos
    SPEND_LIFE("spend_life"),
    SPEND_HINT("spend_hint"),
    SPEND_THEME("spend_theme"),
    SPEND_STREAK_PROTECTION("spend_streak_protection"),
    REFUND_REVERSAL("refund_reversal"),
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
    /** Chamado depois de cada ganho ou gasto efetivado (usado pelo analytics). */
    @Volatile
    var entryListener: ((Currency, Int, EconomySource) -> Unit)? = null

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
        val result = database.withTransaction {
            val entry = EconomyEntry.create(
                currency = currency.id, amount = amount, source = source.id, provisional = provisional,
                relatedPurchaseToken = relatedPurchaseToken, grantedAt = timeGuard.nowMillis(),
                idempotencyKey = idempotencyKey
            )
            if (dao.insert(entry) == -1L) EarnResult.Duplicate
            else EarnResult.Granted(balanceOf(dao.entries(currency.id)))
        }
        if (result is EarnResult.Granted) entryListener?.invoke(currency, amount, source)
        return result
    }

    /** Verdadeiro se já existe um lançamento com esta chave de idempotência. */
    suspend fun hasEntry(idempotencyKey: String): Boolean = dao.countByKey(idempotencyKey) > 0

    /**
     * Gasta [amount]. Com [idempotencyKey], repetir o mesmo gasto não cobra de novo (o resultado é
     * Success): é o que torna a compra de um tema segura mesmo se o app fechar no meio.
     */
    suspend fun spend(
        currency: Currency,
        amount: Int,
        source: EconomySource,
        idempotencyKey: String? = null
    ): SpendResult {
        if (amount <= 0) return SpendResult.Invalid
        var charged = false
        val result = database.withTransaction {
            val balance = balanceOf(dao.entries(currency.id))
            if (idempotencyKey != null && dao.countByKey(idempotencyKey) > 0) {
                SpendResult.Success(balance)
            } else if (balance < amount) {
                SpendResult.Insufficient(balance = balance, missing = amount - balance)
            } else {
                dao.insert(
                    EconomyEntry.create(
                        currency = currency.id, amount = -amount, source = source.id, provisional = false,
                        relatedPurchaseToken = null, grantedAt = timeGuard.nowMillis(), idempotencyKey = idempotencyKey
                    )
                )
                charged = true
                SpendResult.Success(balance - amount)
            }
        }
        if (charged) entryListener?.invoke(currency, -amount, source)
        return result
    }

    /**
     * Desfaz um ganho (ex.: compra reembolsada) debitando no máximo o saldo disponível: nunca deixa
     * saldo negativo nem cria dívida (B6.3). Idempotente pela chave. Retorna o quanto foi debitado.
     */
    suspend fun revokeUpTo(currency: Currency, amount: Int, idempotencyKey: String): Int {
        if (amount <= 0) return 0
        return database.withTransaction {
            if (dao.countByKey(idempotencyKey) > 0) return@withTransaction 0
            val balance = balanceOf(dao.entries(currency.id))
            val debit = minOf(balance, amount)
            if (debit > 0) {
                dao.insert(
                    EconomyEntry.create(
                        currency = currency.id, amount = -debit, source = EconomySource.REFUND_REVERSAL.id,
                        provisional = false, relatedPurchaseToken = null, grantedAt = timeGuard.nowMillis(),
                        idempotencyKey = idempotencyKey
                    )
                )
            } else {
                // registra a tentativa para não repetir quando o saldo mudar
                dao.insert(
                    EconomyEntry.create(
                        currency = currency.id, amount = 0, source = EconomySource.REFUND_REVERSAL.id,
                        provisional = false, relatedPurchaseToken = null, grantedAt = timeGuard.nowMillis(),
                        idempotencyKey = idempotencyKey
                    )
                )
            }
            debit
        }
    }


    /**
     * Promove a permanentes os ganhos provisórios ligados a [token] (B4): o 1º ciclo pago foi
     * confirmado e não reembolsado. O lançamento é reassinado com `provisional = false`.
     */
    suspend fun promoteProvisional(token: String): Int = database.withTransaction {
        var promoted = 0
        Currency.entries.forEach { currency ->
            dao.entries(currency.id)
                .filter { it.isValid() && it.provisional && it.relatedPurchaseToken == token }
                .forEach {
                    dao.update(
                        EconomyEntry.create(
                            it.currency, it.amount, it.source, false, it.relatedPurchaseToken,
                            it.grantedAt, it.idempotencyKey
                        ).copy(id = it.id)
                    )
                    promoted++
                }
        }
        promoted
    }

    /**
     * Debita (até o saldo) os ganhos de [currency] que casam com [matches]: usado na reversão do
     * Premium (B6). Nunca fica negativo, é idempotente pela [idempotencyKey] e retorna o debitado.
     */
    suspend fun revokeMatching(currency: Currency, idempotencyKey: String, matches: (EconomyEntry) -> Boolean): Int =
        database.withTransaction {
            val total = dao.entries(currency.id)
                .filter { it.isValid() && it.amount > 0 && matches(it) }
                .sumOf { it.amount }
            revokeUpTo(currency, total, idempotencyKey)
        }

    /** Soma dos ganhos que casam com [matches] (para listar o que uma reversão removeria). */
    suspend fun sumMatching(currency: Currency, matches: (EconomyEntry) -> Boolean): Int =
        dao.entries(currency.id).filter { it.isValid() && it.amount > 0 && matches(it) }.sumOf { it.amount }

    /** Somente para o menu de debug. */
    suspend fun resetAll() = dao.clear()

    /** Somente para o menu de debug: apaga lançamentos por prefixo de chave (devolve o que foi gasto). */
    suspend fun deleteByKeyPrefix(prefix: String) = dao.deleteByKeyPrefix(prefix)

    private fun balanceOf(entries: List<EconomyEntry>): Int =
        entries.filter { it.isValid() }.sumOf { it.amount }.coerceAtLeast(0)
}
