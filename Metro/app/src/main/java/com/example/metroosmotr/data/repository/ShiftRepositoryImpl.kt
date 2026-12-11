package com.example.metroosmotr.data.repository

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.data.remote.dto.CreateShiftRequestDto
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.repository.ReferenceRepository
import com.example.metroosmotr.domain.repository.ShiftRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShiftRepositoryImpl @Inject constructor(
    private val prefs: UserPreferences,
    private val api: MetroApiService,
    private val referenceRepository: ReferenceRepository
) : ShiftRepository {

    private val shiftMutex = Mutex()

    override fun observeActiveShift(): Flow<Shift?> {
        return prefs.activeShift
    }

    override suspend fun startShift(shift: Shift) {
        shiftMutex.withLock {

            if (prefs.activeShift.first() != null) {
                error("Смена уже открыта")
            }

            if (prefs.userRole.first() != "FOREMAN") {
                error("Открыть смену может только бригадир")
            }

            val section = referenceRepository
                .getSections()
                .firstOrNull {
                    if (shift.sectionId != null) {
                        it.id == shift.sectionId
                    } else {
                        it.name == shift.sectionName
                    }
                }
                ?: error("Участок не найден на сервере")

            val inspectedAt = shift.inspectedAt
                ?: SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                    Locale.US
                ).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.format(Date())

            val request = CreateShiftRequestDto(
                id = shift.id,
                sectionId = section.id,
                memberIds = shift.memberIds,
                inspectedAt = inspectedAt
            )

            val response = api.createShift(request)

            val activeShift = Shift(
                id = response.id,
                sectionName = section.name,
                startTime = shift.startTime,
                teamSize = response.memberIds.size,
                isActive = true,
                sectionId = response.sectionId,
                inspectedAt = response.inspectedAt,
                foremanId = response.foremanId,
                memberIds = response.memberIds
            )

            prefs.saveActiveShift(activeShift)
        }
    }

    override suspend fun closeShift(shiftId: String) {
        shiftMutex.withLock {

            val activeShift = prefs.activeShift.first()
                ?: return@withLock

            if (activeShift.id != shiftId) {
                error("Идентификатор смены не совпадает")
            }

            if (prefs.userRole.first() != "FOREMAN") {
                error("Закрыть смену может только бригадир")
            }

            prefs.clearShift()
        }
    }
}