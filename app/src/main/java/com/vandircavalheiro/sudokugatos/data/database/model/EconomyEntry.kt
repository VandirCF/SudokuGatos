package com.vandircavalheiro.sudokugatos.data.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vandircavalheiro.sudokugatos.core.security.IntegrityChecker

/**
 * Lançamento do livro-razão da economia (B4). O saldo é a soma dos lançamentos válidos;
 * ganhos têm amount > 0 e gastos amount < 0. `idempotencyKey` impede conceder o mesmo ganho duas vezes.
 */
@Entity(
    tableName = "economy_entry",
    indices = [Index(value = ["idempotency_key"], unique = true)]
)
data class EconomyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "currency") val currency: String,
    @ColumnInfo(name = "amount") val amount: Int,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "provisional", defaultValue = "0") val provisional: Boolean = false,
    @ColumnInfo(name = "related_purchase_token") val relatedPurchaseToken: String? = null,
    @ColumnInfo(name = "granted_at") val grantedAt: Long,
    @ColumnInfo(name = "idempotency_key") val idempotencyKey: String? = null,
    @ColumnInfo(name = "checksum") val checksum: String
) {
    fun isValid() = IntegrityChecker.verify(
        checksum, currency, amount, source, provisional, relatedPurchaseToken, grantedAt, idempotencyKey
    )

    companion object {
        fun create(
            currency: String, amount: Int, source: String, provisional: Boolean,
            relatedPurchaseToken: String?, grantedAt: Long, idempotencyKey: String?
        ) = EconomyEntry(
            currency = currency, amount = amount, source = source, provisional = provisional,
            relatedPurchaseToken = relatedPurchaseToken, grantedAt = grantedAt, idempotencyKey = idempotencyKey,
            checksum = IntegrityChecker.sign(
                currency, amount, source, provisional, relatedPurchaseToken, grantedAt, idempotencyKey
            )
        )
    }
}
