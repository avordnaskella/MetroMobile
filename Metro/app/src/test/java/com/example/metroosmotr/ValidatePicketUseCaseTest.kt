package com.example.metroosmotr.domain

import com.example.metroosmotr.domain.model.Section
import com.example.metroosmotr.domain.repository.ReferenceRepository
import com.example.metroosmotr.domain.usecase.ValidatePicketUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatePicketUseCaseTest {

    private val repository = mockk<ReferenceRepository>()
    private val useCase = ValidatePicketUseCase(repository)

    @Test
    fun `пикет в границах возвращает success`() = runTest {
        coEvery { repository.getSections() } returns listOf(
            Section("sec1", "Перегон А-Б", 10, 50, emptyList())
        )
        val result = useCase("sec1", 25)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `пикет меньше начала возвращает failure`() = runTest {
        coEvery { repository.getSections() } returns listOf(
            Section("sec1", "Перегон А-Б", 10, 50, emptyList())
        )
        val result = useCase("sec1", 5)
        assertTrue(result.isFailure)
    }

    @Test
    fun `пикет больше конца возвращает failure`() = runTest {
        coEvery { repository.getSections() } returns listOf(
            Section("sec1", "Перегон А-Б", 10, 50, emptyList())
        )
        val result = useCase("sec1", 55)
        assertTrue(result.isFailure)
    }

    @Test
    fun `участок не найден возвращает failure`() = runTest {
        coEvery { repository.getSections() } returns emptyList()
        val result = useCase("unknown", 25)
        assertTrue(result.isFailure)
    }
}


