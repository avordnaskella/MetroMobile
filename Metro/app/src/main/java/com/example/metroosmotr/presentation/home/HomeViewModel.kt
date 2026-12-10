package com.example.metroosmotr.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.worker.SyncWorker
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

/**
 * ViewModel для главного экрана приложения.
 * Управляет текущей сменой, статистикой неисправностей
 * и фоновой синхронизацией.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val observeDefects: ObserveDefectsUseCase,
    private val syncPendingDefects: SyncPendingDefectsUseCase,
    private val observeActiveShift: ObserveActiveShiftUseCase,
    private val prefs: UserPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> =
        _uiState.asStateFlow()

    private val _userRole = MutableStateFlow("WORKER")
    val userRole: StateFlow<String> =
        _userRole.asStateFlow()

    init {
        loadCombinedData()

        viewModelScope.launch {
            prefs.userRole.collect { role ->
                _userRole.value = role
            }
        }
    }

    private fun loadCombinedData() {
        viewModelScope.launch {
            combine(
                observeDefects(),
                observeActiveShift()
            ) { defects, shift ->

                // Считаем действительно неотправленные записи
                val unsyncedCount = defects.count {
                    !it.isSynced
                }

                val criticalCount = defects.count {
                    it.severity == Severity.CRITICAL
                }

                if (shift == null) {
                    HomeUiState(
                        currentShift = "Смена не открыта",
                        unsyncedCount = unsyncedCount,
                        criticalCount = 0,
                        shiftTime = "--:--",
                        shiftTeam = 0
                    )
                } else {
                    HomeUiState(
                        currentShift = shift.sectionName,
                        shiftTime = shift.startTime,
                        shiftTeam = shift.teamSize,
                        unsyncedCount = unsyncedCount,
                        criticalCount = criticalCount
                    )
                }
            }.collect { newState ->
                _uiState.value = newState.copy(
                    isLoading = _uiState.value.isLoading
                )
            }
        }
    }

    fun startBackgroundSync() {

        // В тестах WorkManager не инициализирован
        if (context.packageName == "com.example.metroosmotr.test") {
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest =
            PeriodicWorkRequestBuilder<SyncWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                "sync_defects",
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
    }

    fun triggerManualSync(onResult: (String) -> Unit) {
        viewModelScope.launch {

            if (_uiState.value.isLoading) return@launch

            _uiState.value = _uiState.value.copy(
                isLoading = true
            )

            try {
                val result = syncPendingDefects()

                if (result.isSuccess) {
                    onResult("Синхронизация успешно завершена")
                } else {
                    onResult(
                        result.exceptionOrNull()?.message
                            ?: "Не удалось выполнить синхронизацию"
                    )
                }
            } finally {
                _uiState.value = _uiState.value.copy(
                    isLoading = false
                )
            }
        }
    }
}