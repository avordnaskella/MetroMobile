package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.repository.DefectReader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
/**
 * Модель данных со сводной статистикой по неисправностям.
 */
data class ShiftSummary(
    val criticalCount: Int,
    val mediumCount: Int,
    val lowCount: Int,
    val railCount: Int,
    val fastenerCount: Int,
    val earthworkCount: Int,
    val tunnelCount: Int
)
/**
 * Сценарий использования: формирование сводки по неисправностям для смены.
 */
class GetShiftSummaryUseCase @Inject constructor(
    private val reader: DefectReader
) {
    operator fun invoke(): Flow<ShiftSummary> {
        return reader.observeDefects().map { defects ->
            ShiftSummary(
                criticalCount = defects.count { it.severity == Severity.CRITICAL },
                mediumCount = defects.count { it.severity == Severity.MEDIUM },
                lowCount = defects.count { it.severity == Severity.LOW },
                // Условное разделение по категориям (ID 1 - рельсы, 2 - крепления, 3 - земля, 4 - тоннель)
                railCount = defects.count { it.categoryId == 1 },
                fastenerCount = defects.count { it.categoryId == 2 },
                earthworkCount = defects.count { it.categoryId == 3 },
                tunnelCount = defects.count { it.categoryId == 4 }
            )
        }
    }
}