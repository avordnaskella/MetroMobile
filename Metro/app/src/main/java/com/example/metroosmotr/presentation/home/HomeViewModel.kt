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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * ViewModel главного экрана приложения «МетроОсмотр».
 *
 * Отвечает за отображение информации о текущей смене,
 * статистики неисправностей, роли пользователя,
 * ручную и периодическую фоновую синхронизацию.
 *
 * Количество неотправленных неисправностей определяется
 * по фактическому состоянию синхронизации, а не по
 * статусу обработки неисправности.
 *
 * После ручной синхронизации отображает подробный
 * отчёт о количестве отправленных и оставшихся записей.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val observeDefects: ObserveDefectsUseCase,
    private val syncPendingDefects: SyncPendingDefectsUseCase,
    private val observeActiveShift: ObserveActiveShiftUseCase,
    private val prefs: UserPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    // --- СОСТОЯНИЕ ГЛАВНОГО ЭКРАНА ---

    private val _uiState =
        MutableStateFlow(HomeUiState())

    val uiState = _uiState.asStateFlow()

    // --- РОЛЬ ПОЛЬЗОВАТЕЛЯ ---

    private val _userRole =
        MutableStateFlow("WORKER")

    val userRole = _userRole.asStateFlow()

    init {

        // Получаем информацию о смене и неисправностях.
        loadCombinedData()

        // Наблюдаем за ролью авторизованного пользователя.
        observeUserRole()
    }

    /**
     * Наблюдает за ролью текущего пользователя.
     *
     * Роль используется для определения доступных
     * действий и элементов главного экрана.
     */
    private fun observeUserRole() {

        viewModelScope.launch {

            prefs.userRole.collect { role ->

                _userRole.value = role
            }
        }
    }

    // --- ЗАГРУЗКА ДАННЫХ ---

    /**
     * Объединяет данные о неисправностях и активной смене.
     *
     * Количество неотправленных записей рассчитывается
     * по всем локальным неисправностям, включая записи
     * предыдущих смен.
     *
     * Критические неисправности учитываются только
     * в рамках текущей активной смены.
     *
     * При закрытии смены неотправленные записи
     * продолжают отображаться в счётчике.
     */
    private fun loadCombinedData() {

        viewModelScope.launch {

            combine(
                observeDefects(),
                observeActiveShift()
            ) { defects, shift ->

                // Учитываем все записи, синхронизация
                // которых ещё не завершена.
                val unsyncedCount = defects.count {

                    !it.isSynced
                }

                // Получаем неисправности текущей смены.
                val shiftDefects = if (shift != null) {

                    defects.filter {

                        it.shiftId == shift.id
                    }

                } else {

                    emptyList()
                }

                // Рассчитываем количество критических
                // неисправностей текущей смены.
                val criticalCount = shiftDefects.count {

                    it.severity == Severity.CRITICAL
                }

                // Формируем состояние главного экрана.
                HomeUiState(

                    currentShift = shift?.sectionName
                        ?: "Смена не открыта",

                    shiftTime = shift?.startTime
                        ?: "--:--",

                    shiftTeam = shift?.teamSize
                        ?: 0,

                    unsyncedCount = unsyncedCount,

                    criticalCount = criticalCount
                )

            }.collect { newState ->

                // Сохраняем состояние загрузки,
                // чтобы обновление Room не сбрасывало
                // индикатор ручной синхронизации.
                _uiState.update { currentState ->

                    newState.copy(
                        isLoading = currentState.isLoading
                    )
                }
            }
        }
    }

    // --- ФОНОВАЯ СИНХРОНИЗАЦИЯ ---

    /**
     * Регистрирует периодическую фоновую синхронизацию.
     *
     * Использует WorkManager для отправки накопленных
     * неисправностей при наличии сетевого подключения.
     *
     * Минимальный интервал периодической работы
     * составляет 15 минут.
     *
     * Политика KEEP предотвращает создание нескольких
     * одинаковых фоновых задач.
     */
    fun startBackgroundSync() {

        // Не запускаем фоновую работу в тестовом приложении.
        if (
            context.packageName ==
            "com.example.metroosmotr.test"
        ) return

        // Синхронизация выполняется только
        // при наличии сетевого подключения.
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Создаём периодическую задачу синхронизации.
        val syncRequest =
            PeriodicWorkRequestBuilder<SyncWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

        // Регистрируем уникальную фоновую задачу.
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                "sync_defects",
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
    }

    // --- РУЧНАЯ СИНХРОНИЗАЦИЯ ---

    /**
     * Запускает ручную синхронизацию неисправностей.
     *
     * Предотвращает повторное нажатие кнопки
     * во время выполнения текущей операции.
     *
     * Получает подробный отчёт о синхронизации,
     * содержащий количество отправленных записей,
     * оставшихся неисправностей и ошибок отправки.
     *
     * Счётчик главного экрана автоматически
     * обновляется при изменении данных в Room.
     *
     * @param onComplete Действие для отображения результата.
     */
    fun triggerManualSync(
        onComplete: (String) -> Unit
    ) {

        // Защита от повторного запуска.
        if (_uiState.value.isLoading) return

        // Отображаем индикатор загрузки.
        _uiState.update {

            it.copy(isLoading = true)
        }

        viewModelScope.launch {

            try {

                // Выполняем синхронизацию и получаем
                // подробный отчёт о её результате.
                val report = syncPendingDefects
                    .syncWithReport()
                    .getOrThrow()

                // Отображаем фактическое количество
                // отправленных и оставшихся записей.
                onComplete(
                    report.toUserMessage()
                )

            } catch (e: CancellationException) {

                // Не перехватываем отмену корутины.
                throw e

            } catch (e: Exception) {

                // Отображаем сообщение при невозможности
                // выполнить синхронизацию.
                onComplete(
                    e.message
                        ?: "Ошибка синхронизации"
                )

            } finally {

                // Сбрасываем состояние загрузки
                // независимо от результата операции.
                _uiState.update {

                    it.copy(isLoading = false)
                }
            }
        }
    }
}