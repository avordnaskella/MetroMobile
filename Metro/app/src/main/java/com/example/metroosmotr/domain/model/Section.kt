package com.example.metroosmotr.domain.model

/**
 * Доменная модель участка метрополитена (перегона).
 *
 * @property id Уникальный идентификатор участка.
 * @property name Название участка (например, "Перегон А — Б").
 * @property start Начало участка в метрах.
 * @property end Конец участка в метрах.
 * @property tracks Список путей на данном участке.
 */
data class Section(
    val id: String,
    val name: String,
    val start: Int,
    val end: Int,
    val tracks: List<Track>,
)
/**
 * Доменная модель пути.
 *
 * @property id Уникальный идентификатор пути.
 * @property name Название пути (например, "Главный путь 1").
 */
data class Track(
    val id: String,
    val name: String,
)
