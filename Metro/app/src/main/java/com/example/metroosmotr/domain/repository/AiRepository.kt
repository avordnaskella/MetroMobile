package com.example.metroosmotr.domain.repository

import com.example.metroosmotr.domain.model.AiSuggestion

interface AiRepository {

    suspend fun getSuggestion(
        defectId: String
    ): AiSuggestion
}