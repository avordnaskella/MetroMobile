package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.repository.DefectWriter
import javax.inject.Inject
/**
 * Сценарий использования: создание новой неисправности.
 * Включает в себя валидацию пикета и сохранение записи в локальную базу.
 */
class CreateDefectUseCase @Inject constructor(
    private val writer: DefectWriter,
    private val validatePicket: ValidatePicketUseCase,
) {
    suspend operator fun invoke(defect: Defect): Result<Unit> {
        // валидация пикета
        validatePicket(defect.sectionId, defect.picket).onFailure {
            return Result.failure(it)
        }

        // cохранение локально со статусом "Ожидает отправки"
        return try {
            writer.saveDefect(defect)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
