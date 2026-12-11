package com.example.metroosmotr.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.metroosmotr.data.local.dao.DefectDao
import com.example.metroosmotr.data.local.entity.DefectEntity

/**
 * Локальная база данных приложения «МетроОсмотр».
 *
 * Реализована с использованием библиотеки Room.
 * Обеспечивает хранение неисправностей на устройстве
 * и возможность работы приложения без подключения
 * к интернету.
 *
 * Содержит таблицу defects, в которой хранятся:
 * - сведения об обнаруженных неисправностях;
 * - идентификаторы участков, путей и смен;
 * - уровни опасности и статусы обработки;
 * - ссылки на фотографии;
 * - состояние отправки данных на сервер.
 *
 * Версии базы данных:
 * 1 — первоначальная структура таблицы неисправностей.
 * 2 — добавлены идентификатор смены (shiftId)
 *     и флаг создания записи на сервере (isUploaded).
 *
 * При обновлении структуры базы необходимо использовать
 * миграции для сохранения ранее накопленных данных.
 */
@Database(
    entities = [DefectEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /**
     * Предоставляет интерфейс доступа к таблице неисправностей.
     *
     * @return DAO для выполнения операций с неисправностями.
     */
    abstract fun defectDao(): DefectDao
}