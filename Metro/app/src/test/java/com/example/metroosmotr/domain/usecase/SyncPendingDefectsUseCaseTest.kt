package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.repository.DefectSyncSource
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

/**
 * Модульные тесты сценария синхронизации.
 *
 * Проверяют отправку неисправностей, формирование отчёта,
 * сохранение старых записей и обработку ошибок.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncPendingDefectsUseCaseTest {

    private val source = mockk<DefectSyncSource>()

    private val useCase = SyncPendingDefectsUseCase(source)

    private fun defect(
        id: String,
        shiftId: String? = "shift-1",
        isUploaded: Boolean = false
    ) = Defect(
        id = id,
        sectionId = "section-1",
        trackId = "track-1",
        categoryId = 1,
        typeId = 15,
        picket = 100,
        severity = Severity.LOW,
        detectedAt = "2026-12-11T12:00:00Z",
        shiftId = shiftId,
        isSynced = false,
        isUploaded = isUploaded
    )

    @Test
    fun `отсутствие записей дает пустой отчет`() = runTest {
        coEvery {
            source.getUnsyncedDefects()
        } returns emptyList()

        val report = useCase.syncWithReport().getOrThrow()

        assertEquals(SyncReport(), report)

        coVerify(exactly = 0) {
            source.pushToServer(any())
        }
    }

    @Test
    fun `успешная отправка неисправности`() = runTest {
        val pending = defect("1")

        coEvery {
            source.getUnsyncedDefects()
        } returnsMany listOf(
            listOf(pending),
            emptyList()
        )

        coEvery {
            source.pushToServer(pending)
        } returns pending.copy(
            isSynced = true,
            isUploaded = true
        )

        val report = useCase.syncWithReport().getOrThrow()

        assertEquals(1, report.sentCount)
        assertEquals(0, report.remainingCount)
        assertEquals(0, report.failedCount)
        assertEquals(0, report.legacyCount)
        assertNull(report.firstError)

        coVerify(exactly = 1) {
            source.pushToServer(pending)
        }

        coVerify(exactly = 2) {
            source.getUnsyncedDefects()
        }
    }

    @Test
    fun `старые записи без смены не отправляются`() = runTest {
        val legacy = defect("1", shiftId = null)

        coEvery {
            source.getUnsyncedDefects()
        } returns listOf(legacy)

        val report = useCase.syncWithReport().getOrThrow()

        assertEquals(0, report.sentCount)
        assertEquals(1, report.remainingCount)
        assertEquals(1, report.legacyCount)
        assertEquals(0, report.failedCount)

        coVerify(exactly = 0) {
            source.pushToServer(any())
        }
    }

    @Test
    fun `старая запись не вызывает повторную фоновую отправку`() =
        runTest {
            coEvery {
                source.getUnsyncedDefects()
            } returns listOf(
                defect("1", shiftId = null)
            )

            assertTrue(useCase().isSuccess)
        }

    @Test
    fun `зарегистрированная запись без смены может отправляться`() =
        runTest {
            val pending = defect(
                id = "1",
                shiftId = null,
                isUploaded = true
            )

            coEvery {
                source.getUnsyncedDefects()
            } returnsMany listOf(
                listOf(pending),
                emptyList()
            )

            coEvery {
                source.pushToServer(pending)
            } returns pending.copy(isSynced = true)

            val report = useCase.syncWithReport().getOrThrow()

            assertEquals(1, report.sentCount)
            assertEquals(0, report.legacyCount)

            coVerify(exactly = 1) {
                source.pushToServer(pending)
            }
        }

    @Test
    fun `ошибка одной записи не останавливает остальные`() =
        runTest {
            val first = defect("1")
            val second = defect("2")

            coEvery {
                source.getUnsyncedDefects()
            } returnsMany listOf(
                listOf(first, second),
                listOf(first)
            )

            coEvery {
                source.pushToServer(first)
            } throws IOException()

            coEvery {
                source.pushToServer(second)
            } returns second.copy(
                isSynced = true,
                isUploaded = true
            )

            val report = useCase.syncWithReport().getOrThrow()

            assertEquals(1, report.sentCount)
            assertEquals(1, report.remainingCount)
            assertEquals(1, report.failedCount)

            assertEquals(
                "Ошибка сети или чтения фотографии",
                report.firstError
            )

            coVerify(exactly = 1) {
                source.pushToServer(first)
            }

            coVerify(exactly = 1) {
                source.pushToServer(second)
            }
        }

    @Test
    fun `незавершенная отправка считается ошибкой`() =
        runTest {
            val pending = defect("1")

            coEvery {
                source.getUnsyncedDefects()
            } returns listOf(pending)

            coEvery {
                source.pushToServer(pending)
            } returns pending

            val report = useCase.syncWithReport().getOrThrow()

            assertEquals(0, report.sentCount)
            assertEquals(1, report.failedCount)
            assertEquals(1, report.remainingCount)

            assertEquals(
                "Синхронизация записи не завершена",
                report.firstError
            )
        }

    @Test
    fun `ошибка отправки приводит к неуспешной фоновой синхронизации`() =
        runTest {
            val pending = defect("1")

            coEvery {
                source.getUnsyncedDefects()
            } returns listOf(pending)

            coEvery {
                source.pushToServer(pending)
            } throws IOException()

            val result = useCase()

            assertTrue(result.isFailure)

            assertTrue(
                result.exceptionOrNull() is IllegalStateException
            )
        }

    @Test
    fun `ошибка чтения локальных записей`() = runTest {
        coEvery {
            source.getUnsyncedDefects()
        } throws IllegalStateException("Ошибка базы данных")

        val result = useCase.syncWithReport()

        assertTrue(result.isFailure)

        assertEquals(
            "Ошибка базы данных",
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun `остаток определяется повторным чтением базы`() =
        runTest {
            val pending = defect("1")
            val newDefect = defect("2")

            coEvery {
                source.getUnsyncedDefects()
            } returnsMany listOf(
                listOf(pending),
                listOf(newDefect)
            )

            coEvery {
                source.pushToServer(pending)
            } returns pending.copy(
                isSynced = true,
                isUploaded = true
            )

            val report = useCase.syncWithReport().getOrThrow()

            assertEquals(1, report.sentCount)
            assertEquals(1, report.remainingCount)
        }

    @Test
    fun `отмена корутины не преобразуется в ошибку отчета`() =
        runTest {
            val pending = defect("1")

            coEvery {
                source.getUnsyncedDefects()
            } returns listOf(pending)

            coEvery {
                source.pushToServer(pending)
            } throws CancellationException("Отмена")

            try {
                useCase.syncWithReport()
                fail("Ожидалось CancellationException")
            } catch (e: CancellationException) {
                assertEquals("Отмена", e.message)
            }
        }

    @Test
    fun `пустой отчет формирует корректное сообщение`() {
        assertEquals(
            "Отправлено: 0. Осталось: 0.",
            SyncReport().toUserMessage()
        )
    }

    @Test
    fun `полный отчет содержит все показатели`() {
        val report = SyncReport(
            sentCount = 2,
            remainingCount = 3,
            legacyCount = 2,
            failedCount = 1,
            firstError = "Конфликт данных"
        )

        assertEquals(
            "Отправлено: 2. Осталось: 3. " +
                    "Без смены: 2. Ошибок отправки: 1. " +
                    "Причина: Конфликт данных.",
            report.toUserMessage()
        )
    }
}