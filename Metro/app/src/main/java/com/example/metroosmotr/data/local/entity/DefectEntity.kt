package com.example.metroosmotr.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сущность базы данных для хранения неисправностей.
 * Представляет собой таблицу "defects" в локальной базе SQLite.
 *
 * @property id Уникальный идентификатор (Primary Key).
 * @property sectionId Идентификатор участка.
 * @property trackId Идентификатор пути.
 * @property categoryId Категория объекта.
 * @property typeId Тип неисправности.
 * @property picket Пикет в метрах.
 * @property severity Уровень опасности (строка).
 * @property status Статус обработки (строка).
 * @property comment Текстовый комментарий.
 * @property detectedAt Время обнаружения.
 * @property photoUrl Путь к фото.
 * @property isSynced Флаг: true - отправлено на сервер, false - ожидает отправки.
 */
@Entity(tableName = "defects")
data class DefectEntity(
    @PrimaryKey val id: String,
    val sectionId: String,
    val trackId: String,
    val categoryId: Int,
    val typeId: Int,
    val picket: Int,
    val severity: String,
    val status: String,
    val comment: String?,
    val detectedAt: String,
    val photoUrl: String?,
    val isSynced: Boolean = false // флаг: отправлено на сервер или нет
)