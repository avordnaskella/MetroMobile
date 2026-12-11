package com.example.metroosmotr.presentation.create

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectCategory
import com.example.metroosmotr.domain.model.DefectType
import com.example.metroosmotr.domain.model.Section
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.FlashlightController
import com.example.metroosmotr.domain.repository.LocationProvider
import com.example.metroosmotr.domain.repository.ReferenceRepository
import com.example.metroosmotr.domain.usecase.CreateDefectUseCase
import com.example.metroosmotr.domain.usecase.ObserveActiveShiftUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel для экрана создания неисправности.
 *
 * Загружает справочники, обрабатывает ввод данных,
 * валидацию и сохранение неисправности.
 *
 * Обеспечивает привязку новой неисправности
 * к зарегистрированной серверной смене.
 *
 * Сохраняет фотографию локально для последующей
 * отправки на сервер при синхронизации.
 */
@HiltViewModel
class CreateViewModel @Inject constructor(
    private val createDefectUseCase: CreateDefectUseCase,
    private val locationProvider: LocationProvider,
    private val flashlightController: FlashlightController,
    private val referenceRepository: ReferenceRepository,
    private val observeActiveShift: ObserveActiveShiftUseCase
) : ViewModel() {

    // URI фотографии, полученной с камеры или из галереи.
    private var currentPhotoUri: String? = null

    private val _uiState = MutableStateFlow(CreateUiState())
    val uiState: StateFlow<CreateUiState> = _uiState.asStateFlow()

    // --- ТЕКУЩАЯ СМЕНА ---

    private var activeShift by mutableStateOf<Shift?>(null)

    // Признак получения первоначального состояния смены.
    private var isShiftLoaded by mutableStateOf(false)

    // --- СПРАВОЧНЫЕ ДАННЫЕ ---

    private var sectionItems by mutableStateOf<List<Section>>(
        emptyList()
    )

    private var categoryItems by mutableStateOf<List<DefectCategory>>(
        emptyList()
    )

    private var typeItems by mutableStateOf<List<DefectType>>(
        emptyList()
    )

    var isReferencesLoading by mutableStateOf(false)
        private set

    var referencesError by mutableStateOf<String?>(null)
        private set

    // --- ВЫБРАННЫЕ ЗНАЧЕНИЯ ---

    var selectedSection by mutableStateOf("")
        private set

    var selectedTrack by mutableStateOf("")
        private set

    var selectedCategory by mutableStateOf("")
        private set

    var selectedType by mutableStateOf("")
        private set

    // --- СПИСКИ ДЛЯ UI ---

    /**
     * Список участков, доступных в рамках текущей смены.
     *
     * Не позволяет зарегистрировать неисправность
     * на участке, не относящемся к открытой смене.
     */
    val sections: List<String>
        get() = sectionItems
            .filter {
                it.id == activeShift?.sectionId
            }
            .map { it.name }

    /**
     * Список путей выбранного участка.
     */
    val tracks: List<String>
        get() = sectionItems
            .firstOrNull {
                it.name == selectedSection &&
                        it.id == activeShift?.sectionId
            }
            ?.tracks
            ?.map { it.name }
            .orEmpty()

    /**
     * Список доступных категорий неисправностей.
     */
    val categories: List<String>
        get() = categoryItems.map { it.name }

    /**
     * Список типов неисправностей выбранной категории.
     */
    val types: List<String>
        get() {

            val categoryId = categoryItems
                .firstOrNull {
                    it.name == selectedCategory
                }
                ?.id

            return typeItems
                .filter {
                    it.categoryId == categoryId
                }
                .map { it.name }
        }

    /**
     * Текстовое описание границ выбранного участка.
     */
    val sectionBounds: String
        get() {

            val section = sectionItems.firstOrNull {
                it.name == selectedSection &&
                        it.id == activeShift?.sectionId
            } ?: return ""

            return "Границы участка: ${section.start}–${section.end} м"
        }

    /**
     * Определяет возможность сохранения неисправности.
     *
     * Сохранение доступно только при наличии активной
     * серверной смены и корректно выбранных справочных данных.
     */
    val canSave: Boolean
        get() = isShiftLoaded &&
                activeShift != null &&
                !activeShift?.sectionId.isNullOrBlank() &&
                !isReferencesLoading &&
                referencesError == null &&
                selectedSection.isNotEmpty() &&
                selectedSection in sections &&
                selectedTrack.isNotEmpty() &&
                selectedTrack in tracks &&
                selectedCategory.isNotEmpty() &&
                selectedType.isNotEmpty()

    init {

        // Формируем дату для отображения в интерфейсе.
        val currentDate = SimpleDateFormat(
            "dd.MM.yyyy, HH:mm",
            Locale.getDefault()
        ).format(Date())

        _uiState.update {
            it.copy(date = currentDate)
        }

        // Получаем состояние текущей смены.
        observeShift()

        // Загружаем справочные данные.
        loadReferences()
    }

    // --- НАБЛЮДЕНИЕ ЗА ТЕКУЩЕЙ СМЕНОЙ ---

    /**
     * Наблюдает за активной сменой.
     *
     * При закрытии смены блокирует сохранение
     * новых неисправностей.
     *
     * При изменении смены обновляет доступный участок.
     */
    private fun observeShift() {

        viewModelScope.launch {

            observeActiveShift().collect { shift ->

                val previousShiftId = activeShift?.id

                activeShift = shift
                isShiftLoaded = true

                if (shift == null) {

                    selectedSection = ""
                    selectedTrack = ""

                    showError(
                        "Смена закрыта. Создание неисправности недоступно."
                    )

                } else if (previousShiftId != shift.id) {

                    // Не переносим введённые данные автоматически
                    // в другую смену, если смена изменилась.
                    if (previousShiftId != null) {

                        currentPhotoUri = null

                        _uiState.update {
                            it.copy(
                                picket = "",
                                meters = "",
                                comment = "",
                                gpsCoordinates = "",
                                severity = Severity.LOW,
                                isSuccess = false
                            )
                        }
                    }

                    // Выбираем участок, закреплённый за сменой.
                    updateSectionForShift()
                }
            }
        }
    }

    /**
     * Устанавливает участок текущей смены.
     *
     * Вызывается после получения смены
     * или завершения загрузки справочников.
     */
    private fun updateSectionForShift() {

        val shift = activeShift ?: return

        val section = sectionItems.firstOrNull {
            it.id == shift.sectionId
        }

        if (section != null) {

            onSectionSelected(section.name)

        } else {

            selectedSection = ""
            selectedTrack = ""

            if (!isReferencesLoading && sectionItems.isNotEmpty()) {

                showError(
                    "Участок текущей смены отсутствует в справочнике"
                )
            }
        }
    }

    // --- ЗАГРУЗКА СПРАВОЧНИКОВ ---

    /**
     * Загружает участки, категории и типы неисправностей.
     *
     * После загрузки автоматически выбирает участок
     * текущей смены и первую доступную категорию.
     */
    fun loadReferences() {

        if (isReferencesLoading) return

        isReferencesLoading = true
        referencesError = null

        viewModelScope.launch {

            try {

                val loadedSections =
                    referenceRepository.getSections()

                val loadedCategories =
                    referenceRepository.getCategories()

                val loadedTypes =
                    referenceRepository.getTypes()

                sectionItems = loadedSections
                categoryItems = loadedCategories
                typeItems = loadedTypes

                // Выбираем не первый участок справочника,
                // а участок зарегистрированной смены.
                updateSectionForShift()

                onCategorySelected(
                    categories.firstOrNull().orEmpty()
                )

                if (
                    loadedSections.isEmpty() ||
                    loadedCategories.isEmpty() ||
                    loadedTypes.isEmpty()
                ) {

                    referencesError =
                        "Сервер вернул пустые справочники"
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                referencesError =
                    "Не удалось загрузить справочники. " +
                            "Проверьте подключение к интернету."

            } finally {

                isReferencesLoading = false

                // Проверяем наличие участка после загрузки.
                if (
                    activeShift != null &&
                    referencesError == null &&
                    sections.isEmpty()
                ) {

                    showError(
                        "Участок текущей смены отсутствует в справочнике"
                    )
                }
            }
        }
    }

    // --- ВЫБОР УЧАСТКА И ПУТИ ---

    /**
     * Устанавливает выбранный участок.
     *
     * Допускается только участок активной смены.
     *
     * @param value Название участка.
     */
    fun onSectionSelected(value: String) {

        if (value !in sections) return

        selectedSection = value
        selectedTrack = tracks.firstOrNull().orEmpty()

        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    /**
     * Устанавливает выбранный путь.
     *
     * @param value Название пути.
     */
    fun onTrackSelected(value: String) {

        if (value !in tracks) return

        selectedTrack = value
    }

    // --- ВЫБОР КАТЕГОРИИ И ТИПА ---

    /**
     * Устанавливает категорию неисправности
     * и обновляет список доступных типов.
     *
     * @param value Название категории.
     */
    fun onCategorySelected(value: String) {

        selectedCategory = value
        selectedType = types.firstOrNull().orEmpty()
    }

    /**
     * Устанавливает выбранный тип неисправности.
     *
     * @param value Название типа.
     */
    fun onTypeSelected(value: String) {

        selectedType = value
    }

    // --- ВВОД ДАННЫХ ---

    /**
     * Обрабатывает ввод номера пикета.
     *
     * Допускает только цифровые значения.
     *
     * @param newValue Новое значение пикета.
     */
    fun onPicketChange(newValue: String) {

        if (newValue.all { it.isDigit() }) {

            _uiState.update {
                it.copy(
                    picket = newValue,
                    errorMessage = null
                )
            }
        }
    }

    /**
     * Обрабатывает ввод дополнительных метров.
     *
     * Допускает не более двух цифр.
     *
     * @param newValue Количество метров после пикета.
     */
    fun onMetersChange(newValue: String) {

        if (
            newValue.all { it.isDigit() } &&
            newValue.length <= 2
        ) {

            _uiState.update {
                it.copy(
                    meters = newValue,
                    errorMessage = null
                )
            }
        }
    }

    /**
     * Обновляет комментарий к неисправности.
     *
     * @param newValue Текст комментария.
     */
    fun onCommentChange(newValue: String) {

        _uiState.update {
            it.copy(comment = newValue)
        }
    }

    /**
     * Устанавливает уровень опасности неисправности.
     *
     * @param newSeverity Выбранный уровень опасности.
     */
    fun onSeverityChange(newSeverity: Severity) {

        _uiState.update {
            it.copy(severity = newSeverity)
        }
    }

    /**
     * Сохраняет URI фотографии неисправности.
     *
     * Фотография хранится на устройстве до момента
     * успешной отправки на сервер.
     *
     * @param uri URI локального изображения.
     */
    fun onPhotoCaptured(uri: String) {

        currentPhotoUri = uri
    }

    // --- СОХРАНЕНИЕ НЕИСПРАВНОСТИ ---

    /**
     * Проверяет введённые данные и сохраняет неисправность.
     *
     * Неисправность привязывается к текущей серверной смене.
     *
     * Пикет и дополнительные метры преобразуются
     * в общее расстояние от начала участка.
     *
     * Новая запись сохраняется в локальной базе
     * с признаком незавершённой синхронизации.
     */
    fun saveDefect() {

        // Защита от повторного сохранения.
        if (
            _uiState.value.isLoading ||
            _uiState.value.isSuccess
        ) return

        // Проверяем наличие зарегистрированной смены.
        val shift = activeShift

        if (
            !isShiftLoaded ||
            shift == null ||
            shift.sectionId.isNullOrBlank()
        ) {

            showError(
                "Сначала необходимо открыть смену"
            )

            return
        }

        if (!canSave) {

            showError(
                "Выберите участок, путь, категорию и тип"
            )

            return
        }

        val currentState = _uiState.value

        // Проверяем пикет.
        val picketNumber = currentState.picket.toIntOrNull()

        if (picketNumber == null || picketNumber < 0) {

            showError("Введите корректный пикет")

            return
        }

        // Если поле метров пустое,
        // считаем его равным нулю.
        val metersNumber = if (currentState.meters.isBlank()) {

            0

        } else {

            currentState.meters.toIntOrNull()
        }

        if (metersNumber == null || metersNumber !in 0..99) {

            showError("Введите метры от 0 до 99")

            return
        }

        // Получаем расстояние в метрах.
        // Long используется для защиты от переполнения.
        val totalMeters =
            picketNumber.toLong() * 100 + metersNumber

        // Получаем выбранный участок.
        val section = sectionItems.firstOrNull {
            it.name == selectedSection &&
                    it.id == shift.sectionId
        }

        // Получаем выбранный путь.
        val track = section?.tracks?.firstOrNull {
            it.name == selectedTrack
        }

        // Получаем выбранную категорию.
        val category = categoryItems.firstOrNull {
            it.name == selectedCategory
        }

        // Получаем тип, принадлежащий выбранной категории.
        val type = typeItems.firstOrNull {
            it.name == selectedType &&
                    it.categoryId == category?.id
        }

        if (
            section == null ||
            track == null ||
            category == null ||
            type == null
        ) {

            showError(
                "Проверьте выбранные справочные данные"
            )

            return
        }

        // Проверяем соответствие участка текущей смене.
        if (section.id != shift.sectionId) {

            showError(
                "Выбранный участок не соответствует текущей смене"
            )

            return
        }

        // Проверяем границы выбранного участка.
        if (
            totalMeters !in
            section.start.toLong()..section.end.toLong()
        ) {

            showError(
                "Пикет вне границ участка " +
                        "(${section.start}–${section.end} м)"
            )

            return
        }

        // Сохраняем URI фотографии на момент нажатия кнопки.
        val photoUri = currentPhotoUri

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {

            try {

                // Повторно проверяем смену непосредственно
                // перед сохранением неисправности.
                val actualShift = observeActiveShift().first()

                if (
                    actualShift == null ||
                    actualShift.id != shift.id ||
                    actualShift.sectionId != section.id
                ) {

                    showError(
                        "Текущая смена изменилась. " +
                                "Проверьте данные неисправности."
                    )

                    return@launch
                }

                // Формируем дату и время обнаружения
                // в формате ISO 8601 с часовым поясом UTC.
                val now = SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                    Locale.US
                ).apply {

                    timeZone = TimeZone.getTimeZone("UTC")

                }.format(Date())

                // Создаём доменную модель неисправности.
                val newDefect = Defect(

                    id = UUID.randomUUID().toString(),

                    sectionId = section.id,
                    trackId = track.id,
                    categoryId = category.id,
                    typeId = type.id,

                    picket = totalMeters.toInt(),

                    severity = currentState.severity,
                    comment = currentState.comment,
                    detectedAt = now,

                    // Локальная фотография будет отправлена
                    // отдельным запросом при синхронизации.
                    photoUrl = photoUri,

                    // Настоящий идентификатор серверной смены.
                    shiftId = actualShift.id,

                    // Новая запись ещё не отправлена на сервер.
                    isSynced = false,
                    isUploaded = false
                )

                // Сохраняем неисправность через UseCase.
                val result = createDefectUseCase(newDefect)

                if (result.isSuccess) {

                    _uiState.update {
                        it.copy(isSuccess = true)
                    }

                } else {

                    showError(
                        result.exceptionOrNull()?.message
                            ?: "Ошибка сохранения"
                    )
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showError(
                    e.message ?: "Ошибка сохранения"
                )

            } finally {

                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }

    /**
     * Устанавливает сообщение об ошибке.
     *
     * @param message Текст сообщения.
     */
    private fun showError(message: String) {

        _uiState.update {
            it.copy(errorMessage = message)
        }
    }

    // --- GPS ---

    /**
     * Получает текущее местоположение устройства.
     *
     * При успешном определении координат
     * обновляет состояние пользовательского интерфейса.
     */
    fun fetchLocation() {

        viewModelScope.launch {

            val location =
                locationProvider.getCurrentLocation()

            if (location != null) {

                _uiState.update {
                    it.copy(
                        gpsCoordinates =
                            "GPS: ${location.first}, ${location.second}"
                    )
                }

            } else {

                showError("Геолокация недоступна")
            }
        }
    }

    // --- ФОНАРИК ---

    /**
     * Управляет фонариком устройства.
     *
     * Используется при осмотре объектов
     * в условиях недостаточной освещённости.
     *
     * @param isOn Требуемое состояние фонарика.
     */
    fun toggleFlashlight(isOn: Boolean) {

        if (isOn) {

            flashlightController.turnOn()

        } else {

            flashlightController.turnOff()
        }
    }
}