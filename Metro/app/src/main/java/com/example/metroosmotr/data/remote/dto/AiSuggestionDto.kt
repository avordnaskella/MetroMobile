package com.example.metroosmotr.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class AiSuggestionDto(
    val typeId: Int,
    val categoryId: Int,
    val severity: String,
    val summary: String,
    val confidence: Double,
    val source: String
)