package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ShiftRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShiftRepositoryImpl @Inject constructor(
    private val prefs: UserPreferences // <-- Внедряем DataStore
) : ShiftRepository {

    override fun observeActiveShift(): Flow<Shift?> {
        return prefs.shiftName.map { name ->
            if (name != null) {
                Shift(
                    id = "shift_active",
                    sectionName = name,
                    startTime = "22:00",
                    teamSize = 5,
                    isActive = true
                )
            } else {
                null // Смена закрыта
            }
        }
    }

    override suspend fun startShift(shift: Shift) {
        prefs.saveShift(shift.sectionName) // Сохраняем в DataStore
    }

    override suspend fun closeShift(shiftId: String) {
        prefs.clearShift() // Удаляем из DataStore
    }
}