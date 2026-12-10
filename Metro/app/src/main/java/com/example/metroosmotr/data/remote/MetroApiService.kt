package com.example.metroosmotr.data.remote

import com.example.metroosmotr.data.remote.dto.*
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MetroApiService {

    // Неисправности

    @GET("defects")
    suspend fun getDefects(
        @Query("sectionId") sectionId: String? = null,
        @Query("limit") limit: Int = 20
    ): DefectPageDto

    @POST("defects")
    suspend fun createDefect(
        @Body defect: DefectDto
    ): DefectDto

    // Авторизация

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): TokenPairDto

    @POST("auth/refresh")
    suspend fun refresh(
        @Body request: RefreshRequestDto
    ): TokenPairDto

    // Справочники

    @GET("sections")
    suspend fun getSections():
            ReferenceResponse<SectionDto>

    @GET("defect-categories")
    suspend fun getCategories():
            ReferenceResponse<DefectCategoryDto>

    @GET("defect-types")
    suspend fun getTypes():
            ReferenceResponse<DefectTypeDto>

    // Анализ неисправности с помощью ИИ

    @POST("defects/{defect_id}/ai-suggestion")
    suspend fun getAiSuggestion(
        @Path("defect_id") defectId: String
    ): AiSuggestionDto
}