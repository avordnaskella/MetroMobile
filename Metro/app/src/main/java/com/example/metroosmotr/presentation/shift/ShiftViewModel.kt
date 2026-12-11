package com.example.metroosmotr.presentation.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Section
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ReferenceRepository
import com.example.metroosmotr.domain.repository.ShiftRepository
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import com.example.metroosmotr.domain.usecase.ObserveDefectsUseCase
import com.example.metroosmotr.domain.usecase.ShiftSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

/**
 * Состояние пользовательского интерфейса экрана смены.
 *
 * @property shift Текущая активная смена.
 * @property summary Сводная статистика текущей смены.
 * @property defects Список неисправностей текущей смены.
 * @property sections Список доступных участков.
 * @property selectedSection Выбранный участок для открытия смены.
 * @property isLoading Признак выполнения операции.
 * @property isSectionsLoading Признак загрузки справочника участков.
 * @property errorMessage Сообщение об ошибке.
 */
data class ShiftUiState(
    val shift: Shift? = null,
    val summary: ShiftSummary = ShiftSummary(
        0, 0, 0, 0, 0, 0, 0
    ),
    val defects: List<Defect> = emptyList(),
    val sections: List<Section> = emptyList(),
    val selectedSection: Section? = null,
    val isLoading: Boolean = false,
    val isSectionsLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel экрана управления сменой.
 *
 * Отвечает за получение активной смены, загрузку справочника
 * участков, открытие смены на сервере, локальное закрытие
 * смены и формирование статистики.
 *
 * Неисправности предыдущих смен сохраняются в локальной
 * базе, но не включаются в статистику текущей смены.
 */
@HiltViewModel
class ShiftViewModel @Inject constructor(
    private val observeActiveShift: ObserveActiveShiftUseCase,
    private val observeDefects: ObserveDefectsUseCase,
    private val prefs: UserPreferences,
    private val shiftRepository: ShiftRepository,
    private val referenceRepository: ReferenceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftUiState())
    val uiState = _uiState.asStateFlow()

    private val _userRole = MutableStateFlow("WORKER")
    val userRole = _userRole.asStateFlow()

    init {
        observeUserRole()
        observeShiftData()
        loadSections()
    }

    /**
     * Наблюдает за ролью авторизованного пользователя.
     *
     * Используется для ограничения доступа к операциям
     * открытия и закрытия смены.
     */
    private fun observeUserRole() {
        viewModelScope.launch {
            prefs.userRole.collect { role ->
                _userRole.value = role
            }
        }
    }

    /**
     * Наблюдает за активной сменой и неисправностями.
     *
     * Объединяет потоки данных и автоматически обновляет
     * статистику при изменении локальной базы или смены.
     */
    private fun observeShiftData() {
        viewModelScope.launch {

            combine(
                observeActiveShift(),
                observeDefects()
            ) { shift, defects ->

                // Отбираем только неисправности текущей смены.
                // Старые записи без shiftId не включаем.
                val shiftDefects = if (shift != null) {
                    defects.filter {
                        it.shiftId == shift.id
                    }
                } else {
                    emptyList()
                }

                Triple(
                    shift,
                    shiftDefects,
                    calculateSummary(shiftDefects)
                )

            }.collect { (shift, defects, summary) ->

                _uiState.update {
                    it.copy(
                        shift = shift,
                        defects = defects,
                        summary = summary
                    )
                }
            }
        }
    }

    /**
     * Формирует статистику неисправностей текущей смены.
     *
     * Сохраняет существующие категории статистики
     * и распределение по уровням опасности.
     *
     * @param defects Неисправности текущей смены.
     * @return Сводная статистика смены.
     */
    private fun calculateSummary(
        defects: List<Defect>
    ): ShiftSummary {

        return ShiftSummary(
            criticalCount = defects.count {
                it.severity == Severity.CRITICAL
            },
            mediumCount = defects.count {
                it.severity == Severity.MEDIUM
            },
            lowCount = defects.count {
                it.severity == Severity.LOW
            },
            railCount = defects.count {
                it.categoryId == 1
            },
            fastenerCount = defects.count {
                it.categoryId == 2
            },
            earthworkCount = defects.count {
                it.categoryId == 3
            },
            tunnelCount = defects.count {
                it.categoryId == 4
            }
        )
    }

    /**
     * Загружает список участков из серверного справочника.
     *
     * При успешной загрузке сохраняет ранее выбранный
     * участок либо выбирает первый доступный участок.
     */
    fun loadSections() {

        if (_uiState.value.isSectionsLoading) return

        _uiState.update {
            it.copy(
                isSectionsLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {

                val sections = referenceRepository.getSections()

                _uiState.update { state ->

                    val selectedSection = sections.firstOrNull {
                        it.id == state.selectedSection?.id
                    } ?: sections.firstOrNull()

                    state.copy(
                        sections = sections,
                        selectedSection = selectedSection,
                        errorMessage = if (sections.isEmpty()) {
                            "Список участков пуст"
                        } else {
                            null
                        }
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        errorMessage =
                            "Не удалось загрузить участки. " +
                                    "Проверьте подключение к интернету."
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(isSectionsLoading = false)
                }
            }
        }
    }

    /**
     * Устанавливает выбранный участок.
     *
     * @param section Участок из серверного справочника.
     */
    fun selectSection(section: Section) {

        if (_uiState.value.isLoading) return

        val availableSection = _uiState.value.sections
            .firstOrNull { it.id == section.id }
            ?: return

        _uiState.update {
            it.copy(
                selectedSection = availableSection,
                errorMessage = null
            )
        }
    }

    /**
     * Открывает новую смену на сервере.
     *
     * Создаёт уникальный идентификатор смены и передаёт
     * выбранный участок в репозиторий.
     *
     * Смена считается открытой только после успешного
     * ответа сервера и сохранения данных в DataStore.
     */
    fun startNewShift() {

        val state = _uiState.value

        // Защита от повторного нажатия кнопки.
        if (state.isLoading || state.isSectionsLoading) return

        if (state.shift != null) return

        if (_userRole.value != "FOREMAN") {

            _uiState.update {
                it.copy(
                    errorMessage =
                        "Открыть смену может только бригадир"
                )
            }

            return
        }

        val section = state.selectedSection

        if (section == null) {

            _uiState.update {
                it.copy(
                    errorMessage = "Выберите участок"
                )
            }

            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {

                // Формируем время для отображения в интерфейсе.
                val startTime = SimpleDateFormat(
                    "HH:mm",
                    Locale.getDefault()
                ).format(Date())

                // Создаём смену с реальным идентификатором участка.
                val shift = Shift(
                    id = UUID.randomUUID().toString(),
                    sectionName = section.name,
                    startTime = startTime,
                    teamSize = 0,
                    isActive = true,
                    sectionId = section.id,
                    memberIds = emptyList()
                )

                // Репозиторий отправляет запрос на сервер
                // и сохраняет подтверждённую смену локально.
                shiftRepository.startShift(shift)

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        errorMessage = getOperationError(
                            e,
                            "Не удалось открыть смену"
                        )
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }

    /**
     * Закрывает текущую смену на устройстве.
     *
     * Закрытие выполняется локально, поскольку сервер
     * не предоставляет отдельного метода закрытия смены.
     *
     * Неисправности и фотографии не удаляются.
     *
     * @param onComplete Действие после успешного закрытия.
     */
    fun closeShift(onComplete: () -> Unit) {

        if (_uiState.value.isLoading) return

        val shift = _uiState.value.shift ?: return

        if (_userRole.value != "FOREMAN") {

            _uiState.update {
                it.copy(
                    errorMessage =
                        "Закрыть смену может только бригадир"
                )
            }

            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {

                shiftRepository.closeShift(shift.id)

                onComplete()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        errorMessage = getOperationError(
                            e,
                            "Не удалось закрыть смену"
                        )
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }

    /**
     * Очищает сообщение об ошибке.
     *
     * Используется после закрытия уведомления
     * или перед повторным выполнением операции.
     */
    fun clearError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    /**
     * Формирует понятное пользователю сообщение об ошибке.
     *
     * @param error Исключение, возникшее при выполнении операции.
     * @param defaultMessage Сообщение для неизвестной ошибки.
     * @return Текст сообщения для пользовательского интерфейса.
     */
    private fun getOperationError(
        error: Exception,
        defaultMessage: String
    ): String {

        return when (error) {

            is retrofit2.HttpException -> {
                when (error.code()) {

                    400 -> "Сервер не принял данные смены"

                    401 -> "Сессия истекла. Войдите снова"

                    403 -> "Недостаточно прав для выполнения операции"

                    409 -> "Конфликт данных смены на сервере"

                    422 -> "Некорректные данные смены"

                    in 500..599 ->
                        "Сервер временно недоступен"

                    else -> defaultMessage
                }
            }

            is java.net.SocketTimeoutException ->
                "Сервер долго не отвечает. Повторите попытку"

            is java.io.IOException ->
                "Проверьте подключение к интернету"

            is IllegalStateException ->
                error.message ?: defaultMessage

            else -> defaultMessage
        }
    }
}