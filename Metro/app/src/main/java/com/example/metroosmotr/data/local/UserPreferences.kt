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

class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val TOKEN_KEY = stringPreferencesKey("auth_token")
        val SHIFT_NAME_KEY = stringPreferencesKey("shift_name")
        val USER_ROLE_KEY = stringPreferencesKey("user_role")
    }


    val token: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[TOKEN_KEY] }

    suspend fun saveToken(token: String) {
        context.dataStore.edit { prefs -> prefs[TOKEN_KEY] = token }
    }

    suspend fun clearToken() {
        context.dataStore.edit { prefs -> prefs.remove(TOKEN_KEY) }
    }

    // --- СМЕНА ---
    val shiftName: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[SHIFT_NAME_KEY] }

    suspend fun saveShift(name: String) {
        context.dataStore.edit { prefs -> prefs[SHIFT_NAME_KEY] = name }
    }

    suspend fun clearShift() {
        context.dataStore.edit { prefs -> prefs.remove(SHIFT_NAME_KEY) }
    }


    val userRole: Flow<String> = context.dataStore.data
        .map { prefs -> prefs[USER_ROLE_KEY] ?: "WORKER" }


    suspend fun saveRole(role: String) {
        context.dataStore.edit { prefs -> prefs[USER_ROLE_KEY] = role }
    }
}