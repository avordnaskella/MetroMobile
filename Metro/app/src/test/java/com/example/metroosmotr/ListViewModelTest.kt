package com.example.metroosmotr.presentation

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.usecase.ObserveDefectsUseCase
import com.example.metroosmotr.domain.usecase.RefreshDefectUseCase
import com.example.metroosmotr.presentation.list.ListViewModel
import io.mockk.coEvery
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
class ListViewModelTest {

    private val observeDefects = mockk<ObserveDefectsUseCase>()
    private val refreshDefects = mockk<RefreshDefectUseCase>()
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `фильтрация по статусу работает`() = runTest {
        val defects = listOf(
            Defect(id="1", sectionId="s", trackId="t", categoryId=1, typeId=1, picket=10, severity=Severity.LOW, status=DefectStatus.NEW, detectedAt=""),
            Defect(id="2", sectionId="s", trackId="t", categoryId=1, typeId=1, picket=20, severity=Severity.LOW, status=DefectStatus.FIXED, detectedAt=""),
        )
        every { observeDefects() } returns flowOf(defects)
        coEvery { refreshDefects() } returns Result.success(Unit)

        val viewModel = ListViewModel(observeDefects, refreshDefects)
        advanceUntilIdle()

        // Фильтр: только FIXED
        viewModel.onStatusFilterChange(DefectStatus.FIXED)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.defects.size)
        assertEquals(DefectStatus.FIXED, viewModel.uiState.value.defects[0].status)
    }

    @Test
    fun `поиск по пикету работает`() = runTest {
        val defects = listOf(
            Defect(id="1", sectionId="s", trackId="t", categoryId=1, typeId=1, picket=10, severity=Severity.LOW, detectedAt=""),
            Defect(id="2", sectionId="s", trackId="t", categoryId=1, typeId=1, picket=20, severity=Severity.LOW, detectedAt=""),
        )
        every { observeDefects() } returns flowOf(defects)
        coEvery { refreshDefects() } returns Result.success(Unit)

        val viewModel = ListViewModel(observeDefects, refreshDefects)
        advanceUntilIdle()

        viewModel.onSearchQueryChange("20")
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.defects.size)
    }

    @Test
    fun `ошибка сети выставляет флаг isOffline`() = runTest {
        every { observeDefects() } returns flowOf(emptyList())
        coEvery { refreshDefects() } returns Result.failure(Exception("Network"))

        val viewModel = ListViewModel(observeDefects, refreshDefects)
        advanceUntilIdle()

        assertEquals(true, viewModel.uiState.value.isOffline)
    }
}

