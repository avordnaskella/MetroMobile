package com.example.metroosmotr.domain.model

import java.util.UUID

/**
 * Уровень опасности неисправности.
 */
enum class Severity { LOW, MEDIUM, CRITICAL }

/**
 * Статус обработки неисправности.
 */
enum class DefectStatus { NEW, IN_PROGRESS, FIXED, VERIFIED }

/**
 * Доменная модель неисправности.
 * Представляет собой основную сущность, с которой работает приложение.
 *
 * @property id Уникальный идентификатор (генерируется на клиенте).
 * @property sectionId Идентификатор участка метрополитена.
 * @property trackId Идентификатор пути.
 * @property categoryId Идентификатор категории объекта.
 * @property typeId Идентификатор типа неисправности.
 * @property picket Пикет (метры от начала участка).
 * @property severity Уровень опасности.
 * @property status Текущий статус.
 * @property comment Текстовый комментарий.
 * @property detectedAt Дата и время обнаружения (ISO 8601).
 * @property photoUrl Ссылка на фото неисправности.
 */
data class Defect(
    val id: String = UUID.randomUUID().toString(),
    val sectionId: String,
    val trackId: String,
    val categoryId: Int,
    val typeId: Int,
    val picket: Int,
    val severity: Severity,
    val status: DefectStatus = DefectStatus.NEW,
    val comment: String? = null,
    val detectedAt: String,
    val photoUrl: String? = null
)