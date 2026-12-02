package com.example.metroosmotr.domain.repository

import com.example.metroosmotr.domain.model.Defect
/**
 * Интерфейс для синхронизации данных о неисправностях с удаленным сервером.
 */
interface DefectSyncSource {
    suspend fun fetchFromServer(): List<Defect>

    suspend fun getUnsyncedDefects(): List<Defect>

    suspend fun pushToServer(defect: Defect): Defect

    suspend fun markAsSynced(id: String)
}
