package com.example.metroosmotr.presentation.defect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.AiSuggestion
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.repository.ReferenceRepository
import com.example.metroosmotr.domain.usecase.GetAiSuggestionUseCase
import com.example.metroosmotr.domain.usecase.GetDefectUseCase
import com.example.metroosmotr.domain.usecase.UpdateDefectStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiUiState(
    val isLoading: Boolean = false,
    val suggestion: AiSuggestion? = null,
    val categoryName: String? = null,
    val typeName: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class DefectViewModel @Inject constructor(
    private val getDefectUseCase: GetDefectUseCase,
    private val updateDefectStatusUseCase: UpdateDefectStatusUseCase,
    private val getAiSuggestionUseCase: GetAiSuggestionUseCase,
    private val referenceRepository: ReferenceRepository,
    private val prefs: UserPreferences
) : ViewModel() {

    private val _uiState =
        MutableStateFlow<Defect?>(null)

    val uiState: StateFlow<Defect?> =
        _uiState.asStateFlow()

    private val _userRole =
        MutableStateFlow("WORKER")

    val userRole: StateFlow<String> =
        _userRole.asStateFlow()

    // Состояние ИИ-помощника

    private val _aiState =
        MutableStateFlow(AiUiState())

    val aiState: StateFlow<AiUiState> =
        _aiState.asStateFlow()

    private var currentDefectId: String? = null

    private var aiJob: Job? = null

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            prefs.userRole.collect { role ->
                _userRole.value = role
            }
        }
    }

    // Загрузка неисправности

    fun loadDefect(id: String) {

        if (currentDefectId != id) {

            aiJob?.cancel()

            _aiState.value = AiUiState()

            _uiState.value = null
        }

        currentDefectId = id

        loadJob?.cancel()

        loadJob = viewModelScope.launch {

            val result = getDefectUseCase(id)

            if (
                result.isSuccess &&
                currentDefectId == id
            ) {
                _uiState.value = result.getOrNull()
            }
        }
    }

    // Изменение статуса

    fun changeStatus(newStatus: DefectStatus) {

        val id = currentDefectId ?: return

        val currentStatus =
            _uiState.value?.status ?: return

        viewModelScope.launch {

            val result = updateDefectStatusUseCase(
                id,
                currentStatus,
                newStatus
            )

            if (
                result.isSuccess &&
                currentDefectId == id
            ) {
                loadDefect(id)
            }
        }
    }

    // Анализ с помощью ИИ

    fun analyzeWithAi() {

        val id = currentDefectId ?: return

        if (_uiState.value?.id != id) return

        if (_aiState.value.isLoading) return

        _aiState.value = AiUiState(
            isLoading = true
        )

        aiJob = viewModelScope.launch {

            try {

                val suggestion =
                    getAiSuggestionUseCase(id).getOrThrow()

                if (currentDefectId != id) {
                    return@launch
                }

                // Сначала показываем полученный результат.

                _aiState.value = AiUiState(
                    isLoading = true,
                    suggestion = suggestion
                )

                // Получаем названия из реальных справочников.

                val categoryName = try {

                    referenceRepository
                        .getCategories()
                        .firstOrNull {
                            it.id == suggestion.categoryId
                        }
                        ?.name

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {
                    null
                }

                val typeName = try {

                    referenceRepository
                        .getTypes()
                        .firstOrNull {
                            it.id == suggestion.typeId &&
                                    it.categoryId == suggestion.categoryId
                        }
                        ?.name

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {
                    null
                }

                if (currentDefectId == id) {

                    _aiState.value = AiUiState(
                        suggestion = suggestion,
                        categoryName = categoryName,
                        typeName = typeName
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                if (currentDefectId == id) {

                    _aiState.value = AiUiState(
                        errorMessage =
                            e.message
                                ?: "Не удалось выполнить анализ."
                    )
                }
            }
        }
    }
}