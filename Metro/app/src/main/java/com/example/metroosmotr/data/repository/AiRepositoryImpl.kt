package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.domain.model.AiSuggestion
import com.example.metroosmotr.domain.repository.AiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

/**
 * Реализация репозитория искусственного интеллекта.
 *
 * Выполняет запрос анализа неисправности через
 * серверный API приложения «МетроОсмотр».
 *
 * Преобразует серверную рекомендацию в доменную модель
 * и обрабатывает ошибки сетевого взаимодействия.
 *
 * Рекомендации ИИ не изменяют данные неисправности
 * автоматически.
 */
class AiRepositoryImpl @Inject constructor(
    private val api: MetroApiService
) : AiRepository {

    /**
     * Получает рекомендацию искусственного интеллекта.
     *
     * Анализ выполняется на сервере. Приложение передаёт
     * только идентификатор зарегистрированной неисправности.
     *
     * @param defectId Идентификатор неисправности.
     * @return Рекомендация искусственного интеллекта.
     */
    override suspend fun getSuggestion(
        defectId: String
    ): AiSuggestion {

        try {

            // Запрашиваем анализ неисправности.
            val response = api.getAiSuggestion(defectId)

            // Преобразуем серверный ответ
            // в доменную модель рекомендации.
            return AiSuggestion(
                typeId = response.typeId,
                categoryId = response.categoryId,
                severity = response.severity,
                summary = response.summary,
                confidence = response.confidence,
                source = response.source
            )

        } catch (e: CancellationException) {

            // Не перехватываем отмену корутины.
            throw e

        } catch (e: HttpException) {

            // Получаем код серверной ошибки.
            val errorCode = extractErrorCode(e)

            // Формируем понятное пользователю сообщение.
            val message = when (e.code()) {

                400, 422 -> {

                    "Сервер не смог обработать " +
                            "данные неисправности."
                }

                401 -> {

                    "Сессия истекла. " +
                            "Войдите в приложение снова."
                }

                403 -> {

                    "У вас нет доступа к анализу " +
                            "этой неисправности."
                }

                404 -> {

                    "Неисправность не найдена на сервере. " +
                            "Проверьте синхронизацию."
                }

                409 -> {

                    if (errorCode == "PHOTO_REQUIRED") {

                        // Сервер может не распознавать
                        // даже ранее загруженную фотографию.
                        "Сервис ИИ не смог получить " +
                                "фотографию неисправности. " +
                                "Если фотография уже " +
                                "синхронизирована, обратитесь " +
                                "к администратору."

                    } else {

                        "Сервер не может выполнить анализ " +
                                "в текущем состоянии " +
                                "неисправности."
                    }
                }

                429 -> {

                    "Слишком много запросов. " +
                            "Попробуйте позже."
                }

                in 500..599 -> {

                    "Сервис анализа временно недоступен. " +
                            "Попробуйте позже."
                }

                else -> {

                    "Не удалось выполнить анализ. " +
                            "Попробуйте ещё раз."
                }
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
     * Извлекает внутренний код ошибки из ответа сервера.
     *
     * Используется для различения ошибок,
     * имеющих одинаковый HTTP-статус.
     *
     * Если ответ не содержит ожидаемую структуру JSON,
     * возвращает null.
     *
     * @param exception Исключение HTTP-запроса.
     * @return Внутренний код серверной ошибки.
     */
    private fun extractErrorCode(
        exception: HttpException
    ): String? {

        return try {

            val responseBody = exception
                .response()
                ?.errorBody()
                ?.string()
                ?: return null

            Json.parseToJsonElement(responseBody)
                .jsonObject["error"]
                ?.jsonObject
                ?.get("code")
                ?.jsonPrimitive
                ?.content

        } catch (e: Exception) {

            null
        }
    }
}