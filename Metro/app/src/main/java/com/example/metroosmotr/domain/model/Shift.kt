package com.example.metroosmotr.domain.model
/**
 * Доменная модель смены осмотра.
 *
 * @property id Уникальный идентификатор смены.
 * @property sectionName Название участка, на котором проходит смена.
 * @property startTime Время начала смены (например, "22:00").
 * @property teamSize Количество человек в бригаде.
 * @property isActive Флаг: открыта ли смена сейчас.
 */

data class Shift(
    val id: String,
    val sectionName: String,
    val startTime: String,
    val teamSize: Int,
    val isActive: Boolean = true,
    val sectionId: String? = null,
    val inspectedAt: String? = null,
    val foremanId: String? = null,
    val memberIds: List<String> = emptyList()
)