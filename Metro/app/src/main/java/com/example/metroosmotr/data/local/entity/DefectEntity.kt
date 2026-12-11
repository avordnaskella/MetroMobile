package com.example.metroosmotr.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сущность неисправности в локальной базе данных Room.
 *
 * Обеспечивает хранение данных неисправности на устройстве
 * и учёт состояния её синхронизации с сервером.
 *
 * @property id Уникальный идентификатор неисправности.
 * @property sectionId Идентификатор участка.
 * @property trackId Идентификатор пути.
 * @property categoryId Идентификатор категории объекта.
 * @property typeId Идентификатор типа неисправности.
 * @property picket Расстояние от начала участка в метрах.
 * @property severity Уровень опасности неисправности.
 * @property status Текущий статус обработки.
 * @property comment Текстовый комментарий.
 * @property detectedAt Дата и время обнаружения.
 * @property photoUrl Ссылка на локальную или серверную фотографию.
 * @property isSynced Признак завершения синхронизации.
 * @property shiftId Идентификатор серверной смены.
 * @property isUploaded Признак создания записи на сервере.
 */
@Entity(tableName = "defects")
data class DefectEntity(

    @PrimaryKey
    val id: String,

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

    val isSynced: Boolean = false,

    // Для старых записей идентификатор смены
    // может отсутствовать.
    val shiftId: String? = null,

    // Позволяет повторно отправлять фотографию
    // без повторного создания неисправности.
    @ColumnInfo(defaultValue = "0")
    val isUploaded: Boolean = false
)