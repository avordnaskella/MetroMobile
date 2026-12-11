package com.example.metroosmotr.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.metroosmotr.domain.model.Shift
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(
    name = "user_prefs"
)

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private val TOKEN_KEY =
            stringPreferencesKey("auth_token")

        private val REFRESH_TOKEN_KEY =
            stringPreferencesKey("refresh_token")

        private val USER_ID_KEY =
            stringPreferencesKey("user_id")

        private val USER_LOGIN_KEY =
            stringPreferencesKey("user_login")

        private val USER_ROLE_KEY =
            stringPreferencesKey("user_role")

        private val SHIFT_NAME_KEY =
            stringPreferencesKey("shift_name")

        private val SHIFT_TIME_KEY =
            stringPreferencesKey("shift_time")

        private val SHIFT_ID_KEY =
            stringPreferencesKey("shift_id")

        private val SHIFT_SECTION_ID_KEY =
            stringPreferencesKey("shift_section_id")

        private val SHIFT_INSPECTED_AT_KEY =
            stringPreferencesKey("shift_inspected_at")

        private val SHIFT_FOREMAN_ID_KEY =
            stringPreferencesKey("shift_foreman_id")

        private val SHIFT_MEMBER_IDS_KEY =
            stringPreferencesKey("shift_member_ids")

        private val DARK_THEME_KEY =
            booleanPreferencesKey("dark_theme")
    }

    // АВТОРИЗАЦИЯ

    val token: Flow<String?> =
        context.dataStore.data.map {
            it[TOKEN_KEY]
        }

    val refreshToken: Flow<String?> =
        context.dataStore.data.map {
            it[REFRESH_TOKEN_KEY]
        }

    val userId: Flow<String?> =
        context.dataStore.data.map {
            it[USER_ID_KEY]
        }

    val userLogin: Flow<String?> =
        context.dataStore.data.map {
            it[USER_LOGIN_KEY]
        }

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

    // СМЕНА

    val shiftName: Flow<String?> =
        context.dataStore.data.map {
            it[SHIFT_NAME_KEY]
        }

    val shiftTime: Flow<String?> =
        context.dataStore.data.map {
            it[SHIFT_TIME_KEY]
        }

    val shiftId: Flow<String?> =
        context.dataStore.data.map {
            it[SHIFT_ID_KEY]
        }

    val activeShift: Flow<Shift?> =
        context.dataStore.data.map { preferences ->

            val id = preferences[SHIFT_ID_KEY]
            val name = preferences[SHIFT_NAME_KEY]
            val sectionId =
                preferences[SHIFT_SECTION_ID_KEY]

            if (
                id.isNullOrBlank() ||
                name.isNullOrBlank() ||
                sectionId.isNullOrBlank()
            ) {
                null
            } else {

                val members =
                    preferences[SHIFT_MEMBER_IDS_KEY]
                        .orEmpty()
                        .split(",")
                        .filter { it.isNotBlank() }

                Shift(
                    id = id,
                    sectionName = name,
                    startTime =
                        preferences[SHIFT_TIME_KEY]
                            ?: "--:--",
                    teamSize = members.size,
                    isActive = true,
                    sectionId = sectionId,
                    inspectedAt =
                        preferences[SHIFT_INSPECTED_AT_KEY],
                    foremanId =
                        preferences[SHIFT_FOREMAN_ID_KEY],
                    memberIds = members
                )
            }
        }

    suspend fun saveActiveShift(shift: Shift) {

        require(!shift.sectionId.isNullOrBlank())

        context.dataStore.edit {
            it[SHIFT_ID_KEY] = shift.id
            it[SHIFT_NAME_KEY] = shift.sectionName
            it[SHIFT_TIME_KEY] = shift.startTime

            it[SHIFT_SECTION_ID_KEY] =
                requireNotNull(shift.sectionId)

            it[SHIFT_INSPECTED_AT_KEY] =
                shift.inspectedAt.orEmpty()

            it[SHIFT_FOREMAN_ID_KEY] =
                shift.foremanId.orEmpty()

            it[SHIFT_MEMBER_IDS_KEY] =
                shift.memberIds.joinToString(",")
        }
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
            it.remove(SHIFT_ID_KEY)
            it.remove(SHIFT_NAME_KEY)
            it.remove(SHIFT_TIME_KEY)
            it.remove(SHIFT_SECTION_ID_KEY)
            it.remove(SHIFT_INSPECTED_AT_KEY)
            it.remove(SHIFT_FOREMAN_ID_KEY)
            it.remove(SHIFT_MEMBER_IDS_KEY)
        }
    }

    // ТЕМА ПРИЛОЖЕНИЯ

    val darkTheme: Flow<Boolean> =
        context.dataStore.data.map {
            it[DARK_THEME_KEY] ?: false
        }

    suspend fun saveDarkTheme(enabled: Boolean) {
        context.dataStore.edit {
            it[DARK_THEME_KEY] = enabled
        }
    }
}