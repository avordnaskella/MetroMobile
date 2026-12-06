package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.domain.model.DefectCategory
import com.example.metroosmotr.domain.model.DefectType
import com.example.metroosmotr.domain.model.Section
import com.example.metroosmotr.domain.model.Track
import com.example.metroosmotr.domain.repository.ReferenceRepository
import javax.inject.Inject

/**
 * Репозиторий справочных данных.
 * Получает актуальные справочники с сервера.
 */
class ReferenceRepositoryImpl @Inject constructor(
    private val api: MetroApiService
) : ReferenceRepository {

    override suspend fun getSections(): List<Section> {
        return api.getSections().items.map { dto ->
            Section(
                id = dto.id,
                name = dto.name,
                start = dto.start,
                end = dto.end,
                tracks = dto.tracks.map { trackDto ->
                    Track(
                        id = trackDto.id,
                        name = trackDto.name
                    )
                }
            )
        }
    }

    override suspend fun getCategories(): List<DefectCategory> {
        return api.getCategories().items.map { dto ->
            DefectCategory(
                id = dto.id,
                name = dto.name
            )
        }
    }

    override suspend fun getTypes(): List<DefectType> {
        return api.getTypes().items.map { dto ->
            DefectType(
                id = dto.id,
                name = dto.name,
                categoryId = dto.categoryId
            )
        }
    }
}