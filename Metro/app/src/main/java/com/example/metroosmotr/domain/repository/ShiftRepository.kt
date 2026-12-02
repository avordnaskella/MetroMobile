package com.example.metroosmotr.domain.repository

import com.example.metroosmotr.domain.model.Shift
import kotlinx.coroutines.flow.Flow

/**
 * Интерфейс для управления сменами осмотра.
 */
interface ShiftRepository {
    fun observeActiveShift(): Flow<Shift?>
    suspend fun startShift(shift: Shift)
    suspend fun closeShift(shiftId: String)
}