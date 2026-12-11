package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.repository.DefectSyncSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Результат синхронизации локальных неисправностей.
 *
 * Содержит статистику отправленных записей,
 * оставшихся неисправностей и возникших ошибок.
 *
 * @property sentCount Количество успешно отправленных записей.
 * @property remainingCount Общее количество неотправленных записей.
 * @property legacyCount Количество старых записей без серверной смены.
 * @property failedCount Количество ошибок отправки.
 * @property firstError Причина первой ошибки синхронизации.
 */
data class SyncReport(
    val sentCount: Int = 0,
    val remainingCount: Int = 0,
    val legacyCount: Int = 0,
    val failedCount: Int = 0,
    val firstError: String? = null
) {

    /**
     * Формирует сообщение о результате синхронизации
     * для отображения в пользовательском интерфейсе.
     *
     * @return Текстовое сообщение о результате отправки.
     */
    fun toUserMessage(): String {

        return buildString {

            append("Отправлено: $sentCount.")
            append(" Осталось: $remainingCount.")

            if (legacyCount > 0) {

                append(" Без смены: $legacyCount.")
            }

            if (failedCount > 0) {

                append(" Ошибок отправки: $failedCount.")
            }

            firstError?.let {

                append(" Причина: $it.")
            }
        }
    }
}

/**
 * Сценарий синхронизации локальных неисправностей.
 *
 * Отправляет на сервер записи, ожидающие синхронизации,
 * включая прикреплённые фотографии.
 *
 * Ошибка отправки одной неисправности не препятствует
 * обработке остальных записей.
 *
 * Старые записи без серверной смены сохраняются
 * в локальной базе и не отправляются автоматически.
 *
 * Поддерживает ручную и периодическую фоновую
 * синхронизацию через WorkManager.
 */
@Singleton
class SyncPendingDefectsUseCase @Inject constructor(
    private val syncSource: DefectSyncSource
) {

    /**
     * Общая блокировка синхронизации.
     *
     * Предотвращает одновременное выполнение ручной
     * и фоновой отправки неисправностей.
     */
    private val syncMutex = Mutex()

    /**
     * Выполняет синхронизацию накопленных неисправностей.
     *
     * Сохраняет совместимость с существующим SyncWorker.
     *
     * Старые записи без смены не считаются сетевой
     * ошибкой и не требуют автоматической повторной
     * попытки отправки.
     *
     * @return Результат выполнения синхронизации.
     */
    suspend operator fun invoke(): Result<Unit> {

        return try {

            val report = syncWithReport().getOrThrow()

            if (report.failedCount > 0) {

                Result.failure(
                    IllegalStateException(
                        report.toUserMessage()
                    )
                )

            } else {

                Result.success(Unit)
            }

        } catch (e: CancellationException) {

            // Не перехватываем отмену корутины.
            throw e

        } catch (e: Exception) {

            Result.failure(e)
        }
    }

    /**
     * Выполняет синхронизацию с подробным отчётом.
     *
     * Используется главным экраном для отображения
     * фактического количества отправленных
     * и оставшихся неисправностей.
     *
     * После завершения отправки повторно получает
     * неотправленные записи из локальной базы.
     *
     * @return Подробный результат синхронизации.
     */
    suspend fun syncWithReport(): Result<SyncReport> {

        return syncMutex.withLock {

            try {

                // Получаем записи, ожидающие отправки.
                val pendingDefects =
                    syncSource.getUnsyncedDefects()

                var successCount = 0
                var failedCount = 0

                var firstError: String? = null

                // Обрабатываем каждую неисправность отдельно.
                for (defect in pendingDefects) {

                    // Старые записи без серверной смены
                    // сохраняем, но не отправляем автоматически.
                    if (
                        defect.shiftId.isNullOrBlank() &&
                        !defect.isUploaded
                    ) {

                        continue
                    }

                    try {

                        // Репозиторий выполняет регистрацию
                        // неисправности, загрузку фотографии
                        // и сохранение состояния синхронизации.
                        val syncedDefect =
                            syncSource.pushToServer(defect)

                        // Проверяем завершённость отправки.
                        check(syncedDefect.isSynced) {

                            "Синхронизация записи не завершена"
                        }

                        successCount++

                    } catch (e: CancellationException) {

                        throw e

                    } catch (e: Exception) {

                        // Ошибка одной записи не останавливает
                        // синхронизацию остальных неисправностей.
                        failedCount++

                        if (firstError == null) {

                            firstError = getErrorMessage(e)
                        }
                    }
                }

                // Повторно получаем данные из Room.
                // Не вычисляем остаток простым вычитанием,
                // поскольку состояние базы могло измениться.
                val remainingDefects =
                    syncSource.getUnsyncedDefects()

                // Определяем количество старых записей,
                // которые не привязаны к серверной смене.
                val legacyCount = remainingDefects.count {

                    it.shiftId.isNullOrBlank() &&
                            !it.isUploaded
                }

                // Формируем итоговый отчёт синхронизации.
                Result.success(
                    SyncReport(
                        sentCount = successCount,
                        remainingCount = remainingDefects.size,
                        legacyCount = legacyCount,
                        failedCount = failedCount,
                        firstError = firstError
                    )
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                Result.failure(
                    IllegalStateException(
                        getErrorMessage(e),
                        e
                    )
                )
            }
        }
    }

    /**
     * Формирует понятное сообщение об ошибке синхронизации.
     *
     * @param error Исключение, возникшее при отправке данных.
     * @return Сообщение для пользовательского интерфейса.
     */
    private fun getErrorMessage(
        error: Exception
    ): String {

        return when (error) {

            is retrofit2.HttpException -> {

                when (error.code()) {

                    400 -> "Сервер не принял данные"

                    401 -> "Сессия истекла"

                    403 -> "Недостаточно прав"

                    404 -> "Запись не найдена на сервере"

                    409 -> "Конфликт данных"

                    413 -> "Слишком большой файл фотографии"

                    415 -> "Неподдерживаемый формат файла"

                    422 -> "Некорректные данные"

                    in 500..599 ->
                        "Сервер временно недоступен"

                    else -> "HTTP ${error.code()}"
                }
            }

            is java.net.SocketTimeoutException ->
                "Сервер долго не отвечает"

            is java.io.IOException ->
                "Ошибка сети или чтения фотографии"

            is IllegalStateException ->
                error.message ?: "Ошибка синхронизации"

            is IllegalArgumentException ->
                error.message ?: "Некорректные данные"

            else ->
                "Не удалось выполнить синхронизацию"
        }
    }
}