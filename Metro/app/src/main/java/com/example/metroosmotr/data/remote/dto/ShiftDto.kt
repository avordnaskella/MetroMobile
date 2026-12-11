package com.example.metroosmotr.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateShiftRequestDto(
    val id: String,
    val sectionId: String,
    val memberIds: List<String>,
    val inspectedAt: String
)

@Serializable
data class ShiftDto(
    val id: String,
    val sectionId: String,
    val foremanId: String,
    val memberIds: List<String>,
    val inspectedAt: String
)

@Serializable
data class ShiftDetailsDto(
    val id: String,
    val sectionId: String,
    val foremanId: String,
    val memberIds: List<String>,
    val inspectedAt: String,
    val totalDefects: Int,
    val byCategory: Map<String, Int>,
    val bySeverity: Map<String, Int>
)