package com.example.metroosmotr.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.metroosmotr.data.local.AppDatabase
import com.example.metroosmotr.data.local.dao.DefectDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Модуль внедрения зависимостей для локальной базы данных.
 *
 * Использует Hilt для предоставления единственного
 * экземпляра базы Room и интерфейсов доступа к данным.
 *
 * Также содержит миграции, обеспечивающие обновление
 * структуры базы без удаления ранее сохранённых записей.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * Миграция базы данных с версии 1 на версию 2.
     *
     * Добавляет в таблицу defects два новых поля:
     *
     * shiftId — идентификатор серверной смены,
     * в рамках которой обнаружена неисправность.
     *
     * isUploaded — признак того, что сама неисправность
     * уже была создана на сервере.
     *
     * Существующие записи и ссылки на фотографии
     * сохраняются без изменений.
     *
     * Старые неисправности не привязываются автоматически
     * к новой смене, поскольку их фактическая принадлежность
     * к серверной смене неизвестна.
     */
    private val MIGRATION_1_2 = object : Migration(1, 2) {

        /**
         * Выполняет изменение структуры существующей базы.
         *
         * @param db Экземпляр базы данных SQLite.
         */
        override fun migrate(db: SupportSQLiteDatabase) {

            // Добавляем идентификатор смены.
            // Для старых записей значение остаётся NULL.
            db.execSQL(
                """
                ALTER TABLE defects
                ADD COLUMN shiftId TEXT
                """.trimIndent()
            )

            // Добавляем флаг создания неисправности на сервере.
            // По умолчанию запись считается неотправленной.
            db.execSQL(
                """
                ALTER TABLE defects
                ADD COLUMN isUploaded INTEGER
                NOT NULL DEFAULT 0
                """.trimIndent()
            )

            // Ранее синхронизированные записи считаем
            // уже созданными на сервере.
            // Наличие фотографии на сервере при этом
            // необходимо проверять отдельно.
            db.execSQL(
                """
                UPDATE defects
                SET isUploaded = 1
                WHERE isSynced = 1
                """.trimIndent()
            )
        }
    }

    /**
     * Создаёт и предоставляет экземпляр локальной базы данных.
     *
     * Аннотация Singleton гарантирует использование
     * одного экземпляра базы в пределах компонента приложения.
     *
     * Имя базы сохраняется прежним, чтобы приложение
     * продолжило использовать существующие данные.
     *
     * При обновлении версии применяется зарегистрированная
     * миграция без удаления таблицы неисправностей.
     *
     * @param context Контекст приложения.
     * @return Экземпляр локальной базы Room.
     */
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {

        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "metro_database"
        )
            // Регистрируем миграцию с версии 1 на версию 2.
            .addMigrations(MIGRATION_1_2)

            // Создаём экземпляр базы данных.
            .build()
    }

    /**
     * Предоставляет интерфейс доступа к неисправностям.
     *
     * Используется репозиториями для выполнения операций
     * чтения, сохранения и обновления данных в Room.
     *
     * @param database Экземпляр локальной базы данных.
     * @return Интерфейс доступа к таблице неисправностей.
     */
    @Provides
    fun provideDefectDao(
        database: AppDatabase
    ): DefectDao {
        return database.defectDao()
    }
}