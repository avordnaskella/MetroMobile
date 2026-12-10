package com.example.metroosmotr.di

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.remote.AuthInterceptor
import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.data.remote.dto.RefreshRequestDto
import com.example.metroosmotr.data.remote.dto.TokenPairDto
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL =
        "https://metro-server-api.onrender.com/api/v1/"

    @Volatile
    private var token: String? = null

    // Общая блокировка для входа, выхода
    // и обновления токенов.
    internal val sessionMutex = Mutex()

    fun setToken(newToken: String?) {
        token = newToken
    }

    // Сохраняем новую пару токенов и данные пользователя.
    internal suspend fun saveSession(
        prefs: UserPreferences,
        response: TokenPairDto
    ) {
        val user = response.user
            ?: error("Сервер не вернул данные пользователя")

        require(
            response.accessToken.isNotBlank() &&
                    response.refreshToken.isNotBlank()
        )

        prefs.saveSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = user.id,
            login = user.login,
            role = user.role
        )

        setToken(response.accessToken)
    }

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
    }

    private fun clientBuilder(): OkHttpClient.Builder {
        return OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
    }

    private fun retrofit(
        client: OkHttpClient,
        json: Json
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(
                json.asConverterFactory(
                    "application/json".toMediaType()
                )
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        prefs: UserPreferences,
        json: Json
    ): OkHttpClient {

        // Отдельный клиент для обновления токенов.
        // Предотвращает рекурсивные запросы refresh.
        val refreshApi = retrofit(
            clientBuilder().build(),
            json
        ).create(MetroApiService::class.java)

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
        }

        return clientBuilder()
            .addInterceptor(AuthInterceptor { token })
            .addInterceptor(logging)
            .authenticator { _, response ->

                val path = response.request.url.encodedPath
                val sent = response.request.header(
                    "Authorization"
                )

                // Не обновляем токены для запросов
                // авторизации и повторных попыток.
                if (
                    path.contains("/auth/") ||
                    sent.isNullOrBlank() ||
                    response.priorResponse != null
                ) {
                    return@authenticator null
                }

                val replacement = runBlocking {
                    sessionMutex.withLock {

                        val current = token
                            ?: return@withLock null

                        // Не повторяем запрос с токеном
                        // другого пользователя.
                        if (sent != "Bearer $current") {
                            return@withLock null
                        }

                        val refresh = prefs.refreshToken.first()

                        if (refresh.isNullOrBlank()) {
                            return@withLock null
                        }

                        try {
                            val pair = refreshApi.refresh(
                                RefreshRequestDto(refresh)
                            )

                            saveSession(prefs, pair)

                            token

                        } catch (e: HttpException) {

                            // Сервер отклонил refreshToken.
                            if (
                                e.code() == 401 ||
                                e.code() == 403
                            ) {
                                setToken(null)
                                prefs.clearToken()
                            }

                            null

                        } catch (e: Exception) {

                            // При временной сетевой ошибке
                            // сохранённую сессию не удаляем.
                            null
                        }
                    }
                } ?: return@authenticator null

                // Повторяем исходный запрос
                // с обновлённым accessToken.
                response.request.newBuilder()
                    .header(
                        "Authorization",
                        "Bearer $replacement"
                    )
                    .build()
            }
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        json: Json
    ): Retrofit {
        return retrofit(okHttpClient, json)
    }

    @Provides
    @Singleton
    fun provideMetroApiService(
        retrofit: Retrofit
    ): MetroApiService {
        return retrofit.create(
            MetroApiService::class.java
        )
    }
}