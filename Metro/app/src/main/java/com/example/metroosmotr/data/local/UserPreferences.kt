package com.example.metroosmotr.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

// Создаем DataStore (имя файла "user_prefs")
val Context.dataStore by preferencesDataStore(name = "user_prefs")

class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val TOKEN_KEY = stringPreferencesKey("auth_token")
        val SHIFT_NAME_KEY = stringPreferencesKey("shift_name")
    }

    // Читаем токен
    val token: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[TOKEN_KEY] }

    // Сохраняем токен
    suspend fun saveToken(token: String) {
        context.dataStore.edit { prefs ->
            prefs[TOKEN_KEY] = token
        }
    }

    // Удаляем токен
    suspend fun clearToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(TOKEN_KEY)
        }
    }

    // Получаем название смены. Если пусто, значит смена закрыта.
    val shiftName: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[SHIFT_NAME_KEY] }

    // Сохраняем смену (при открытии)
    suspend fun saveShift(name: String) {
        context.dataStore.edit { prefs ->
            prefs[SHIFT_NAME_KEY] = name
        }
    }

    // Удаляем смену (при закрытии)
    suspend fun clearShift() {
        context.dataStore.edit { prefs ->
            prefs.remove(SHIFT_NAME_KEY)
        }
    }
}