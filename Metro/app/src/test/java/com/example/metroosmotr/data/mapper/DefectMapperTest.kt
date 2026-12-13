package com.example.metroosmotr.data.mapper

import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.model.Severity
import org.junit.Assert.*
import org.junit.Test

/**
 * Модульные тесты преобразования моделей неисправностей.
 *
 * Проверяют сохранение данных при переходе между
 * Domain, DTO и Entity.
 */
class DefectMapperTest {

    private val mapper = DefectMapper()

    private val defect = Defect(
        id = "defect-1",
        sectionId = "section-1",
        trackId = "track-1",
        categoryId = 1,
        typeId = 15,
        picket = 1812,
        severity = Severity.CRITICAL,
        status = DefectStatus.IN_PROGRESS,
        comment = "Обнаружена трещина рельса",
        detectedAt = "2026-12-11T12:00:00Z",
        photoUrl = "content://test/photo.jpg",
        shiftId = "shift-1",
        isSynced = false,
        isUploaded = true
    )

    @Test
    fun `доменная модель преобразуется в DTO`() {
        val dto = mapper.mapDomainToDto(defect)

        assertEquals(defect.id, dto.id)
        assertEquals(defect.sectionId, dto.sectionId)
        assertEquals(defect.trackId, dto.trackId)
        assertEquals(defect.categoryId, dto.categoryId)
        assertEquals(defect.typeId, dto.typeId)
        assertEquals(defect.picket, dto.picket)
        assertEquals("CRITICAL", dto.severity)
        assertEquals("IN_PROGRESS", dto.status)
        assertEquals(defect.comment, dto.comment)
        assertEquals(defect.detectedAt, dto.detectedAt)
        assertEquals(defect.photoUrl, dto.photoUrl)
        assertEquals(defect.shiftId, dto.shiftId)
    }

    @Test
    fun `серверная запись считается синхронизированной`() {
        val dto = mapper.mapDomainToDto(defect)

        val result = mapper.mapDtoToDomain(dto)

        assertEquals(
            defect.copy(
                isSynced = true,
                isUploaded = true
            ),
            result
        )
    }

    @Test
    fun `неизвестный уровень опасности DTO заменяется LOW`() {
        val dto = mapper.mapDomainToDto(defect)
            .copy(severity = "UNKNOWN")

        val result = mapper.mapDtoToDomain(dto)

        assertEquals(Severity.LOW, result.severity)
    }

    @Test
    fun `неизвестный статус DTO заменяется NEW`() {
        val dto = mapper.mapDomainToDto(defect)
            .copy(status = "UNKNOWN")

        val result = mapper.mapDtoToDomain(dto)

        assertEquals(DefectStatus.NEW, result.status)
    }

    @Test
    fun `доменная модель преобразуется в Entity`() {
        val entity = mapper.mapDomainToEntity(defect)

        assertEquals(defect.id, entity.id)
        assertEquals(defect.sectionId, entity.sectionId)
        assertEquals(defect.trackId, entity.trackId)
        assertEquals(defect.categoryId, entity.categoryId)
        assertEquals(defect.typeId, entity.typeId)
        assertEquals(defect.picket, entity.picket)
        assertEquals("CRITICAL", entity.severity)
        assertEquals("IN_PROGRESS", entity.status)
        assertEquals(defect.comment, entity.comment)
        assertEquals(defect.detectedAt, entity.detectedAt)
        assertEquals(defect.photoUrl, entity.photoUrl)
        assertEquals(defect.shiftId, entity.shiftId)
        assertFalse(entity.isSynced)
        assertTrue(entity.isUploaded)
    }

    @Test
    fun `преобразование Entity сохраняет все данные`() {
        val entity = mapper.mapDomainToEntity(defect)

        val result = mapper.mapEntityToDomain(entity)

        assertEquals(defect, result)
    }

    @Test
    fun `неизвестный уровень опасности Entity заменяется LOW`() {
        val entity = mapper.mapDomainToEntity(defect)
            .copy(severity = "UNKNOWN")

        val result = mapper.mapEntityToDomain(entity)

        assertEquals(Severity.LOW, result.severity)
    }

    @Test
    fun `неизвестный статус Entity заменяется NEW`() {
        val entity = mapper.mapDomainToEntity(defect)
            .copy(status = "UNKNOWN")

        val result = mapper.mapEntityToDomain(entity)

        assertEquals(DefectStatus.NEW, result.status)
    }

    @Test
    fun `формируется корректный запрос создания неисправности`() {
        val request = mapper.mapDomainToCreateRequest(defect)

        assertEquals(defect.id, request.id)
        assertEquals(defect.sectionId, request.sectionId)
        assertEquals(defect.trackId, request.trackId)
        assertEquals(defect.categoryId, request.categoryId)
        assertEquals(defect.typeId, request.typeId)
        assertEquals(defect.picket, request.picket)
        assertEquals("CRITICAL", request.severity)
        assertEquals(defect.comment, request.comment)
        assertEquals(defect.shiftId, request.shiftId)
        assertEquals(defect.detectedAt, request.detectedAt)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `создание записи без смены запрещено`() {
        mapper.mapDomainToCreateRequest(
            defect.copy(shiftId = null)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `создание записи с пустым идентификатором смены запрещено`() {
        mapper.mapDomainToCreateRequest(
            defect.copy(shiftId = "")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `идентификатор смены из пробелов недопустим`() {
        mapper.mapDomainToCreateRequest(
            defect.copy(shiftId = "   ")
        )
    }

    @Test
    fun `необязательные поля сохраняют null`() {
        val original = defect.copy(
            comment = null,
            photoUrl = null,
            shiftId = null
        )

        val entity = mapper.mapDomainToEntity(original)
        val result = mapper.mapEntityToDomain(entity)

        assertEquals(original, result)

        val dto = mapper.mapDomainToDto(original)

        assertNull(dto.comment)
        assertNull(dto.photoUrl)
        assertNull(dto.shiftId)
    }

    @Test
    fun `все уровни опасности преобразуются без потерь`() {
        Severity.values().forEach { severity ->
            val original = defect.copy(severity = severity)

            val dto = mapper.mapDomainToDto(original)
            val entity = mapper.mapDomainToEntity(original)

            assertEquals(
                severity,
                mapper.mapDtoToDomain(dto).severity
            )

            assertEquals(
                severity,
                mapper.mapEntityToDomain(entity).severity
            )
        }
    }

    @Test
    fun `все статусы преобразуются без потерь`() {
        DefectStatus.values().forEach { status ->
            val original = defect.copy(status = status)

            val dto = mapper.mapDomainToDto(original)
            val entity = mapper.mapDomainToEntity(original)

            assertEquals(
                status,
                mapper.mapDtoToDomain(dto).status
            )

            assertEquals(
                status,
                mapper.mapEntityToDomain(entity).status
            )
        }
    }
}