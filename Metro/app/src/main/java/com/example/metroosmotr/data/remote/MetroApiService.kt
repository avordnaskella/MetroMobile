package com.example.metroosmotr.data.remote

import com.example.metroosmotr.data.remote.dto.*
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import okhttp3.ResponseBody
import retrofit2.http.Streaming

/**
 * Интерфейс взаимодействия с серверным API
 * приложения «МетроОсмотр».
 *
 * Содержит методы авторизации, получения справочников,
 * управления сменами, регистрации неисправностей,
 * загрузки фотографий и анализа неисправностей
 * с помощью искусственного интеллекта.
 */
interface MetroApiService {

    // --- АВТОРИЗАЦИЯ ---

    /**
     * Выполняет авторизацию пользователя.
     *
     * @param request Логин и пароль пользователя.
     * @return Пара токенов и данные пользователя.
     */
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): TokenPairDto

    /**
     * Обновляет пользовательскую сессию.
     *
     * Сервер выполняет ротацию refresh-токена,
     * возвращая новую пару токенов.
     *
     * @param request Запрос с refresh-токеном.
     * @return Новая пара токенов.
     */
    @POST("auth/refresh")
    suspend fun refresh(
        @Body request: RefreshRequestDto
    ): TokenPairDto

    // --- СПРАВОЧНЫЕ ДАННЫЕ ---

    /**
     * Получает список участков и относящихся к ним путей.
     *
     * @return Серверный справочник участков.
     */
    @GET("sections")
    suspend fun getSections(): ReferenceResponse<SectionDto>

    /**
     * Получает категории неисправностей.
     *
     * @return Серверный справочник категорий.
     */
    @GET("defect-categories")
    suspend fun getCategories():
            ReferenceResponse<DefectCategoryDto>

    /**
     * Получает типы неисправностей.
     *
     * @return Серверный справочник типов.
     */
    @GET("defect-types")
    suspend fun getTypes():
            ReferenceResponse<DefectTypeDto>

    // --- УПРАВЛЕНИЕ СМЕНАМИ ---

    /**
     * Регистрирует новую рабочую смену на сервере.
     *
     * @param request Данные создаваемой смены.
     * @return Зарегистрированная серверная смена.
     */
    @POST("shifts")
    suspend fun createShift(
        @Body request: CreateShiftRequestDto
    ): ShiftDto

    /**
     * Получает информацию о зарегистрированной смене.
     *
     * @param shiftId Уникальный идентификатор смены.
     * @return Данные смены и её статистика.
     */
    @GET("shifts/{shift_id}")
    suspend fun getShift(
        @Path("shift_id") shiftId: String
    ): ShiftDetailsDto

    // --- НЕИСПРАВНОСТИ ---

    /**
     * Получает список неисправностей с сервера.
     *
     * @param sectionId Идентификатор участка для фильтрации.
     * @param limit Максимальное количество записей.
     * @return Страница списка неисправностей.
     */
    @GET("defects")
    suspend fun getDefects(
        @Query("sectionId") sectionId: String? = null,
        @Query("limit") limit: Int = 20
    ): DefectPageDto

    /**
     * Получает отдельную неисправность по идентификатору.
     *
     * Используется в том числе для проверки существования
     * записи после прерывания сетевого запроса.
     *
     * @param defectId Идентификатор неисправности.
     * @return Серверная модель неисправности.
     */
    @GET("defects/{defect_id}")
    suspend fun getDefect(
        @Path("defect_id") defectId: String
    ): DefectDto

    /**
     * Создаёт новую неисправность на сервере.
     *
     * Использует отдельную модель запроса,
     * содержащую обязательный идентификатор смены.
     *
     * Фотография загружается отдельным запросом.
     *
     * @param request Данные новой неисправности.
     * @return Зарегистрированная неисправность.
     */
    @POST("defects")
    suspend fun createDefect(
        @Body request: CreateDefectRequestDto
    ): DefectDto

    // --- ФОТОГРАФИИ ---

    /**
     * Загружает фотографию зарегистрированной неисправности.
     *
     * Файл передаётся в формате multipart/form-data
     * с обязательным именем поля file.
     *
     * @param defectId Идентификатор неисправности.
     * @param file Файл фотографии.
     * @return Обновлённая серверная модель неисправности.
     */
    @Multipart
    @POST("defects/{defect_id}/photo")
    suspend fun uploadDefectPhoto(
        @Path("defect_id") defectId: String,
        @Part file: MultipartBody.Part
    ): DefectDto

    /**
     * Получает фотографию неисправности с удалённого сервера.
     *
     * Сервер возвращает непосредственно содержимое изображения,
     * а не JSON-объект со ссылкой на фотографию.
     *
     * Запрос выполняется через основной авторизованный
     * HTTP-клиент приложения.
     *
     * Аннотация Streaming позволяет сохранять изображение
     * в файл без предварительной загрузки всего содержимого
     * ответа в оперативную память.
     *
     * @param defectId Идентификатор неисправности.
     * @return Содержимое файла фотографии.
     */
    @Streaming
    @GET("defects/{defect_id}/photo")
    suspend fun downloadDefectPhoto(
        @Path("defect_id") defectId: String
    ): ResponseBody



    // --- ИСКУССТВЕННЫЙ ИНТЕЛЛЕКТ ---

    /**
     * Запрашивает анализ неисправности с помощью ИИ.
     *
     * Для выполнения анализа неисправность должна
     * существовать на сервере и иметь загруженную фотографию.
     *
     * @param defectId Идентификатор неисправности.
     * @return Рекомендация искусственного интеллекта.
     */
    @POST("defects/{defect_id}/ai-suggestion")
    suspend fun getAiSuggestion(
        @Path("defect_id") defectId: String
    ): AiSuggestionDto
}