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

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val prefs: UserPreferences
) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loginLocally(role: String, login: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null

            // 1. Проверка на пустоту
            if (login.isBlank() || password.isBlank()) {
                _error.value = "Введите логин и пароль"
                return@launch
            }

            // 2. Имитация запроса к серверу
            kotlinx.coroutines.delay(1000)

            // 3. Проверка на "правильность" (для демо)
            if (login == "ivanov" && password == "S3cret!pass") {
                prefs.saveToken("dummy_token_for_demo")
                prefs.saveRole(role)
                onSuccess()
            } else {
                _error.value = "Неверный логин или пароль"
            }
        }
    }

    fun loginWithBiometrics(role: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            prefs.saveToken("biometric_token_for_demo")
            prefs.saveRole(role)
            onSuccess()
        }
    }
}