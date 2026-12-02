package com.example.metroosmotr.presentation.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ShiftRepository
import com.example.metroosmotr.domain.usecase.GetShiftSummaryUseCase
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import com.example.metroosmotr.domain.usecase.ObserveDefectsUseCase
import com.example.metroosmotr.domain.usecase.ShiftSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
/**
 * Состояние UI для экрана смены.
 */
data class ShiftUiState(
    val shift: Shift? = null,
    val summary: ShiftSummary = ShiftSummary(0,0,0,0,0,0,0),
    val defects: List<Defect> = emptyList() // <-- Добавили список
)

@HiltViewModel
class ShiftViewModel @Inject constructor(
    observeActiveShift: ObserveActiveShiftUseCase,
    observeDefects: ObserveDefectsUseCase, // <-- Добавили
    getShiftSummary: GetShiftSummaryUseCase,
    private val prefs: UserPreferences,
    private val shiftRepository: ShiftRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftUiState())
    val uiState: StateFlow<ShiftUiState> = _uiState.asStateFlow()

    private val _userRole = MutableStateFlow("WORKER")
    val userRole: StateFlow<String> = _userRole.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.userRole.collect { role -> _userRole.value = role }
        }
        viewModelScope.launch {
            observeActiveShift().collect { shift ->
                _uiState.update { it.copy(shift = shift) }
            }
        }
        viewModelScope.launch {
            getShiftSummary().collect { summary ->
                _uiState.update { it.copy(summary = summary) }
            }
        }
        viewModelScope.launch {
            observeDefects().collect { defects ->
                _uiState.update { it.copy(defects = defects) }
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