package com.example.metroosmotr.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Общая обёртка ответа сервера для справочников.
 */
@Serializable
data class ReferenceResponse<T>(
    val items: List<T>
)

/**
 * Участок метрополитена.
 */
@Serializable
data class SectionDto(
    val id: String,
    val name: String,
    val start: Int,
    val end: Int,
    val tracks: List<TrackDto>
)

/**
 * Путь на участке.
 */
@Serializable
data class TrackDto(
    val id: String,
    val name: String
)

/**
 * Категория объекта.
 */
@Serializable
data class DefectCategoryDto(
    val id: Int,
    val name: String
)

/**
 * Тип неисправности.
 */
@Serializable
data class DefectTypeDto(
    val id: Int,
    val name: String,
    val categoryId: Int
)