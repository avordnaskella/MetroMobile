package com.example.metroosmotr.data.remote

import android.util.Log
import com.example.metroosmotr.domain.model.AppError
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import retrofit2.HttpException

object NetworkErrorMapper {

    fun map(throwable: Throwable): AppError {

        if (throwable is CancellationException) {
            throw throwable
        }

        return when (throwable) {

            is UnknownHostException ->
                AppError.Network()

            is SocketTimeoutException ->
                AppError.Timeout()

            is HttpException -> {

                Log.e(
                    "MetroNetwork",
                    "HTTP ${throwable.code()}"
                )

                when (throwable.code()) {

                    400 -> AppError.Unknown(
                        "Сервер не принял данные. " +
                                "Обратитесь к администратору."
                    )

                    401 -> AppError.Unauthorized()

                    403 -> AppError.Unknown(
                        "Недостаточно прав для выполнения операции."
                    )

                    404 -> AppError.Unknown(
                        "Запрашиваемые данные не найдены."
                    )

                    409 -> AppError.Unknown(
                        "Возник конфликт данных при синхронизации."
                    )

                    422 -> AppError.Unknown(
                        "Некорректные данные. Проверьте заполненные поля."
                    )

                    in 500..599 -> AppError.Server()

                    else -> AppError.Unknown(
                        "Не удалось выполнить запрос. " +
                                "Попробуйте позже."
                    )
                }
            }

            is IOException ->
                AppError.Network()

            else -> {

                Log.e(
                    "MetroNetwork",
                    "Ошибка: ${throwable.javaClass.simpleName}"
                )

                AppError.Unknown(
                    "Произошла непредвиденная ошибка."
                )
            }
        }
    }
}