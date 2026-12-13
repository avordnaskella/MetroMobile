package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.data.remote.dto.*
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

/**
 * Модульные тесты репозитория справочных данных.
 *
 * Проверяют преобразование серверных справочников
 * в доменные модели и обработку сетевых исключений.
 */
class ReferenceRepositoryImplTest {

    private val api = mockk<MetroApiService>()

    private val repository = ReferenceRepositoryImpl(api)

    @Test
    fun `получение участков и путей`() = runTest {
        coEvery {
            api.getSections()
        } returns ReferenceResponse(
            items = listOf(
                SectionDto(
                    id = "section-1",
                    name = "Перегон А — Б",
                    start = 0,
                    end = 2400,
                    tracks = listOf(
                        TrackDto(
                            id = "track-1",
                            name = "Главный путь 1"
                        ),
                        TrackDto(
                            id = "track-2",
                            name = "Главный путь 2"
                        )
                    )
                )
            )
        )

        val result = repository.getSections()

        assertEquals(1, result.size)

        val section = result.first()

        assertEquals("section-1", section.id)
        assertEquals("Перегон А — Б", section.name)
        assertEquals(0, section.start)
        assertEquals(2400, section.end)
        assertEquals(2, section.tracks.size)

        assertEquals("track-1", section.tracks[0].id)
        assertEquals("Главный путь 1", section.tracks[0].name)

        assertEquals("track-2", section.tracks[1].id)
        assertEquals("Главный путь 2", section.tracks[1].name)

        coVerify(exactly = 1) {
            api.getSections()
        }
    }

    @Test
    fun `получение категорий неисправностей`() = runTest {
        coEvery {
            api.getCategories()
        } returns ReferenceResponse(
            items = listOf(
                DefectCategoryDto(
                    id = 1,
                    name = "Рельсовое полотно"
                ),
                DefectCategoryDto(
                    id = 2,
                    name = "Крепления"
                )
            )
        )

        val result = repository.getCategories()

        assertEquals(2, result.size)
        assertEquals(1, result[0].id)
        assertEquals("Рельсовое полотно", result[0].name)
        assertEquals(2, result[1].id)
        assertEquals("Крепления", result[1].name)

        coVerify(exactly = 1) {
            api.getCategories()
        }
    }

    @Test
    fun `получение типов неисправностей`() = runTest {
        coEvery {
            api.getTypes()
        } returns ReferenceResponse(
            items = listOf(
                DefectTypeDto(
                    id = 15,
                    name = "Трещина рельса",
                    categoryId = 1
                )
            )
        )

        val result = repository.getTypes()

        assertEquals(1, result.size)
        assertEquals(15, result.first().id)
        assertEquals("Трещина рельса", result.first().name)
        assertEquals(1, result.first().categoryId)

        coVerify(exactly = 1) {
            api.getTypes()
        }
    }

    @Test
    fun `пустой справочник участков`() = runTest {
        coEvery {
            api.getSections()
        } returns ReferenceResponse(items = emptyList())

        assertTrue(repository.getSections().isEmpty())
    }

    @Test
    fun `пустой справочник категорий`() = runTest {
        coEvery {
            api.getCategories()
        } returns ReferenceResponse(items = emptyList())

        assertTrue(repository.getCategories().isEmpty())
    }

    @Test
    fun `пустой справочник типов`() = runTest {
        coEvery {
            api.getTypes()
        } returns ReferenceResponse(items = emptyList())

        assertTrue(repository.getTypes().isEmpty())
    }

    @Test
    fun `ошибка сети при получении участков`() = runTest {
        coEvery {
            api.getSections()
        } throws IOException("Нет сети")

        val result = runCatching {
            repository.getSections()
        }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun `ошибка сети при получении категорий`() = runTest {
        coEvery {
            api.getCategories()
        } throws IOException("Нет сети")

        val result = runCatching {
            repository.getCategories()
        }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun `ошибка сети при получении типов`() = runTest {
        coEvery {
            api.getTypes()
        } throws IOException("Нет сети")

        val result = runCatching {
            repository.getTypes()
        }

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }
}