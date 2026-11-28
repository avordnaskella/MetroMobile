package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.data.remote.dto.LoginRequestDto
import com.example.metroosmotr.di.NetworkModule
import com.example.metroosmotr.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: MetroApiService,
    private val prefs: UserPreferences
) : AuthRepository {

    override suspend fun login(login: String, password: String) {
        // 1. Отправляем логин и пароль на сервер Render
        val response = api.login(LoginRequestDto(login, password))

        // 2. Передаем токен в NetworkModule (чтобы AuthInterceptor его подставлял)
        NetworkModule.setToken(response.accessToken)

        // 3. Сохраняем токен в DataStore (чтобы не потерялся)
        prefs.saveToken(response.accessToken)
    }

    override suspend fun logout() {
        NetworkModule.setToken(null)
        prefs.clearToken()
    }

    override suspend fun getCurrentUser(): String? {
        return "ivanov" // Заглушка для отображения имени
    }
}