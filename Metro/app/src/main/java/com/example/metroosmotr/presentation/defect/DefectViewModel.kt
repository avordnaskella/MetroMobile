package com.example.metroosmotr.presentation.defect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.usecase.GetDefectUseCase
import com.example.metroosmotr.domain.usecase.UpdateDefectStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
/**
 * ViewModel для экрана детального просмотра неисправности.
 * Загружает данные и обрабатывает смену статуса.
 */
@HiltViewModel
class DefectViewModel @Inject constructor(
    private val getDefectUseCase: GetDefectUseCase,
    private val updateDefectStatusUseCase: UpdateDefectStatusUseCase,
    private val prefs: UserPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<Defect?>(null)
    val uiState: StateFlow<Defect?> = _uiState.asStateFlow()

    private val _userRole = MutableStateFlow("WORKER")
    val userRole: StateFlow<String> = _userRole.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.userRole.collect { role -> _userRole.value = role }
        }
    }

    private var currentDefectId: String? = null

    fun loadDefect(id: String) {
        currentDefectId = id // Сохраняем ID, чтобы потом использовать его в changeStatus
        viewModelScope.launch {
            val result = getDefectUseCase(id)
            if (result.isSuccess) {
                _uiState.value = result.getOrNull()
            }
        }
    }

    fun changeStatus(newStatus: DefectStatus) {
        val id = currentDefectId ?: return
        val currentStatus = _uiState.value?.status ?: return // Берем текущий статус из UI

        viewModelScope.launch {
            // Передаем ТРИ параметра: id, текущий статус и новый статус
            val result = updateDefectStatusUseCase(id, currentStatus, newStatus)

            if (result.isSuccess) {
                loadDefect(id) // Перезагружаем, чтобы UI обновился
            } else {
                // Здесь можно обработать ошибку (например, показать Toast)
            }
        }
    }
}