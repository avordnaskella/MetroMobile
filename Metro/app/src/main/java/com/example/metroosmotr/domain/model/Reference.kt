package com.example.metroosmotr.domain.model

data class DefectCategory(
    val id: Int,
    val name: String,
)

data class DefectType(
    val id: Int,
    val name: String,
    val categoryId: Int,
)