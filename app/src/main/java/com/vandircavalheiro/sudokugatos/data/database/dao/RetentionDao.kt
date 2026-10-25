package com.vandircavalheiro.sudokugatos.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vandircavalheiro.sudokugatos.data.database.model.AlbumReward
import com.vandircavalheiro.sudokugatos.data.database.model.PawSeal
import com.vandircavalheiro.sudokugatos.data.database.model.StickerAward
import kotlinx.coroutines.flow.Flow

@Dao
interface RetentionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPaw(paw: PawSeal): Long

    @Query("SELECT * FROM paw_seal WHERE month = :month ORDER BY day, mission_id")
    fun pawsOfMonth(month: String): Flow<List<PawSeal>>

    @Query("SELECT * FROM paw_seal WHERE month = :month ORDER BY day, mission_id")
    suspend fun pawsOfMonthNow(month: String): List<PawSeal>

    @Query("SELECT * FROM paw_seal ORDER BY day, mission_id")
    suspend fun allPaws(): List<PawSeal>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSticker(award: StickerAward): Long

    @Query("UPDATE sticker_award SET shiny = 1, granted_at = :grantedAt, checksum = :checksum WHERE sticker_id = :id AND shiny = 0")
    suspend fun upgradeSticker(id: String, grantedAt: Long, checksum: String): Int

    @Query("SELECT * FROM sticker_award WHERE sticker_id = :id")
    suspend fun sticker(id: String): StickerAward?

    @Query("SELECT * FROM sticker_award ORDER BY sticker_id")
    fun stickersFlow(): Flow<List<StickerAward>>

    @Query("SELECT * FROM sticker_award ORDER BY sticker_id")
    suspend fun allStickers(): List<StickerAward>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlbumReward(reward: AlbumReward): Long

    @Query("SELECT * FROM album_reward ORDER BY reward_id")
    suspend fun allAlbumRewards(): List<AlbumReward>

    @Query("SELECT * FROM album_reward ORDER BY reward_id")
    fun albumRewardsFlow(): Flow<List<AlbumReward>>

    @Query("DELETE FROM paw_seal")
    suspend fun clearPaws()

    @Query("DELETE FROM sticker_award")
    suspend fun clearStickers()

    @Query("DELETE FROM album_reward")
    suspend fun clearAlbumRewards()
}
