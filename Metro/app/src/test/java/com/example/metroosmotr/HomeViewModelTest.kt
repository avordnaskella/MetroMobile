package com.example.metroosmotr.presentation.home

import android.content.Context
import app.cash.turbine.test
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.*
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import com.example.metroosmotr.domain.usecase.ObserveDefectsUseCase
import com.example.metroosmotr.domain.usecase.SyncPendingDefectsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    // Используем UnconfinedTestDispatcher, чтобы корутины запускались сразу
    private val testDispatcher = UnconfinedTestDispatcher()

    private val observeDefects = mockk<ObserveDefectsUseCase>()
    private val syncPendingDefects = mockk<SyncPendingDefectsUseCase>(relaxed = true)
    private val observeActiveShift = mockk<ObserveActiveShiftUseCase>()
    private val prefs = mockk<UserPreferences>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState should show correct shift and stats`() = runTest {
        // Arrange
        val shift = Shift(id = "1", sectionName = "Перегон А — Б", startTime = "22:00", teamSize = 5)
        val defects = listOf(
            Defect(id = "1", sectionId = "1", trackId = "1", categoryId = 1, typeId = 1, picket = 10, severity = Severity.CRITICAL, detectedAt = "now", status = DefectStatus.NEW),
            Defect(id = "2", sectionId = "1", trackId = "1", categoryId = 1, typeId = 1, picket = 11, severity = Severity.LOW, detectedAt = "now", status = DefectStatus.NEW),
            Defect(id = "3", sectionId = "1", trackId = "1", categoryId = 1, typeId = 1, picket = 12, severity = Severity.LOW, detectedAt = "now", status = DefectStatus.FIXED)
        )

        // Настраиваем моки на возврат Flow
        every { observeDefects.invoke() } returns flowOf(defects)
        every { observeActiveShift.invoke() } returns flowOf(shift)
        every { prefs.userRole } returns flowOf("WORKER")

        // Act: Создаем ViewModel. Благодаря UnconfinedTestDispatcher, init-блок выполнится сразу
        val viewModel = HomeViewModel(observeDefects, syncPendingDefects, observeActiveShift, prefs, context)

        // Assert: Проверяем текущее состояние
        viewModel.uiState.test {
            // Пропускаем первое состояние (загрузка), ждем загруженное
            var state = awaitItem()
            while (state.isLoading || state.currentShift == "Смена не открыта") {
                state = awaitItem()
            }

            assertEquals("Перегон А — Б", state.currentShift)
            assertEquals(2, state.unsyncedCount)
            assertEquals(1, state.criticalCount)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
