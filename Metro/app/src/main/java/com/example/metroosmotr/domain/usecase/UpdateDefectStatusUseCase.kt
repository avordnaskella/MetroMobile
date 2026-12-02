package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.repository.DefectWriter
import javax.inject.Inject

/**
 * Сценарий использования: изменение статуса неисправности.
 * Содержит логику проверки допустимых переходов (бизнес-правила).
 */
class UpdateDefectStatusUseCase @Inject constructor( // <-- И ЭТО
    private val writer: DefectWriter
) {
    suspend operator fun invoke(
        defectId: String,
        currentStatus: DefectStatus,
        newStatus: DefectStatus
    ): Result<Unit> {
        // Проверка допустимых переходов (из ТЗ)
        val isValid = when (currentStatus) {
            DefectStatus.NEW -> newStatus == DefectStatus.IN_PROGRESS
            DefectStatus.IN_PROGRESS -> newStatus == DefectStatus.FIXED
            DefectStatus.FIXED -> newStatus == DefectStatus.VERIFIED || newStatus == DefectStatus.IN_PROGRESS
            DefectStatus.VERIFIED -> false
        }

        if (!isValid) {
            return Result.failure(IllegalStateException("Недопустимый переход статуса"))
        }

        return try {
            writer.updateStatus(defectId, newStatus)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}