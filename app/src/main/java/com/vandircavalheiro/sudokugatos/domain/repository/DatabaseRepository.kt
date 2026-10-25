package com.vandircavalheiro.sudokugatos.domain.repository

interface DatabaseRepository {
    suspend fun resetDb()
}