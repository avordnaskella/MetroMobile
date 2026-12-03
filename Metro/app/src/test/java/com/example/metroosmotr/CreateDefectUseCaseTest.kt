package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.repository.DefectWriter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateDefectUseCaseTest {

    private val writer = mockk<DefectWriter>(relaxed = true)
    private val validatePicket = mockk<ValidatePicketUseCase>()
    private val useCase = CreateDefectUseCase(writer, validatePicket)

    private val validDefect = Defect(
        sectionId = "section_1",
        trackId = "track_1",
        categoryId = 1,
        typeId = 1,
        picket = 12,
        severity = Severity.LOW,
        detectedAt = "2026-10-25T01:14:00Z"
    )

    @Test
    fun `when picket is valid, saveDefect is called and returns success`() = runTest {
        // Arrange: Валидация проходит успешно
        coEvery { validatePicket.invoke(any(), any()) } returns Result.success(Unit)

        // Act
        val result = useCase(validDefect)

        // Assert
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { writer.saveDefect(validDefect) }
    }

    @Test
    fun `when picket is invalid, returns failure and saveDefect is not called`() = runTest {
        // Arrange: Валидация падает с ошибкой
        coEvery { validatePicket.invoke(any(), any()) } returns Result.failure(IllegalArgumentException("Пикет вне границ"))

        // Act
        val result = useCase(validDefect)

        // Assert
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { writer.saveDefect(any()) }
    }
}