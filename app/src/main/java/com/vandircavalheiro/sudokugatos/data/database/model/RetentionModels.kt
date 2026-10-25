package com.vandircavalheiro.sudokugatos.data.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.vandircavalheiro.sudokugatos.core.security.IntegrityChecker

/** Selo de Patinha: no máximo um por (dia, missão). Sempre permanente (B4). */
@Entity(
    tableName = "paw_seal",
    indices = [Index(value = ["day", "mission_id"], unique = true), Index(value = ["month"])]
)
data class PawSeal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Dia no formato ISO (yyyy-MM-dd), pelo TimeGuard. */
    @ColumnInfo(name = "day") val day: String,
    /** Mês no formato yyyy-MM. */
    @ColumnInfo(name = "month") val month: String,
    @ColumnInfo(name = "mission_id") val missionId: String,
    @ColumnInfo(name = "source") val source: String = "monthly_challenge",
    @ColumnInfo(name = "provisional", defaultValue = "0") val provisional: Boolean = false,
    @ColumnInfo(name = "granted_at") val grantedAt: Long,
    @ColumnInfo(name = "checksum") val checksum: String
) {
    fun isValid() = IntegrityChecker.verify(checksum, day, month, missionId, source, provisional, grantedAt)

    companion object {
        fun create(day: String, month: String, missionId: String, grantedAt: Long) = PawSeal(
            day = day, month = month, missionId = missionId, grantedAt = grantedAt,
            checksum = IntegrityChecker.sign(day, month, missionId, "monthly_challenge", false, grantedAt)
        )
    }
}

/** Figurinha conquistada: uma por mês/id. A brilhante substitui a normal. Nunca revertida. */
@Entity(tableName = "sticker_award")
data class StickerAward(
    @PrimaryKey @ColumnInfo(name = "sticker_id") val stickerId: String,
    @ColumnInfo(name = "shiny") val shiny: Boolean,
    @ColumnInfo(name = "source") val source: String = "monthly_challenge",
    @ColumnInfo(name = "provisional", defaultValue = "0") val provisional: Boolean = false,
    @ColumnInfo(name = "granted_at") val grantedAt: Long,
    @ColumnInfo(name = "checksum") val checksum: String
) {
    fun isValid() = IntegrityChecker.verify(checksum, stickerId, shiny, source, provisional, grantedAt)

    companion object {
        fun create(stickerId: String, shiny: Boolean, grantedAt: Long) = StickerAward(
            stickerId = stickerId, shiny = shiny, grantedAt = grantedAt,
            checksum = IntegrityChecker.sign(stickerId, shiny, "monthly_challenge", false, grantedAt)
        )
    }
}

/** Recompensa do Álbum já recebida (6 figurinhas, 12 figurinhas, 12 brilhantes). */
@Entity(tableName = "album_reward")
data class AlbumReward(
    @PrimaryKey @ColumnInfo(name = "reward_id") val rewardId: String,
    @ColumnInfo(name = "source") val source: String = "album_reward",
    @ColumnInfo(name = "provisional", defaultValue = "0") val provisional: Boolean = false,
    @ColumnInfo(name = "granted_at") val grantedAt: Long,
    @ColumnInfo(name = "checksum") val checksum: String
) {
    fun isValid() = IntegrityChecker.verify(checksum, rewardId, source, provisional, grantedAt)

    companion object {
        fun create(rewardId: String, grantedAt: Long) = AlbumReward(
            rewardId = rewardId, grantedAt = grantedAt,
            checksum = IntegrityChecker.sign(rewardId, "album_reward", false, grantedAt)
        )
    }
}
