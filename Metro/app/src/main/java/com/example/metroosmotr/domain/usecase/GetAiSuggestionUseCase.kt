package com.example.metroosmotr.domain.usecase

import com.example.metroosmotr.domain.model.AiSuggestion
import com.example.metroosmotr.domain.repository.AiRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class GetAiSuggestionUseCase @Inject constructor(
    private val repository: AiRepository
) {

    suspend operator fun invoke(
        defectId: String
    ): Result<AiSuggestion> {

        return try {

            Result.success(
                repository.getSuggestion(defectId)
            )

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}