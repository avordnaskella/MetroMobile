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
import kotlinx.coroutines.flow.update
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
        loadDefects()
        loadShift()
        startBackgroundSync()
    }

    private fun loadDefects() {
        viewModelScope.launch {
            observeDefects().collect { defects ->
                val unsynced = defects.count { it.status == DefectStatus.NEW }
                val critical = defects.count { it.severity == Severity.CRITICAL }
                _uiState.update {
                    it.copy(isLoading = false, unsyncedCount = unsynced, criticalCount = critical)
                }
            }
        }
    }

    private fun loadShift() {
        viewModelScope.launch {
            observeActiveShift().collect { shift ->
                _uiState.update { it.copy(currentShift = shift?.sectionName ?: "Смена не открыта") }
            }
        }
    }

    private fun startBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "sync_defects",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }

    fun triggerManualSync(onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val result = syncPendingDefects()
                if (result.isSuccess) {
                    onResult("✅ Синхронизация успешна!")
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Неизвестная ошибка"
                    onResult("❌ Ошибка: $errorMsg")
                }
            } catch (e: Exception) {
                onResult("❌ Исключение: ${e.message}")
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}