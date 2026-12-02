package com.example.metroosmotr.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
/**
 * ViewModel для экрана авторизации.
 * Управляет состоянием входа, проверкой ролей и сохранением токена.
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val prefs: UserPreferences
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loginLocally(role: String, login: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null

            if (login.isBlank() || password.isBlank()) {
                _error.value = "Введите логин и пароль"
                return@launch
            }

            kotlinx.coroutines.delay(500) // Имитация запроса

            // ПРОВЕРКА РОЛЕЙ
            val correctRole = when (login) {
                "ivanov" -> "WORKER"
                "petrov" -> "FOREMAN"
                "sidorov" -> "DISPATCHER"
                else -> null
            }

            if (correctRole == null) {
                _error.value = "Пользователь не найден"
            } else if (correctRole != role) {
                _error.value = "У пользователя $login нет роли, которую вы выбрали"
            } else {
                // Успех
                prefs.saveToken("dummy_token_for_demo")
                prefs.saveRole(role)
                onSuccess()
            }
        }
    }

    // Биометрия пускает без пароля, но роль берет из выбранного списка
    fun loginWithBiometrics(role: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            prefs.saveToken("biometric_token_for_demo")
            prefs.saveRole(role)
            onSuccess()
        }
    }
}