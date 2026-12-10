package com.example.metroosmotr.domain.model

data class AiSuggestion(
    val typeId: Int,
    val categoryId: Int,
    val severity: String,
    val summary: String,
    val confidence: Double,
    val source: String
)