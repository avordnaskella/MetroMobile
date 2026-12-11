package com.example.metroosmotr.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.metroosmotr.data.local.entity.DefectEntity
import kotlinx.coroutines.flow.Flow

/**
 * Интерфейс доступа к данным неисправностей (DAO).
 *
 * Предоставляет методы для чтения, сохранения,
 * обновления и удаления записей в локальной базе Room.
 *
 * Обеспечивает хранение неисправностей при отсутствии
 * интернет-соединения и учёт состояния их синхронизации
 * с сервером.
 */
@Dao
interface DefectDao {

    /**
     * Наблюдает за всеми неисправностями в локальной базе.
     *
     * Записи сортируются по времени обнаружения:
     * от наиболее новых к наиболее старым.
     *
     * При изменении данных Room автоматически
     * отправляет обновлённый список.
     *
     * @return Поток списка неисправностей.
     */
    @Query(
        "SELECT * FROM defects ORDER BY detectedAt DESC"
    )
    fun observeAll(): Flow<List<DefectEntity>>

    /**
     * Получает неисправность по уникальному идентификатору.
     *
     * @param id Идентификатор неисправности.
     * @return Найденная неисправность или null.
     */
    @Query(
        "SELECT * FROM defects WHERE id = :id"
    )
    suspend fun getById(id: String): DefectEntity?

    /**
     * Получает список неисправностей, синхронизация
     * которых ещё не завершена.
     *
     * В список входят как полностью неотправленные записи,
     * так и записи, созданные на сервере, фотографии
     * которых ещё не были загружены.
     *
     * @return Список неисправностей, ожидающих синхронизации.
     */
    @Query(
        "SELECT * FROM defects WHERE isSynced = 0"
    )
    suspend fun getUnsynced(): List<DefectEntity>

    /**
     * Сохраняет неисправность в локальной базе.
     *
     * При совпадении первичного ключа существующая
     * запись заменяется новой.
     *
     * @param defect Сущность неисправности.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(defect: DefectEntity)

    /**
     * Сохраняет список неисправностей в локальной базе.
     *
     * Используется при массовом сохранении данных.
     *
     * Перед вызовом необходимо убедиться, что полученные
     * с сервера записи не перезапишут локальные изменения
     * и фотографии, ожидающие отправки.
     *
     * @param defects Список сущностей неисправностей.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(defects: List<DefectEntity>)

    /**
     * Обновляет существующую неисправность.
     *
     * @param defect Сущность с обновлёнными данными.
     */
    @Update
    suspend fun update(defect: DefectEntity)

    /**
     * Отмечает неисправность как созданную на сервере.
     *
     * Не завершает синхронизацию всей записи,
     * поскольку фотография может ещё ожидать загрузки.
     *
     * Позволяет при повторной синхронизации не создавать
     * неисправность на сервере повторно.
     *
     * @param id Идентификатор неисправности.
     * @param shiftId Идентификатор серверной смены.
     */
    @Query(
        """
        UPDATE defects
        SET isUploaded = 1,
            shiftId = :shiftId
        WHERE id = :id
        """
    )
    suspend fun markAsUploaded(
        id: String,
        shiftId: String
    )

    /**
     * Отмечает неисправность как полностью синхронизированную.
     *
     * Вызывается после успешного создания неисправности
     * на сервере и загрузки фотографии, если она имеется.
     *
     * @param id Идентификатор неисправности.
     */
    @Query(
        """
        UPDATE defects
        SET isSynced = 1,
            isUploaded = 1
        WHERE id = :id
        """
    )
    suspend fun markAsSynced(id: String)

    /**
     * Обновляет ссылку на локальную фотографию неисправности.
     *
     * После прикрепления новой фотографии запись снова
     * считается ожидающей синхронизации.
     *
     * Состояние isUploaded сохраняется, поскольку сама
     * неисправность уже может существовать на сервере.
     *
     * @param id Идентификатор неисправности.
     * @param photoPath URI или путь к локальной фотографии.
     */
    @Query(
        """
        UPDATE defects
        SET photoUrl = :photoPath,
            isSynced = 0
        WHERE id = :id
        """
    )
    suspend fun updatePhoto(
        id: String,
        photoPath: String
    )

    /**
     * Обновляет статус обработки неисправности.
     *
     * Изменение выполняется в локальной базе.
     * Отправка изменения статуса на сервер должна
     * выполняться отдельно через репозиторий.
     *
     * @param id Идентификатор неисправности.
     * @param status Новый статус неисправности.
     */
    @Query(
        """
        UPDATE defects
        SET status = :status
        WHERE id = :id
        """
    )
    suspend fun updateStatus(
        id: String,
        status: String
    )

    /**
     * Удаляет все неисправности из локальной базы.
     *
     * ВНИМАНИЕ: операция удаляет в том числе записи,
     * которые ещё не были отправлены на сервер.
     *
     * Не должна вызываться при обычном закрытии смены
     * или завершении пользовательской сессии.
     */
    @Query("DELETE FROM defects")
    suspend fun clearAll()
}