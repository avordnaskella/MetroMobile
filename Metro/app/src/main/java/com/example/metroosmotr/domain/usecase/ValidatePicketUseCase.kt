package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.repository.ReferenceRepository
import javax.inject.Inject
/**
 * Сценарий использования: валидация пикета.
 * Проверяет, что введенный пикет находится в пределах начала и конца выбранного участка.
 */
class ValidatePicketUseCase @Inject constructor(
    private val referenceRepository: ReferenceRepository,
) {
    suspend operator fun invoke(
        sectionId: String,
        picket: Int,
    ): Result<Unit> {
        return try {
            val section =
                referenceRepository.getSections().find { it.id == sectionId }
                    ?: return Result.failure(IllegalArgumentException("Участок не найден"))

            if (picket in section.start..section.end) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Пикет вне границ (${section.start}..${section.end})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
