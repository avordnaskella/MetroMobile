package com.example.metroosmotr.domain.repository

/**
 * Интерфейс репозитория для управления
 * авторизацией пользователя.
 */
interface AuthRepository {

    suspend fun login(
        login: String,
        password: String
    )

    suspend fun refreshSession()

    suspend fun logout()

    suspend fun getCurrentUser(): String?
}