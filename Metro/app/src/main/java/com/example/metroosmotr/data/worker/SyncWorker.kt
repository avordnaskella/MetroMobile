package com.example.metroosmotr.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.metroosmotr.domain.usecase.SyncPendingDefectsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/**
 * Фоновая задача синхронизации неисправностей.
 *
 * Использует WorkManager для периодической отправки
 * локально сохранённых неисправностей и фотографий
 * на удалённый сервер.
 *
 * При возникновении ошибки неотправленные данные
 * остаются в локальной базе Room.
 *
 * Количество повторных попыток в рамках одного
 * запуска ограничено.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncPendingDefects: SyncPendingDefectsUseCase
) : CoroutineWorker(context, params) {

    companion object {

        /**
         * Максимальное количество повторных попыток
         * в рамках одного запуска фоновой задачи.
         */
        private const val MAX_RETRY_COUNT = 3
    }

    /**
     * Выполняет фоновую синхронизацию.
     *
     * При успешной отправке завершает текущую задачу.
     *
     * При возникновении ошибки запрашивает повторную
     * попытку с учётом ограничений WorkManager.
     *
     * @return Результат выполнения фоновой задачи.
     */
    override suspend fun doWork(): Result {

        return try {

            // Запускаем сценарий синхронизации.
            val result = syncPendingDefects()

            if (result.isSuccess) {

                // Все ожидающие записи успешно обработаны.
                Result.success()

            } else {

                // Часть записей могла остаться
                // неотправленной.
                retryOrFinish()
            }

        } catch (e: CancellationException) {

            // Позволяем WorkManager корректно
            // отменить выполнение фоновой задачи.
            throw e

        } catch (e: Exception) {

            // При возникновении ошибки данные
            // сохраняются в локальной базе.
            retryOrFinish()
        }
    }

    /**
     * Определяет необходимость повторного запуска.
     *
     * После исчерпания попыток завершает текущий
     * период выполнения задачи.
     *
     * Неотправленные записи остаются в Room
     * и могут быть обработаны при следующем
     * периодическом запуске или ручной синхронизации.
     *
     * @return Повторная попытка или завершение периода.
     */
    private fun retryOrFinish(): Result {

        return if (runAttemptCount < MAX_RETRY_COUNT) {

            Result.retry()

        } else {

            Result.failure()
        }
    }
}

