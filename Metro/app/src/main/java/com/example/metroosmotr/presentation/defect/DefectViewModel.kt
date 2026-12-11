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

/**
 * Состояние пользовательского интерфейса ИИ-помощника.
 *
 * @property isLoading Признак выполнения анализа.
 * @property suggestion Полученная рекомендация ИИ.
 * @property categoryName Название предложенной категории.
 * @property typeName Название предложенного типа неисправности.
 * @property errorMessage Сообщение об ошибке анализа.
 */
data class AiUiState(
    val isLoading: Boolean = false,
    val suggestion: AiSuggestion? = null,
    val categoryName: String? = null,
    val typeName: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel экрана подробной информации о неисправности.
 *
 * Обеспечивает загрузку данных неисправности,
 * изменение её статуса и получение рекомендаций
 * искусственного интеллекта.
 *
 * Анализ выполняется только для неисправностей,
 * зарегистрированных на сервере и имеющих
 * синхронизированную фотографию.
 *
 * Рекомендации ИИ не изменяют данные неисправности
 * автоматически. Окончательное решение принимает
 * ответственный специалист.
 */
@HiltViewModel
class DefectViewModel @Inject constructor(
    private val getDefectUseCase: GetDefectUseCase,
    private val updateDefectStatusUseCase: UpdateDefectStatusUseCase,
    private val getAiSuggestionUseCase: GetAiSuggestionUseCase,
    private val referenceRepository: ReferenceRepository,
    private val prefs: UserPreferences
) : ViewModel() {

    // --- СОСТОЯНИЕ НЕИСПРАВНОСТИ ---

    private val _uiState =
        MutableStateFlow<Defect?>(null)

    val uiState: StateFlow<Defect?> =
        _uiState.asStateFlow()

    // --- РОЛЬ ПОЛЬЗОВАТЕЛЯ ---

    private val _userRole =
        MutableStateFlow("WORKER")

    val userRole: StateFlow<String> =
        _userRole.asStateFlow()

    // --- СОСТОЯНИЕ ИИ-ПОМОЩНИКА ---

    private val _aiState =
        MutableStateFlow(AiUiState())

    val aiState: StateFlow<AiUiState> =
        _aiState.asStateFlow()

    /**
     * Идентификатор неисправности,
     * открытой на текущем экране.
     */
    private var currentDefectId: String? = null

    /**
     * Корутина выполнения анализа с помощью ИИ.
     *
     * Используется для отмены запроса при переходе
     * к другой неисправности.
     */
    private var aiJob: Job? = null

    /**
     * Корутина загрузки данных неисправности.
     */
    private var loadJob: Job? = null

    init {

        // Наблюдаем за ролью текущего пользователя.
        viewModelScope.launch {

            prefs.userRole.collect { role ->

                _userRole.value = role
            }
        }
    }

    // --- ЗАГРУЗКА НЕИСПРАВНОСТИ ---

    /**
     * Загружает данные неисправности по идентификатору.
     *
     * При переходе к другой неисправности отменяет
     * предыдущий анализ и очищает его результаты.
     *
     * @param id Уникальный идентификатор неисправности.
     */
    fun loadDefect(id: String) {

        if (currentDefectId != id) {

            // Отменяем анализ предыдущей неисправности.
            aiJob?.cancel()

            // Очищаем состояние ИИ-помощника.
            _aiState.value = AiUiState()

            // Очищаем данные предыдущей неисправности.
            _uiState.value = null
        }

        currentDefectId = id

        // Отменяем предыдущую загрузку данных.
        loadJob?.cancel()

        loadJob = viewModelScope.launch {

            val result = getDefectUseCase(id)

            // Проверяем, что пользователь всё ещё
            // находится на экране этой неисправности.
            if (
                result.isSuccess &&
                currentDefectId == id
            ) {

                _uiState.value = result.getOrNull()
            }
        }
    }

    // --- ИЗМЕНЕНИЕ СТАТУСА ---

    /**
     * Изменяет статус обработки неисправности.
     *
     * После успешного изменения повторно загружает
     * актуальные данные из локальной базы.
     *
     * @param newStatus Новый статус неисправности.
     */
    fun changeStatus(newStatus: DefectStatus) {

        val id = currentDefectId ?: return

        val currentStatus =
            _uiState.value?.status ?: return

        // Не выполняем изменение на тот же статус.
        if (currentStatus == newStatus) return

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

    // --- АНАЛИЗ С ПОМОЩЬЮ ИИ ---

    /**
     * Запускает анализ неисправности с помощью ИИ.
     *
     * Перед обращением к серверу проверяет:
     *
     * - наличие неисправности в локальной базе;
     * - наличие прикреплённой фотографии;
     * - регистрацию неисправности на сервере;
     * - завершённость синхронизации данных и фотографии.
     *
     * При успешном анализе дополнительно получает
     * названия категории и типа из справочников.
     *
     * При возникновении ошибки отображает сообщение
     * в карточке ИИ-помощника.
     */
    fun analyzeWithAi() {

        val id = currentDefectId ?: return

        // Проверяем соответствие открытой неисправности.
        if (_uiState.value?.id != id) return

        // Предотвращаем повторный запуск анализа.
        if (_aiState.value.isLoading) return

        // Отображаем индикатор загрузки.
        _aiState.value = AiUiState(
            isLoading = true
        )

        aiJob = viewModelScope.launch {

            try {

                // --- ПРОВЕРКА АКТУАЛЬНЫХ ДАННЫХ ---

                // Повторно получаем запись из Room.
                // За время нахождения на экране фоновая
                // синхронизация могла завершиться.
                val actualDefect =
                    getDefectUseCase(id).getOrThrow()

                // Проверяем, не изменился ли открытый экран.
                if (currentDefectId != id) {
                    return@launch
                }

                if (actualDefect == null) {

                    showAiError(
                        "Неисправность не найдена"
                    )

                    return@launch
                }

                // Обновляем данные открытой неисправности.
                _uiState.value = actualDefect

                // --- ПРОВЕРКА ФОТОГРАФИИ ---

                if (actualDefect.photoUrl.isNullOrBlank()) {

                    showAiError(
                        "Для анализа с помощью ИИ " +
                                "необходима фотография " +
                                "неисправности."
                    )

                    return@launch
                }

                // --- ПРОВЕРКА РЕГИСТРАЦИИ НА СЕРВЕРЕ ---

                if (!actualDefect.isUploaded) {

                    showAiError(
                        "Неисправность ещё не отправлена " +
                                "на сервер. Выполните " +
                                "синхронизацию на главном экране."
                    )

                    return@launch
                }

                // --- ПРОВЕРКА СИНХРОНИЗАЦИИ ---

                if (!actualDefect.isSynced) {

                    showAiError(
                        "Синхронизация неисправности " +
                                "и фотографии ещё не завершена. " +
                                "Выполните синхронизацию " +
                                "и повторите анализ."
                    )

                    return@launch
                }

                // --- ЗАПРОС АНАЛИЗА НА СЕРВЕРЕ ---

                val suggestion =
                    getAiSuggestionUseCase(id).getOrThrow()

                // Не отображаем результат, если пользователь
                // уже открыл другую неисправность.
                if (currentDefectId != id) {
                    return@launch
                }

                // Показываем полученную рекомендацию
                // до завершения загрузки названий.
                _aiState.value = AiUiState(
                    isLoading = true,
                    suggestion = suggestion
                )

                // --- ПОЛУЧЕНИЕ НАЗВАНИЯ КАТЕГОРИИ ---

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

                    // Ошибка загрузки справочника
                    // не отменяет полученную рекомендацию.
                    null
                }

                // --- ПОЛУЧЕНИЕ НАЗВАНИЯ ТИПА ---

                val typeName = try {

                    referenceRepository
                        .getTypes()
                        .firstOrNull {

                            it.id == suggestion.typeId &&
                                    it.categoryId ==
                                    suggestion.categoryId
                        }
                        ?.name

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    null
                }

                // --- ОТОБРАЖЕНИЕ РЕЗУЛЬТАТА ---

                if (currentDefectId == id) {

                    _aiState.value = AiUiState(
                        isLoading = false,
                        suggestion = suggestion,
                        categoryName = categoryName,
                        typeName = typeName
                    )
                }

            } catch (e: CancellationException) {

                // Не перехватываем отмену корутины.
                throw e

            } catch (e: Exception) {

                if (currentDefectId == id) {

                    showAiError(
                        e.message
                            ?: "Не удалось выполнить анализ."
                    )
                }

            } finally {

                // Сбрасываем индикатор загрузки,
                // если анализ относится к текущему экрану.
                if (
                    currentDefectId == id &&
                    _aiState.value.isLoading
                ) {

                    _aiState.value = _aiState.value.copy(
                        isLoading = false
                    )
                }
            }
        }
    }

    /**
     * Отображает сообщение об ошибке ИИ-помощника.
     *
     * Завершает состояние загрузки и позволяет
     * пользователю повторить попытку анализа.
     *
     * @param message Текст сообщения об ошибке.
     */
    private fun showAiError(message: String) {

        _aiState.value = AiUiState(
            isLoading = false,
            errorMessage = message
        )
    }
}