package com.example.metroosmotr.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateDefectRequestDto(
    val id: String,
    val sectionId: String,
    val trackId: String,
    val categoryId: Int,
    val typeId: Int,
    val picket: Int,
    val severity: String,
    val comment: String? = null,
    val shiftId: String,
    val detectedAt: String
)