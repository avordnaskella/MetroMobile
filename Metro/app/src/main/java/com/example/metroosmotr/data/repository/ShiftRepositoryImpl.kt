package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.local.dao.DefectDao
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ShiftRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShiftRepositoryImpl @Inject constructor(
    private val prefs: UserPreferences,
    private val defectDao: DefectDao
) : ShiftRepository {

    override fun observeActiveShift(): Flow<Shift?> {
        // Берем название и время из DataStore
        return combine(prefs.shiftName, prefs.shiftTime) { name, time ->
            if (name != null) {
                Shift(
                    id = "shift_active",
                    sectionName = name,
                    startTime = time ?: "--:--", // Подставляем реальное время
                    teamSize = 5,
                    isActive = true
                )
            } else null
        }
    }

    override suspend fun startShift(shift: Shift) {
        prefs.saveShift(shift.sectionName)
        prefs.saveShiftTime(shift.startTime) // Сохраняем время открытия
    }

    override suspend fun closeShift(shiftId: String) {
        prefs.clearShift()
        defectDao.clearAll()
    }
}