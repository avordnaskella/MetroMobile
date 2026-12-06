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
import com.example.metroosmotr.domain.repository.FlashlightController
import com.example.metroosmotr.domain.repository.LocationProvider
import com.example.metroosmotr.domain.repository.ReferenceRepository
import com.example.metroosmotr.domain.usecase.CreateDefectUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * Загружает справочники, обрабатывает ввод данных,
 * валидацию и сохранение неисправности.
 */
@HiltViewModel
class CreateViewModel @Inject constructor(
    private val createDefectUseCase: CreateDefectUseCase,
    private val locationProvider: LocationProvider,
    private val flashlightController: FlashlightController,
    private val referenceRepository: ReferenceRepository
) : ViewModel() {

    private var currentPhotoUri: String? = null

    private val _uiState = MutableStateFlow(CreateUiState())
    val uiState: StateFlow<CreateUiState> = _uiState.asStateFlow()

    // --- СПРАВОЧНЫЕ ДАННЫЕ ---

    private var sectionItems by mutableStateOf<List<Section>>(emptyList())
    private var categoryItems by mutableStateOf<List<DefectCategory>>(emptyList())
    private var typeItems by mutableStateOf<List<DefectType>>(emptyList())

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

    val sections: List<String>
        get() = sectionItems.map { it.name }

    val tracks: List<String>
        get() = sectionItems
            .firstOrNull { it.name == selectedSection }
            ?.tracks
            ?.map { it.name }
            .orEmpty()

    val categories: List<String>
        get() = categoryItems.map { it.name }

    val types: List<String>
        get() {
            val categoryId = categoryItems
                .firstOrNull { it.name == selectedCategory }
                ?.id

            return typeItems
                .filter { it.categoryId == categoryId }
                .map { it.name }
        }

    val sectionBounds: String
        get() {
            val section = sectionItems.firstOrNull {
                it.name == selectedSection
            } ?: return ""

            return "Границы участка: ${section.start}–${section.end} м"
        }

    val canSave: Boolean
        get() = !isReferencesLoading &&
                referencesError == null &&
                selectedSection.isNotEmpty() &&
                selectedTrack.isNotEmpty() &&
                selectedCategory.isNotEmpty() &&
                selectedType.isNotEmpty()

    init {
        val currentDate = SimpleDateFormat(
            "dd.MM.yyyy, HH:mm",
            Locale.getDefault()
        ).format(Date())

        _uiState.update { it.copy(date = currentDate) }

        loadReferences()
    }

    // --- ЗАГРУЗКА СПРАВОЧНИКОВ ---

    fun loadReferences() {
        if (isReferencesLoading) return

        isReferencesLoading = true
        referencesError = null

        viewModelScope.launch {
            try {
                val loadedSections = referenceRepository.getSections()
                val loadedCategories = referenceRepository.getCategories()
                val loadedTypes = referenceRepository.getTypes()

                sectionItems = loadedSections
                categoryItems = loadedCategories
                typeItems = loadedTypes

                onSectionSelected(sections.firstOrNull().orEmpty())
                onCategorySelected(categories.firstOrNull().orEmpty())

                if (!sections.any() || !categories.any() || !typeItems.any()) {
                    referencesError = "Сервер вернул пустые справочники"
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                referencesError =
                    "Не удалось загрузить справочники. Проверьте подключение к интернету."
            } finally {
                isReferencesLoading = false
            }
        }
    }

    // --- ВЫБОР УЧАСТКА И ПУТИ ---

    fun onSectionSelected(value: String) {
        selectedSection = value
        selectedTrack = tracks.firstOrNull().orEmpty()

        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    fun onTrackSelected(value: String) {
        selectedTrack = value
    }

    // --- ВЫБОР КАТЕГОРИИ И ТИПА ---

    fun onCategorySelected(value: String) {
        selectedCategory = value
        selectedType = types.firstOrNull().orEmpty()
    }

    fun onTypeSelected(value: String) {
        selectedType = value
    }

    // --- ВВОД ДАННЫХ ---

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

    fun onMetersChange(newValue: String) {
        if (newValue.all { it.isDigit() } &&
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

    fun onCommentChange(newValue: String) {
        _uiState.update {
            it.copy(comment = newValue)
        }
    }

    fun onSeverityChange(newSeverity: Severity) {
        _uiState.update {
            it.copy(severity = newSeverity)
        }
    }

    fun onPhotoCaptured(uri: String) {
        currentPhotoUri = uri
    }

    // СОХРАНЕНИЕ

    fun saveDefect() {
        if (_uiState.value.isLoading) return

        if (!canSave) {
            showError("Выберите участок, путь, категорию и тип")
            return
        }

        val currentState = _uiState.value

        // Проверяем пикет
        val picketNumber = currentState.picket.toIntOrNull()

        if (picketNumber == null || picketNumber < 0) {
            showError("Введите корректный пикет")
            return
        }

        // Если поле метров пустое, считаем его равным нулю
        val metersNumber = if (currentState.meters.isBlank()) {
            0
        } else {
            currentState.meters.toIntOrNull()
        }

        if (metersNumber == null || metersNumber !in 0..99) {
            showError("Введите метры от 0 до 99")
            return
        }

        // Получаем расстояние в метрах
        val totalMeters = picketNumber.toLong() * 100 + metersNumber

        // Получаем выбранный участок
        val section = sectionItems.firstOrNull {
            it.name == selectedSection
        }

        val track = section?.tracks?.firstOrNull {
            it.name == selectedTrack
        }

        val category = categoryItems.firstOrNull {
            it.name == selectedCategory
        }

        val type = typeItems.firstOrNull {
            it.name == selectedType &&
                    it.categoryId == category?.id
        }

        if (section == null || track == null ||
            category == null || type == null
        ) {
            showError("Проверьте выбранные справочные данные")
            return
        }

        // Проверяем границы выбранного участка
        if (totalMeters !in section.start.toLong()..section.end.toLong()) {
            showError(
                "Пикет вне границ участка " +
                        "(${section.start}–${section.end} м)"
            )
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val now = SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                    Locale.US
                ).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date())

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
                    photoUrl = currentPhotoUri
                )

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
                showError(e.message ?: "Ошибка сохранения")
            } finally {
                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }
    private fun showError(message: String) {
        _uiState.update {
            it.copy(errorMessage = message)
        }
    }

    // --- GPS ---

    fun fetchLocation() {
        viewModelScope.launch {
            val location = locationProvider.getCurrentLocation()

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

    fun toggleFlashlight(isOn: Boolean) {
        if (isOn) {
            flashlightController.turnOn()
        } else {
            flashlightController.turnOff()
        }
    }
}