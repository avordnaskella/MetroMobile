package com.example.metroosmotr.presentation.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ShiftRepository
import com.example.metroosmotr.domain.usecase.GetShiftSummaryUseCase
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import com.example.metroosmotr.domain.usecase.ShiftSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftUiState(
    val shift: Shift? = null,
    val summary: ShiftSummary = ShiftSummary(0,0,0,0,0,0,0)
)

@HiltViewModel
class ShiftViewModel @Inject constructor(
    observeActiveShift: ObserveActiveShiftUseCase,
    getShiftSummary: GetShiftSummaryUseCase,
    private val prefs: UserPreferences,
    private val shiftRepository: ShiftRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftUiState())
    val uiState: StateFlow<ShiftUiState> = _uiState.asStateFlow()

    private val _userRole = MutableStateFlow("WORKER")
    val userRole: StateFlow<String> = _userRole.asStateFlow()

    init {
        // 1. Получаем роль
        viewModelScope.launch {
            prefs.userRole.collect { role -> _userRole.value = role }
        }
        // 2. Подписываемся на смену
        viewModelScope.launch {
            observeActiveShift().collect { shift ->
                _uiState.update { it.copy(shift = shift) }
            }
        }
        // 3. Подписываемся на сводку
        viewModelScope.launch {
            getShiftSummary().collect { summary ->
                _uiState.update { it.copy(summary = summary) }
            }
        }
    }

    fun closeShift(onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.value.shift?.let {
                shiftRepository.closeShift(it.id)
                onComplete()
            }
        }
    }

    fun startNewShift() {
        viewModelScope.launch {
            shiftRepository.startShift(
                Shift(
                    id = java.util.UUID.randomUUID().toString(),
                    sectionName = "Перегон А — Б",
                    startTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()),
                    teamSize = 5,
                    isActive = true
                )
            )
        }
    }
}