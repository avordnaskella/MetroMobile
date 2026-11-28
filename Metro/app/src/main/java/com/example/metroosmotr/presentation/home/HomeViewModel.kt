package com.example.metroosmotr.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.metroosmotr.data.worker.SyncWorker
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import com.example.metroosmotr.domain.usecase.ObserveDefectsUseCase
import com.example.metroosmotr.domain.usecase.SyncPendingDefectsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val observeDefects: ObserveDefectsUseCase,
    private val syncPendingDefects: SyncPendingDefectsUseCase,
    private val observeActiveShift: ObserveActiveShiftUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadCombinedData()
        startBackgroundSync()
    }

    private fun loadCombinedData() {
        viewModelScope.launch {
            // Объединяем поток неисправностей и поток смены
            combine(observeDefects(), observeActiveShift()) { defects, shift ->
                if (shift == null) {
                    // Если смены нет - обнуляем статистику
                    HomeUiState(
                        currentShift = "Смена не открыта",
                        unsyncedCount = 0,
                        criticalCount = 0
                    )
                } else {
                    // Если смена есть - считаем статистику
                    HomeUiState(
                        currentShift = shift.sectionName,
                        unsyncedCount = defects.count { it.status == DefectStatus.NEW },
                        criticalCount = defects.count { it.severity == Severity.CRITICAL }
                    )
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    private fun startBackgroundSync() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("sync_defects", ExistingPeriodicWorkPolicy.KEEP, syncRequest)
    }

    fun triggerManualSync(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = syncPendingDefects()
            if (result.isSuccess) onResult("✅ Синхронизация успешна!")
            else onResult("❌ Ошибка: ${result.exceptionOrNull()?.message}")
        }
    }
}