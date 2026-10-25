package com.vandircavalheiro.sudokugatos.data.database

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vandircavalheiro.sudokugatos.data.database.converters.DurationConverter
import com.vandircavalheiro.sudokugatos.data.database.converters.GameDifficultyConverter
import com.vandircavalheiro.sudokugatos.data.database.converters.GameTypeConverter
import com.vandircavalheiro.sudokugatos.data.database.converters.RatingMetadataConverter
import com.vandircavalheiro.sudokugatos.data.database.converters.ZonedDateTimeConverter
import com.vandircavalheiro.sudokugatos.data.database.dao.BoardDao
import com.vandircavalheiro.sudokugatos.data.database.dao.DatabaseDao
import com.vandircavalheiro.sudokugatos.data.database.dao.EconomyDao
import com.vandircavalheiro.sudokugatos.data.database.dao.RetentionDao
import com.vandircavalheiro.sudokugatos.data.database.dao.FolderDao
import com.vandircavalheiro.sudokugatos.data.database.dao.RecordDao
import com.vandircavalheiro.sudokugatos.data.database.dao.SavedGameDao
import com.vandircavalheiro.sudokugatos.data.database.model.AlbumReward
import com.vandircavalheiro.sudokugatos.data.database.model.EconomyEntry
import com.vandircavalheiro.sudokugatos.data.database.model.Folder
import com.vandircavalheiro.sudokugatos.data.database.model.PawSeal
import com.vandircavalheiro.sudokugatos.data.database.model.Record
import com.vandircavalheiro.sudokugatos.data.database.model.SavedGame
import com.vandircavalheiro.sudokugatos.data.database.model.StickerAward
import com.vandircavalheiro.sudokugatos.data.database.model.SudokuBoard

@Database(
    entities = [
        Record::class, SudokuBoard::class, SavedGame::class, Folder::class,
        EconomyEntry::class, PawSeal::class, StickerAward::class, AlbumReward::class
    ],
    version = 8,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 7, to = 8)
    ]
)
@TypeConverters(
    DurationConverter::class,
    ZonedDateTimeConverter::class,
    GameDifficultyConverter::class,
    GameTypeConverter::class,
    RatingMetadataConverter::class
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao
    abstract fun boardDao(): BoardDao
    abstract fun savedGameDao(): SavedGameDao

    abstract fun folderDao(): FolderDao

    abstract  fun databaseDao(): DatabaseDao

    abstract fun economyDao(): EconomyDao

    abstract fun retentionDao(): RetentionDao

    companion object {
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE board ADD COLUMN rating_metadata TEXT DEFAULT null")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            if (INSTANCE == null) {
                INSTANCE = Room.databaseBuilder(
                    context,
                    AppDatabase::class.java,
                    "main_database"
                ).addMigrations(MIGRATION_6_7).build()
            }

            return INSTANCE as AppDatabase
        }
    }
}
