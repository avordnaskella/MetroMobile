package com.example.metroosmotr.presentation.home

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import com.example.metroosmotr.domain.usecase.ObserveDefectsUseCase
import com.example.metroosmotr.domain.usecase.SyncPendingDefectsUseCase
import com.example.metroosmotr.domain.usecase.SyncReport
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Модульные тесты главного экрана.
 *
 * Проверяют статистику неисправностей, текущую смену,
 * роль пользователя и ручную синхронизацию.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val observeDefects =
        mockk<ObserveDefectsUseCase>()

    private val syncPendingDefects =
        mockk<SyncPendingDefectsUseCase>()

    private val observeActiveShift =
        mockk<ObserveActiveShiftUseCase>()

    private val prefs =
        mockk<UserPreferences>(relaxed = true)

    private val context =
        mockk<Context>(relaxed = true)

    private val defectsFlow =
        MutableStateFlow<List<Defect>>(emptyList())

    private val shiftFlow =
        MutableStateFlow<Shift?>(null)

    private val roleFlow =
        MutableStateFlow("WORKER")

    private lateinit var viewModel: HomeViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)

        every { context.packageName } returns
                "com.example.metroosmotr.test"

        every { observeDefects() } returns defectsFlow
        every { observeActiveShift() } returns shiftFlow
        every { prefs.userRole } returns roleFlow

        coEvery {
            syncPendingDefects.syncWithReport()
        } returns Result.success(SyncReport())

        viewModel = HomeViewModel(
            observeDefects,
            syncPendingDefects,
            observeActiveShift,
            prefs,
            context
        )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    /**
     * Создаёт тестовую неисправность.
     */
    private fun defect(
        id: String,
        shiftId: String? = "shift-1",
        severity: Severity = Severity.LOW,
        isSynced: Boolean = false,
        status: DefectStatus = DefectStatus.NEW
    ): Defect {
        return Defect(
            id = id,
            sectionId = "section-1",
            trackId = "track-1",
            categoryId = 1,
            typeId = 15,
            picket = 100,
            severity = severity,
            detectedAt = "2026-12-11T12:00:00Z",
            shiftId = shiftId,
            isSynced = isSynced,
            isUploaded = isSynced,
            status = status
        )
    }

    private fun activeShift() = Shift(
        id = "shift-1",
        sectionName = "Перегон А — Б",
        startTime = "22:00",
        teamSize = 0,
        sectionId = "section-1"
    )

    @Test
    fun `отображается статистика текущей смены`() = runTest {
        shiftFlow.value = activeShift()

        defectsFlow.value = listOf(
            defect("1", severity = Severity.CRITICAL),
            defect("2"),
            defect(
                id = "3",
                isSynced = true,
                status = DefectStatus.FIXED
            )
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals("Перегон А — Б", state.currentShift)
        assertEquals("22:00", state.shiftTime)
        assertEquals(2, state.unsyncedCount)
        assertEquals(1, state.criticalCount)
    }

    @Test
    fun `отсутствие активной смены`() = runTest {
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals("Смена не открыта", state.currentShift)
        assertEquals("--:--", state.shiftTime)
        assertEquals(0, state.criticalCount)
        assertEquals(0, state.unsyncedCount)
    }

    @Test
    fun `критические записи других смен не учитываются`() =
        runTest {
            shiftFlow.value = activeShift()

            defectsFlow.value = listOf(
                defect("1", severity = Severity.CRITICAL),
                defect(
                    id = "2",
                    shiftId = "old-shift",
                    severity = Severity.CRITICAL
                )
            )

            advanceUntilIdle()

            assertEquals(
                1,
                viewModel.uiState.value.criticalCount
            )

            assertEquals(
                2,
                viewModel.uiState.value.unsyncedCount
            )
        }

    @Test
    fun `после закрытия смены неотправленные записи сохраняются`() =
        runTest {
            shiftFlow.value = activeShift()

            defectsFlow.value = listOf(
                defect("1", severity = Severity.CRITICAL)
            )

            advanceUntilIdle()

            shiftFlow.value = null

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertEquals("Смена не открыта", state.currentShift)
            assertEquals(1, state.unsyncedCount)
            assertEquals(0, state.criticalCount)
        }

    @Test
    fun `синхронизированные записи не входят в счетчик`() =
        runTest {
            defectsFlow.value = listOf(
                defect("1", isSynced = true),
                defect("2", isSynced = true)
            )

            advanceUntilIdle()

            assertEquals(
                0,
                viewModel.uiState.value.unsyncedCount
            )
        }

    @Test
    fun `статистика обновляется при изменении данных`() =
        runTest {
            advanceUntilIdle()

            defectsFlow.value = listOf(defect("1"))

            advanceUntilIdle()

            assertEquals(
                1,
                viewModel.uiState.value.unsyncedCount
            )

            defectsFlow.value = listOf(
                defect("1", isSynced = true)
            )

            advanceUntilIdle()

            assertEquals(
                0,
                viewModel.uiState.value.unsyncedCount
            )
        }

    @Test
    fun `роль пользователя обновляется`() = runTest {
        roleFlow.value = "FOREMAN"

        advanceUntilIdle()

        assertEquals("FOREMAN", viewModel.userRole.value)
    }

    @Test
    fun `успешная синхронизация отображает отчет`() = runTest {
        coEvery {
            syncPendingDefects.syncWithReport()
        } returns Result.success(
            SyncReport(sentCount = 2)
        )

        var message: String? = null

        viewModel.triggerManualSync {
            message = it
        }

        advanceUntilIdle()

        assertEquals(
            "Отправлено: 2. Осталось: 0.",
            message
        )

        assertFalse(viewModel.uiState.value.isLoading)

        coVerify(exactly = 1) {
            syncPendingDefects.syncWithReport()
        }
    }

    @Test
    fun `частичная синхронизация отображает полный отчет`() =
        runTest {
            coEvery {
                syncPendingDefects.syncWithReport()
            } returns Result.success(
                SyncReport(
                    sentCount = 1,
                    remainingCount = 3,
                    legacyCount = 2,
                    failedCount = 1,
                    firstError = "Сервер временно недоступен"
                )
            )

            var message: String? = null

            viewModel.triggerManualSync {
                message = it
            }

            advanceUntilIdle()

            assertEquals(
                "Отправлено: 1. Осталось: 3. " +
                        "Без смены: 2. Ошибок отправки: 1. " +
                        "Причина: Сервер временно недоступен.",
                message
            )

            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun `ошибка синхронизации отображается пользователю`() =
        runTest {
            coEvery {
                syncPendingDefects.syncWithReport()
            } returns Result.failure(
                IOException("Нет подключения к интернету")
            )

            var message: String? = null

            viewModel.triggerManualSync {
                message = it
            }

            advanceUntilIdle()

            assertEquals(
                "Нет подключения к интернету",
                message
            )

            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun `повторный запуск синхронизации блокируется`() =
        runTest {
            val deferred =
                CompletableDeferred<Result<SyncReport>>()

            coEvery {
                syncPendingDefects.syncWithReport()
            } coAnswers {
                deferred.await()
            }

            var callbackCount = 0

            viewModel.triggerManualSync {
                callbackCount++
            }

            runCurrent()

            assertTrue(viewModel.uiState.value.isLoading)

            viewModel.triggerManualSync {
                callbackCount++
            }

            deferred.complete(
                Result.success(SyncReport())
            )

            advanceUntilIdle()

            assertEquals(1, callbackCount)
            assertFalse(viewModel.uiState.value.isLoading)

            coVerify(exactly = 1) {
                syncPendingDefects.syncWithReport()
            }
        }

    @Test
    fun `обновление статистики не сбрасывает загрузку`() =
        runTest {
            val deferred =
                CompletableDeferred<Result<SyncReport>>()

            coEvery {
                syncPendingDefects.syncWithReport()
            } coAnswers {
                deferred.await()
            }

            viewModel.triggerManualSync {}

            runCurrent()

            defectsFlow.value = listOf(defect("1"))

            runCurrent()

            assertTrue(viewModel.uiState.value.isLoading)

            assertEquals(
                1,
                viewModel.uiState.value.unsyncedCount
            )

            deferred.complete(
                Result.success(SyncReport())
            )

            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoading)
        }
}