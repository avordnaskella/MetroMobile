package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.domain.model.AiSuggestion
import com.example.metroosmotr.domain.repository.AiRepository
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

/**
 * Репозиторий анализа неисправностей с помощью ИИ.
 *
 * Выполняет запрос к серверному API приложения.
 *
 * Не обращается напрямую к внешним сервисам ИИ
 * и не хранит ключи доступа к ним на устройстве.
 *
 * Результат анализа носит рекомендательный характер
 * и не изменяет данные неисправности автоматически.
 */
class AiRepositoryImpl @Inject constructor(
    private val api: MetroApiService
) : AiRepository {

    /**
     * Получает рекомендацию искусственного интеллекта.
     *
     * Для выполнения анализа неисправность должна
     * быть зарегистрирована на сервере и иметь
     * загруженную фотографию.
     *
     * @param defectId Идентификатор неисправности.
     * @return Результат анализа неисправности.
     */
    override suspend fun getSuggestion(
        defectId: String
    ): AiSuggestion {

        return try {

            val dto = api.getAiSuggestion(defectId)

            // Преобразуем серверный ответ
            // в доменную модель рекомендации.
            AiSuggestion(
                typeId = dto.typeId,
                categoryId = dto.categoryId,
                severity = dto.severity,
                summary = dto.summary,
                confidence = dto.confidence,
                source = dto.source
            )

        } catch (e: CancellationException) {

            throw e

        } catch (e: HttpException) {

            // Получаем код прикладной ошибки сервера.
            val serverErrorCode = readServerErrorCode(e)

            val message = when {

                serverErrorCode == "PHOTO_REQUIRED" ->

                    "Для анализа необходимо прикрепить " +
                            "фотографию неисправности и " +
                            "выполнить синхронизацию."

                e.code() == 400 || e.code() == 422 ->

                    "Сервер не смог обработать " +
                            "данные неисправности."

                e.code() == 401 ->

                    "Сессия истекла. " +
                            "Войдите в приложение снова."

                e.code() == 403 ->

                    "У вас нет доступа к анализу " +
                            "этой неисправности."

                e.code() == 404 ->

                    "Неисправность не найдена на сервере. " +
                            "Сначала выполните синхронизацию."

                e.code() == 409 ->

                    "Анализ пока недоступен. " +
                            "Проверьте состояние синхронизации."

                e.code() == 429 ->

                    "Слишком много запросов. " +
                            "Попробуйте позже."

                e.code() in 500..599 ->

                    "Сервис анализа временно недоступен. " +
                            "Попробуйте позже."

                else ->

                    "Не удалось выполнить анализ. " +
                            "Попробуйте ещё раз."
            }

            throw IllegalStateException(message, e)

        } catch (e: SocketTimeoutException) {

            throw IllegalStateException(
                "Сервер долго не отвечает. " +
                        "Повторите попытку.",
                e
            )

        } catch (e: IOException) {

            throw IllegalStateException(
                "Не удалось подключиться к серверу. " +
                        "Проверьте интернет.",
                e
            )
        }
    }

    /**
     * Извлекает прикладной код ошибки из ответа сервера.
     *
     * Ожидаемая структура ответа:
     * error → code.
     *
     * Например, PHOTO_REQUIRED означает отсутствие
     * загруженной фотографии неисправности.
     *
     * Содержимое ответа не записывается в Logcat,
     * чтобы избежать вывода потенциально
     * конфиденциальных данных.
     *
     * @param exception Исключение HTTP-запроса.
     * @return Код серверной ошибки или null.
     */
    private fun readServerErrorCode(
        exception: HttpException
    ): String? {

        return try {

            val responseBody = exception.response()
                ?.errorBody()
                ?.string()
                ?: return null

            JSONObject(responseBody)
                .optJSONObject("error")
                ?.optString("code")
                ?.takeIf { it.isNotBlank() }

        } catch (e: Exception) {

            null
        }
    }
}