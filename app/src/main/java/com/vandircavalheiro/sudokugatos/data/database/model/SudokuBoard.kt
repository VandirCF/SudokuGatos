package com.vandircavalheiro.sudokugatos.data.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import com.vandircavalheiro.sudokugatos.core.qqwing.GameType
import com.vandircavalheiro.sudokugatos.core.qqwing.models.RatingMetadata
import com.vandircavalheiro.sudokugatos.data.backup.serializer.RatingMetadataSerializer
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "board",
    foreignKeys = [
        ForeignKey(
            onDelete = ForeignKey.CASCADE,
            entity = Folder::class,
            parentColumns = arrayOf("uid"),
            childColumns = arrayOf("folder_id")
        )
    ]
)
data class SudokuBoard(
    @PrimaryKey(autoGenerate = true) val uid: Long,
    @ColumnInfo(name = "initial_board") val initialBoard: String,
    @ColumnInfo(name = "solved_board") val solvedBoard: String,
    @ColumnInfo(name = "difficulty") val difficulty: GameDifficulty,
    @ColumnInfo(name = "type") val type: GameType,
    @ColumnInfo(name = "folder_id", defaultValue = "null") val folderId: Long? = null,
    @ColumnInfo(name = "killer_cages", defaultValue = "null") val killerCages: String? = null,
    @Serializable(with = RatingMetadataSerializer::class)
    @ColumnInfo(name = "rating_metadata", defaultValue = "null")
    val ratingMetadata: RatingMetadata? = null
)
