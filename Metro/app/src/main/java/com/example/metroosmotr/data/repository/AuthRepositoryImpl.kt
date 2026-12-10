package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.data.remote.dto.LoginRequestDto
import com.example.metroosmotr.data.remote.dto.RefreshRequestDto
import com.example.metroosmotr.di.NetworkModule
import com.example.metroosmotr.domain.repository.AuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: MetroApiService,
    private val prefs: UserPreferences
) : AuthRepository {

    // Вход по логину и паролю.
    override suspend fun login(
        login: String,
        password: String
    ) {
        NetworkModule.sessionMutex.withLock {

            val response = api.login(
                LoginRequestDto(login, password)
            )

            NetworkModule.saveSession(
                prefs,
                response
            )
        }
    }

    // Восстановление сохранённой сессии.
    // Используется при входе по отпечатку.
    override suspend fun refreshSession() {
        NetworkModule.sessionMutex.withLock {

            val refreshToken = prefs.refreshToken.first()

            if (refreshToken.isNullOrBlank()) {
                error("Сохранённая сессия отсутствует")
            }

            val response = api.refresh(
                RefreshRequestDto(refreshToken)
            )

            // Сохраняем новую пару токенов,
            // поскольку refreshToken одноразовый.
            NetworkModule.saveSession(
                prefs,
                response
            )
        }
    }

    // Выход из аккаунта.
    override suspend fun logout() {
        NetworkModule.sessionMutex.withLock {

            NetworkModule.setToken(null)

            prefs.clearToken()
        }
    }

    // Получение логина текущего пользователя.
    override suspend fun getCurrentUser(): String? {
        return prefs.userLogin.first()
    }
}