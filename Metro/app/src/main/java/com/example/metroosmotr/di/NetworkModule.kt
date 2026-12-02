package com.example.metroosmotr.di

import com.example.metroosmotr.data.remote.AuthInterceptor
import com.example.metroosmotr.data.remote.MetroApiService
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
/**
 * Модуль Hilt для предоставления зависимостей сетевого слоя.
 * Настраивает Retrofit, OkHttpClient и JSON-сериализацию.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {


    private var token: String? = null

    fun setToken(newToken: String?) {
        token = newToken
    }

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            // Теперь переменная token существует
            .addInterceptor(AuthInterceptor { token })
            .addInterceptor(logging)
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        val baseUrl = "https://metro-server-api.onrender.com/api/v1/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideMetroApiService(retrofit: Retrofit): MetroApiService {
        return retrofit.create(MetroApiService::class.java)
    }
}