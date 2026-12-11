package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.repository.DefectSyncSource
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

/**
 * Сценарий синхронизации локальных неисправностей.
 *
 * Отправляет на сервер все записи, ожидающие синхронизации.
 *
 * Ошибка отправки одной неисправности не препятствует
 * обработке остальных записей.
 *
 * Неисправности, которые не удалось отправить,
 * остаются в локальной базе для последующей обработки.
 */
class SyncPendingDefectsUseCase @Inject constructor(
    private val syncSource: DefectSyncSource
) {

    /**
     * Выполняет синхронизацию накопленных неисправностей.
     *
     * @return Успешный результат, если все записи отправлены,
     * либо ошибка с информацией о результате синхронизации.
     */
    suspend operator fun invoke(): Result<Unit> {

        return try {

            // Получаем записи, ожидающие отправки.
            val pendingDefects =
                syncSource.getUnsyncedDefects()

            if (pendingDefects.isEmpty()) {
                return Result.success(Unit)
            }

            var successCount = 0
            var failedCount = 0
            var legacyCount = 0

            var firstError: String? = null

            // Обрабатываем каждую неисправность отдельно.
            for (defect in pendingDefects) {

                // Старые записи без серверной смены
                // сохраняем, но автоматически не отправляем.
                if (
                    defect.shiftId.isNullOrBlank() &&
                    !defect.isUploaded
                ) {

                    legacyCount++

                    continue
                }

                try {

                    // Репозиторий самостоятельно выполняет
                    // регистрацию, загрузку фотографии
                    // и сохранение состояния синхронизации.
                    val syncedDefect =
                        syncSource.pushToServer(defect)

                    check(syncedDefect.isSynced) {
                        "Синхронизация записи не завершена"
                    }

                    successCount++

                } catch (e: CancellationException) {

                    // Не перехватываем отмену корутины.
                    throw e

                } catch (e: Exception) {

                    failedCount++

                    if (firstError == null) {

                        firstError = getErrorMessage(e)
                    }
                }
            }

            // Формируем итоговый результат.
            if (failedCount == 0 && legacyCount == 0) {

                Result.success(Unit)

            } else {

                val message = buildString {

                    append("Отправлено: $successCount.")

                    if (failedCount > 0) {

                        append(" Не отправлено: $failedCount.")
                    }

                    if (legacyCount > 0) {

                        append(" Старых записей без смены: ")
                        append("$legacyCount.")
                    }

                    firstError?.let {

                        append(" Причина: $it")
                    }
                }

                Result.failure(
                    IllegalStateException(message)
                )
            }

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

            else -> "Не удалось выполнить синхронизацию"
        }
    }
}