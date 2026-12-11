package com.example.metroosmotr.data.mapper

import com.example.metroosmotr.data.local.entity.DefectEntity
import com.example.metroosmotr.data.remote.dto.CreateDefectRequestDto
import com.example.metroosmotr.data.remote.dto.DefectDto
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.model.Severity
import javax.inject.Inject

/**
 * Преобразователь моделей неисправностей.
 *
 * Обеспечивает преобразование данных между слоями приложения:
 * - DTO — данные, получаемые от сервера и отправляемые на сервер;
 * - Entity — данные, хранящиеся в локальной базе Room;
 * - Domain — доменная модель, используемая бизнес-логикой приложения.
 *
 * Учитывает принадлежность неисправности к смене,
 * состояние отправки записи и завершённость синхронизации.
 */
class DefectMapper @Inject constructor() {

    /**
     * Преобразует серверную модель неисправности в доменную.
     *
     * Неисправность, полученная от сервера, считается
     * зарегистрированной и синхронизированной.
     *
     * @param dto Модель неисправности, полученная от сервера.
     * @return Доменная модель неисправности.
     */
    fun mapDtoToDomain(dto: DefectDto): Defect {
        return Defect(
            id = dto.id,
            sectionId = dto.sectionId,
            trackId = dto.trackId,
            categoryId = dto.categoryId,
            typeId = dto.typeId,
            picket = dto.picket,

            // Преобразуем строковое значение уровня опасности.
            severity = runCatching {
                Severity.valueOf(dto.severity)
            }.getOrDefault(Severity.LOW),

            // Преобразуем строковое значение статуса.
            status = runCatching {
                DefectStatus.valueOf(dto.status)
            }.getOrDefault(DefectStatus.NEW),

            comment = dto.comment,
            detectedAt = dto.detectedAt,
            photoUrl = dto.photoUrl,
            shiftId = dto.shiftId,

            // Запись уже существует на сервере.
            isSynced = true,
            isUploaded = true
        )
    }

    /**
     * Преобразует доменную модель в серверную модель DTO.
     *
     * Сохраняет совместимость с существующими компонентами
     * приложения, использующими полную модель неисправности.
     *
     * Для создания новой неисправности на сервере необходимо
     * использовать метод mapDomainToCreateRequest().
     *
     * @param defect Доменная модель неисправности.
     * @return Серверная модель неисправности.
     */
    fun mapDomainToDto(defect: Defect): DefectDto {
        return DefectDto(
            id = defect.id,
            sectionId = defect.sectionId,
            trackId = defect.trackId,
            categoryId = defect.categoryId,
            typeId = defect.typeId,
            picket = defect.picket,
            severity = defect.severity.name,
            status = defect.status.name,
            comment = defect.comment,
            detectedAt = defect.detectedAt,
            photoUrl = defect.photoUrl,
            shiftId = defect.shiftId
        )
    }

    /**
     * Формирует запрос на создание неисправности на сервере.
     *
     * Использует структуру данных, предусмотренную методом
     * POST /api/v1/defects.
     *
     * Идентификатор смены является обязательным.
     * Локальная ссылка на фотографию не передаётся,
     * поскольку фотография загружается отдельным запросом.
     *
     * @param defect Доменная модель неисправности.
     * @return DTO запроса на создание неисправности.
     * @throws IllegalArgumentException Если идентификатор смены отсутствует.
     */
    fun mapDomainToCreateRequest(
        defect: Defect
    ): CreateDefectRequestDto {

        val shiftId = defect.shiftId

        // Проверяем наличие идентификатора серверной смены.
        require(!shiftId.isNullOrBlank()) {
            "Неисправность не привязана к серверной смене"
        }

        return CreateDefectRequestDto(
            id = defect.id,
            sectionId = defect.sectionId,
            trackId = defect.trackId,
            categoryId = defect.categoryId,
            typeId = defect.typeId,
            picket = defect.picket,
            severity = defect.severity.name,
            comment = defect.comment,
            shiftId = shiftId,
            detectedAt = defect.detectedAt
        )
    }

    /**
     * Преобразует сущность локальной базы в доменную модель.
     *
     * Используется при чтении неисправностей из базы Room.
     * Сохраняет фактическое состояние синхронизации записи.
     *
     * @param entity Сущность неисправности из локальной базы.
     * @return Доменная модель неисправности.
     */
    fun mapEntityToDomain(entity: DefectEntity): Defect {
        return Defect(
            id = entity.id,
            sectionId = entity.sectionId,
            trackId = entity.trackId,
            categoryId = entity.categoryId,
            typeId = entity.typeId,
            picket = entity.picket,

            // Восстанавливаем уровень опасности.
            severity = runCatching {
                Severity.valueOf(entity.severity)
            }.getOrDefault(Severity.LOW),

            // Восстанавливаем статус неисправности.
            status = runCatching {
                DefectStatus.valueOf(entity.status)
            }.getOrDefault(DefectStatus.NEW),

            comment = entity.comment,
            detectedAt = entity.detectedAt,
            photoUrl = entity.photoUrl,
            shiftId = entity.shiftId,

            // Сохраняем состояние отправки из локальной базы.
            isSynced = entity.isSynced,
            isUploaded = entity.isUploaded
        )
    }

    /**
     * Преобразует доменную модель в сущность локальной базы.
     *
     * Используется при сохранении новых неисправностей,
     * обновлении существующих записей и получении данных
     * с сервера.
     *
     * @param defect Доменная модель неисправности.
     * @return Сущность для сохранения в базе Room.
     */
    fun mapDomainToEntity(defect: Defect): DefectEntity {
        return DefectEntity(
            id = defect.id,
            sectionId = defect.sectionId,
            trackId = defect.trackId,
            categoryId = defect.categoryId,
            typeId = defect.typeId,
            picket = defect.picket,
            severity = defect.severity.name,
            status = defect.status.name,
            comment = defect.comment,
            detectedAt = defect.detectedAt,
            photoUrl = defect.photoUrl,
            shiftId = defect.shiftId,
            isSynced = defect.isSynced,
            isUploaded = defect.isUploaded
        )
    }
}