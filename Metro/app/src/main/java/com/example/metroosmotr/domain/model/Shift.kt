package com.example.metroosmotr.domain.model

data class Shift(
    val id: String,
    val sectionName: String,
    val startTime: String,
    val teamSize: Int,
    val isActive: Boolean = true
)