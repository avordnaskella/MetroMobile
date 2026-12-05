package com.example.metroosmotr.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.repository.AuthRepository
import com.example.metroosmotr.domain.usecase.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val prefs: UserPreferences,
    private val loginUseCase: LoginUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> =
        _isLoading.asStateFlow()

    fun login(
        role: String,
        login: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        if (_isLoading.value) return

        viewModelScope.launch {
            _error.value = null

            if (login.isBlank() || password.isBlank()) {
                _error.value = "Введите логин и пароль"
                return@launch
            }

            _isLoading.value = true

            try {
                loginUseCase(
                    login.trim(),
                    password
                ).getOrThrow()

                val serverRole = prefs.userRole.first()

                if (serverRole != role) {
                    authRepository.logout()

                    _error.value =
                        "У пользователя нет выбранной роли или она выбрана неправильно"

                    return@launch
                }

                onSuccess()

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                _error.value = when (e.code()) {
                    400, 401 -> "Неверный логин или пароль"
                    403 -> "Доступ запрещён"
                    422 -> "Некорректные данные"
                    500, 502, 503 ->
                        "Ошибка сервера. Попробуйте позже"

                    else -> "Ошибка сервера: ${e.code()}"
                }

            } catch (e: SocketTimeoutException) {
                _error.value =
                    "Сервер долго не отвечает. Повторите попытку"

            } catch (e: IOException) {
                _error.value =
                    "Нет подключения к серверу"

            } catch (e: Exception) {
                _error.value =
                    "Не удалось выполнить вход"

            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loginWithBiometrics(
        onSuccess: () -> Unit
    ) {
        if (_isLoading.value) return

        viewModelScope.launch {
            _error.value = null
            _isLoading.value = true

            try {
                val refreshToken = prefs.refreshToken.first()
                val userId = prefs.userId.first()

                if (
                    refreshToken.isNullOrBlank() ||
                    userId.isNullOrBlank()
                ) {
                    _error.value =
                        "Сначала войдите по логину и паролю"

                    return@launch
                }

                authRepository.refreshSession()

                onSuccess()

            } catch (e: CancellationException) {
                throw e

            } catch (e: HttpException) {
                when (e.code()) {
                    401, 403 -> {
                        authRepository.logout()

                        _error.value =
                            "Сессия истекла. Войдите по логину и паролю"
                    }

                    else -> {
                        _error.value =
                            "Ошибка сервера: ${e.code()}"
                    }
                }

            } catch (e: SocketTimeoutException) {
                _error.value =
                    "Сервер долго не отвечает. Повторите попытку"

            } catch (e: IOException) {
                _error.value =
                    "Нет подключения к серверу"

            } catch (e: Exception) {
                _error.value =
                    "Не удалось восстановить сессию"

            } finally {
                _isLoading.value = false
            }
        }
    }
}