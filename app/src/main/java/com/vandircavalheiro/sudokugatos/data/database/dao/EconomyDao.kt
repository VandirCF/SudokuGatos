package com.vandircavalheiro.sudokugatos.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vandircavalheiro.sudokugatos.data.database.model.EconomyEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface EconomyDao {
    /** Retorna -1 quando a chave de idempotência já existe (ganho já concedido). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: EconomyEntry): Long

    @Update
    suspend fun update(entry: EconomyEntry)

    @Query("SELECT * FROM economy_entry WHERE currency = :currency ORDER BY id")
    suspend fun entries(currency: String): List<EconomyEntry>

    @Query("SELECT * FROM economy_entry WHERE currency = :currency ORDER BY id")
    fun entriesFlow(currency: String): Flow<List<EconomyEntry>>

    @Query("SELECT COUNT(*) FROM economy_entry WHERE idempotency_key = :key")
    suspend fun countByKey(key: String): Int

    @Query("DELETE FROM economy_entry")
    suspend fun clear()

    @Query("DELETE FROM economy_entry WHERE substr(idempotency_key, 1, length(:prefix)) = :prefix")
    suspend fun deleteByKeyPrefix(prefix: String)
}
