package com.vandircavalheiro.sudokugatos.data.database.repository

import com.vandircavalheiro.sudokugatos.data.database.AppDatabase
import com.vandircavalheiro.sudokugatos.domain.repository.DatabaseRepository
import kotlinx.coroutines.runBlocking

class DatabaseRepositoryImpl(
    private val appDatabase: AppDatabase
) : DatabaseRepository {
    /**
     * Completely resets database. Clearing all tables and primary key sequence
     */
    override suspend fun resetDb() {
        appDatabase.runInTransaction {
            runBlocking {
                appDatabase.clearAllTables()
                appDatabase.databaseDao().clearPrimaryKeyIndex()
            }
        }
    }
}