package com.example.metroosmotr.domain

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.repository.DefectReader
import com.example.metroosmotr.domain.usecase.GetShiftSummaryUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetShiftSummaryUseCaseTest {

    private val reader = mockk<DefectReader>()
    private val useCase = GetShiftSummaryUseCase(reader)

    @Test
    fun `правильно считает статистику`() = runTest {
        val defects = listOf(
            Defect(id="1", sectionId="s", trackId="t", categoryId=1, typeId=1, picket=10, severity=Severity.CRITICAL, detectedAt=""),
            Defect(id="2", sectionId="s", trackId="t", categoryId=2, typeId=1, picket=20, severity=Severity.MEDIUM, detectedAt=""),
            Defect(id="3", sectionId="s", trackId="t", categoryId=3, typeId=1, picket=30, severity=Severity.LOW, detectedAt=""),
            Defect(id="4", sectionId="s", trackId="t", categoryId=1, typeId=1, picket=40, severity=Severity.CRITICAL, detectedAt=""),
        )
        every { reader.observeDefects() } returns flowOf(defects)

        val summary = useCase().first()

        assertEquals(2, summary.criticalCount)
        assertEquals(1, summary.mediumCount)
        assertEquals(1, summary.lowCount)
        assertEquals(2, summary.railCount) // categoryId = 1
    }

    @Test
    fun `пустой список дает нули`() = runTest {
        every { reader.observeDefects() } returns flowOf(emptyList())
        val summary = useCase().first()
        assertEquals(0, summary.criticalCount)
    }
}

