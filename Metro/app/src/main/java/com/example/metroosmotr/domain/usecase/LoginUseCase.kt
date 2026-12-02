package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.repository.AuthRepository
/**
 * Сценарий использования: авторизация пользователя в системе.
 */
class LoginUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(
        login: String,
        password: String,
    ): Result<Unit> =
        try {
            authRepository.login(login, password)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
}
