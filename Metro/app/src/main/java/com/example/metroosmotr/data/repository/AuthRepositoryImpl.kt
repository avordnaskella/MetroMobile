package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.data.remote.dto.LoginRequestDto
import com.example.metroosmotr.data.remote.dto.RefreshRequestDto
import com.example.metroosmotr.data.remote.dto.TokenPairDto
import com.example.metroosmotr.di.NetworkModule
import com.example.metroosmotr.domain.repository.AuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: MetroApiService,
    private val prefs: UserPreferences
) : AuthRepository {

    private val sessionMutex = Mutex()

    override suspend fun login(
        login: String,
        password: String
    ) {
        sessionMutex.withLock {
            val response = api.login(
                LoginRequestDto(login, password)
            )

            saveSession(response)
        }
    }

    override suspend fun refreshSession() {
        sessionMutex.withLock {
            val refreshToken = prefs.refreshToken.first()

            if (refreshToken.isNullOrBlank()) {
                error("Сохранённая сессия отсутствует")
            }

            val response = api.refresh(
                RefreshRequestDto(refreshToken)
            )

            saveSession(response)
        }
    }

    private suspend fun saveSession(
        response: TokenPairDto
    ) {
        val user = response.user
            ?: error("Сервер не вернул данные пользователя")

        prefs.saveSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = user.id,
            login = user.login,
            role = user.role
        )

        NetworkModule.setToken(response.accessToken)
    }

    override suspend fun logout() {
        sessionMutex.withLock {
            NetworkModule.setToken(null)
            prefs.clearToken()
        }
    }

    override suspend fun getCurrentUser(): String? {
        return prefs.userLogin.first()
    }
}