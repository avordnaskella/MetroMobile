package com.example.metroosmotr.domain

import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.repository.DefectWriter
import com.example.metroosmotr.domain.usecase.UpdateDefectStatusUseCase
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDefectStatusUseCaseTest {

    private val writer = mockk<DefectWriter>(relaxed = true)
    private val useCase = UpdateDefectStatusUseCase(writer)

    @Test
    fun `NEW to IN_PROGRESS успех`() = runTest {
        val result = useCase("1", DefectStatus.NEW, DefectStatus.IN_PROGRESS)
        assertTrue(result.isSuccess)
        coVerify { writer.updateStatus("1", DefectStatus.IN_PROGRESS) }
    }

    @Test
    fun `IN_PROGRESS to FIXED успех`() = runTest {
        val result = useCase("1", DefectStatus.IN_PROGRESS, DefectStatus.FIXED)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `FIXED to VERIFIED успех`() = runTest {
        val result = useCase("1", DefectStatus.FIXED, DefectStatus.VERIFIED)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `NEW to VERIFIED ошибка`() = runTest {
        val result = useCase("1", DefectStatus.NEW, DefectStatus.VERIFIED)
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { writer.updateStatus(any(), any()) }
    }

    @Test
    fun `NEW to FIXED ошибка`() = runTest {
        val result = useCase("1", DefectStatus.NEW, DefectStatus.FIXED)
        assertTrue(result.isFailure)
    }
}
