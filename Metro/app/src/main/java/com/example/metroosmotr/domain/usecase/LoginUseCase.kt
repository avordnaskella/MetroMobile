package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        login: String,
        password: String
    ): Result<Unit> {
        return try {
            authRepository.login(login, password)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}