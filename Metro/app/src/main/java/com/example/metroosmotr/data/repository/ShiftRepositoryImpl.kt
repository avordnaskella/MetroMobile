package com.example.metroosmotr.data.repository

import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ShiftRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShiftRepositoryImpl @Inject constructor() : ShiftRepository {

    // Используем MutableStateFlow, чтобы UI видел изменения
    private val _shift = MutableStateFlow<Shift?>(
        Shift(
            id = "shift_1",
            sectionName = "Перегон А — Б",
            startTime = "22:00",
            teamSize = 5,
            isActive = true
        )
    )

    override fun observeActiveShift(): Flow<Shift?> = _shift.asStateFlow()

    override suspend fun startShift(shift: Shift) {
        _shift.value = shift
    }

    override suspend fun closeShift(shiftId: String) {
        // При закрытии смены делаем её null (или меняем статус)
        _shift.value = null
    }
}