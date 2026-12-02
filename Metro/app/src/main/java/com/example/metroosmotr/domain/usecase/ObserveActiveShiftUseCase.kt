package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ShiftRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Сценарий использования: отслеживание активной смены.
 */
class ObserveActiveShiftUseCase @Inject constructor(
    private val repository: ShiftRepository
) {
    operator fun invoke(): Flow<Shift?> = repository.observeActiveShift()
}