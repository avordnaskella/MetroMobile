package com.example.metroosmotr.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import androidx.datastore.preferences.core.booleanPreferencesKey

val Context.dataStore by preferencesDataStore(
    name = "user_prefs"
)

class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val DARK_THEME_KEY = booleanPreferencesKey("dark_theme")
        val TOKEN_KEY =
            stringPreferencesKey("auth_token")

        val REFRESH_TOKEN_KEY =
            stringPreferencesKey("refresh_token")

        val USER_ID_KEY =
            stringPreferencesKey("user_id")

        val USER_LOGIN_KEY =
            stringPreferencesKey("user_login")

        val USER_ROLE_KEY =
            stringPreferencesKey("user_role")

        val SHIFT_NAME_KEY =
            stringPreferencesKey("shift_name")

        val SHIFT_TIME_KEY =
            stringPreferencesKey("shift_time")
    }
    // Выбранная тема приложения.
// По умолчанию используется светлая тема.
    val darkTheme: Flow<Boolean> =
        context.dataStore.data.map {
            it[DARK_THEME_KEY] ?: false
        }

    // Сохранение выбранной темы.
    suspend fun saveDarkTheme(enabled: Boolean) {
        context.dataStore.edit {
            it[DARK_THEME_KEY] = enabled
        }
    }

    val token: Flow<String?> =
        context.dataStore.data.map { it[TOKEN_KEY] }

    val refreshToken: Flow<String?> =
        context.dataStore.data.map { it[REFRESH_TOKEN_KEY] }

    val userId: Flow<String?> =
        context.dataStore.data.map { it[USER_ID_KEY] }

    val userLogin: Flow<String?> =
        context.dataStore.data.map { it[USER_LOGIN_KEY] }

    val userRole: Flow<String> =
        context.dataStore.data.map {
            it[USER_ROLE_KEY] ?: "WORKER"
        }

    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        login: String,
        role: String
    ) {
        context.dataStore.edit {
            it[TOKEN_KEY] = accessToken
            it[REFRESH_TOKEN_KEY] = refreshToken
            it[USER_ID_KEY] = userId
            it[USER_LOGIN_KEY] = login
            it[USER_ROLE_KEY] = role
        }
    }

    suspend fun saveToken(token: String) {
        context.dataStore.edit {
            it[TOKEN_KEY] = token
        }
    }

    suspend fun saveRole(role: String) {
        context.dataStore.edit {
            it[USER_ROLE_KEY] = role
        }
    }

    suspend fun clearToken() {
        context.dataStore.edit {
            it.remove(TOKEN_KEY)
            it.remove(REFRESH_TOKEN_KEY)
            it.remove(USER_ID_KEY)
            it.remove(USER_LOGIN_KEY)
            it.remove(USER_ROLE_KEY)
        }
    }

    val shiftName: Flow<String?> =
        context.dataStore.data.map {
            it[SHIFT_NAME_KEY]
        }

    val shiftTime: Flow<String?> =
        context.dataStore.data.map {
            it[SHIFT_TIME_KEY]
        }

    suspend fun saveShift(name: String) {
        context.dataStore.edit {
            it[SHIFT_NAME_KEY] = name
        }
    }

    suspend fun saveShiftTime(time: String) {
        context.dataStore.edit {
            it[SHIFT_TIME_KEY] = time
        }
    }

    suspend fun clearShift() {
        context.dataStore.edit {
            it.remove(SHIFT_NAME_KEY)
            it.remove(SHIFT_TIME_KEY)
        }
    }
}