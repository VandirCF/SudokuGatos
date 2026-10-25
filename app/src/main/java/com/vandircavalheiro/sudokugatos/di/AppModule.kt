package com.vandircavalheiro.sudokugatos.di

import android.app.Application
import android.content.Context
import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.data.database.dao.BoardDao
import com.vandircavalheiro.sudokugatos.data.database.dao.EconomyDao
import com.vandircavalheiro.sudokugatos.data.database.dao.FolderDao
import com.vandircavalheiro.sudokugatos.data.database.dao.RetentionDao
import com.vandircavalheiro.sudokugatos.data.database.dao.RecordDao
import com.vandircavalheiro.sudokugatos.data.database.dao.SavedGameDao
import com.vandircavalheiro.sudokugatos.data.database.repository.BoardRepositoryImpl
import com.vandircavalheiro.sudokugatos.data.database.repository.DatabaseRepositoryImpl
import com.vandircavalheiro.sudokugatos.data.database.repository.FolderRepositoryImpl
import com.vandircavalheiro.sudokugatos.data.database.repository.RecordRepositoryImpl
import com.vandircavalheiro.sudokugatos.data.database.repository.SavedGameRepositoryImpl
import com.vandircavalheiro.sudokugatos.data.datastore.AppSettingsManager
import com.vandircavalheiro.sudokugatos.data.datastore.ThemeSettingsManager
import com.vandircavalheiro.sudokugatos.domain.repository.BoardRepository
import com.vandircavalheiro.sudokugatos.domain.repository.DatabaseRepository
import com.vandircavalheiro.sudokugatos.domain.repository.FolderRepository
import com.vandircavalheiro.sudokugatos.domain.repository.RecordRepository
import com.vandircavalheiro.sudokugatos.domain.repository.SavedGameRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
class AppModule {

    @Provides
    @Singleton
    fun provideDatabaseRepository(appDatabase: AppDatabase): DatabaseRepository
        = DatabaseRepositoryImpl(appDatabase)

    @Provides
    @Singleton
    fun provideFolderRepository(folderDao: FolderDao): FolderRepository
        = FolderRepositoryImpl(folderDao)

    @Provides
    @Singleton
    fun provideFolderDao(appDatabase: AppDatabase): FolderDao = appDatabase.folderDao()

    @Singleton
    @Provides
    fun provideRecordRepository(recordDao: RecordDao): RecordRepository =
        RecordRepositoryImpl(recordDao)

    @Singleton
    @Provides
    fun provideRecordDao(appDatabase: AppDatabase): RecordDao = appDatabase.recordDao()

    @Singleton
    @Provides
    fun provideBoardRepository(boardDao: BoardDao): BoardRepository = BoardRepositoryImpl(boardDao)

    @Singleton
    @Provides
    fun provideBoardDao(appDatabase: AppDatabase): BoardDao = appDatabase.boardDao()


    @Singleton
    @Provides
    fun provideSavedGameRepository(savedGameDao: SavedGameDao): SavedGameRepository =
        SavedGameRepositoryImpl(savedGameDao)

    @Singleton
    @Provides
    fun provideSavedGameDao(appDatabase: AppDatabase): SavedGameDao = appDatabase.savedGameDao()


    @Provides
    @Singleton
    fun provideAppSettingsManager(@ApplicationContext context: Context) =
        AppSettingsManager(context)

    @Provides
    @Singleton
    fun provideThemeSettingsManager(@ApplicationContext context: Context) =
        ThemeSettingsManager(context)

    @Singleton
    @Provides
    fun provideEconomyDao(appDatabase: AppDatabase): EconomyDao = appDatabase.economyDao()

    @Singleton
    @Provides
    fun provideRetentionDao(appDatabase: AppDatabase): RetentionDao = appDatabase.retentionDao()

    @Singleton
    @Provides
    fun provideAppDatabase(app: Application): AppDatabase = AppDatabase.getInstance(context = app)
}
