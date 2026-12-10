package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.domain.model.AiSuggestion
import com.example.metroosmotr.domain.repository.AiRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

class AiRepositoryImpl @Inject constructor(
    private val api: MetroApiService
) : AiRepository {

    override suspend fun getSuggestion(
        defectId: String
    ): AiSuggestion {

        try {
            val response = api.getAiSuggestion(defectId)

            return AiSuggestion(
                typeId = response.typeId,
                categoryId = response.categoryId,
                severity = response.severity,
                summary = response.summary,
                confidence = response.confidence,
                source = response.source
            )

        } catch (e: CancellationException) {
            throw e

        } catch (e: HttpException) {

            val message = when (e.code()) {

                400, 422 ->
                    "Сервер не смог обработать данные неисправности."

                401 ->
                    "Сессия истекла. Войдите в приложение снова."

                403 ->
                    "У вас нет доступа к анализу этой неисправности."

                404 ->
                    "Неисправность не найдена на сервере. Сначала выполните синхронизацию."

                429 ->
                    "Слишком много запросов. Попробуйте позже."

                in 500..599 ->
                    "Сервис анализа временно недоступен. Попробуйте позже."

                else ->
                    "Не удалось выполнить анализ. Попробуйте ещё раз."
            }

            throw IllegalStateException(message, e)

        } catch (e: SocketTimeoutException) {

            throw IllegalStateException(
                "Сервер долго не отвечает. Повторите попытку.",
                e
            )

        } catch (e: IOException) {

            throw IllegalStateException(
                "Не удалось подключиться к серверу. Проверьте интернет.",
                e
            )
        }
    }
}