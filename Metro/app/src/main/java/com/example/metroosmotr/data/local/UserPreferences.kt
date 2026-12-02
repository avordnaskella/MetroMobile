package com.example.metroosmotr.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

val Context.dataStore by preferencesDataStore(name = "user_prefs")
/**
 * Класс для управления пользовательскими настройками и токенами через DataStore.
 * Обеспечивает безопасное и асинхронное хранение данных (токен, роль, смена).
 */
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val TOKEN_KEY = stringPreferencesKey("auth_token")
        val SHIFT_NAME_KEY = stringPreferencesKey("shift_name")
        val SHIFT_TIME_KEY = stringPreferencesKey("shift_time") // <-- Добавили
        val USER_ROLE_KEY = stringPreferencesKey("user_role")
    }

    val token: Flow<String?> = context.dataStore.data.map { it[TOKEN_KEY] }
    suspend fun saveToken(token: String) { context.dataStore.edit { it[TOKEN_KEY] = token } }

    val shiftName: Flow<String?> = context.dataStore.data.map { it[SHIFT_NAME_KEY] }
    val shiftTime: Flow<String?> = context.dataStore.data.map { it[SHIFT_TIME_KEY] }

    suspend fun saveShift(name: String) { context.dataStore.edit { it[SHIFT_NAME_KEY] = name } }
    suspend fun saveShiftTime(time: String) { context.dataStore.edit { it[SHIFT_TIME_KEY] = time } }

    suspend fun clearShift() {
        context.dataStore.edit { prefs ->
            prefs.remove(SHIFT_NAME_KEY)
            prefs.remove(SHIFT_TIME_KEY)
        }
    }
    suspend fun clearToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(TOKEN_KEY)
        }
    }

    val userRole: Flow<String> = context.dataStore.data.map { it[USER_ROLE_KEY] ?: "WORKER" }
    suspend fun saveRole(role: String) { context.dataStore.edit { it[USER_ROLE_KEY] = role } }
}