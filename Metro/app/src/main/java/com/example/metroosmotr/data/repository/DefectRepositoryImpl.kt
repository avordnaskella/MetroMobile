package com.example.metroosmotr.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.metroosmotr.data.local.dao.DefectDao
import com.example.metroosmotr.data.mapper.DefectMapper
import com.example.metroosmotr.data.remote.MetroApiService
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.repository.DefectReader
import com.example.metroosmotr.domain.repository.DefectSyncSource
import com.example.metroosmotr.domain.repository.DefectWriter
import com.example.metroosmotr.domain.repository.NetworkChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий неисправностей приложения «МетроОсмотр».
 *
 * Обеспечивает взаимодействие между локальной базой Room
 * и серверным API.
 *
 * Основные задачи:
 * - локальное сохранение неисправностей;
 * - получение списка неисправностей;
 * - регистрация неисправностей на сервере;
 * - загрузка фотографий;
 * - учёт состояния синхронизации;
 * - сохранение неотправленных данных при сетевых ошибках.
 *
 * Использует принцип Offline First: первоначально данные
 * сохраняются на устройстве, после чего отправляются
 * на сервер при наличии подключения к интернету.
 */
@Singleton
class DefectRepositoryImpl @Inject constructor(
    private val api: MetroApiService,
    private val mapper: DefectMapper,
    private val networkChecker: NetworkChecker,
    private val dao: DefectDao,
    @ApplicationContext private val context: Context
) : DefectReader, DefectSyncSource, DefectWriter {

    /**
     * Блокировка операций синхронизации.
     *
     * Предотвращает одновременную отправку одной записи
     * при ручной и фоновой синхронизации.
     */
    private val syncMutex = Mutex()

    // --- ЧТЕНИЕ ЛОКАЛЬНЫХ ДАННЫХ ---

    /**
     * Наблюдает за списком неисправностей в локальной базе.
     *
     * @return Поток доменных моделей неисправностей.
     */
    override fun observeDefects(): Flow<List<Defect>> {

        return dao.observeAll().map { entities ->

            entities.map {
                mapper.mapEntityToDomain(it)
            }
        }
    }

    /**
     * Получает неисправность по идентификатору.
     *
     * В первую очередь использует данные локальной базы Room.
     *
     * Если фотография хранится на устройстве и доступна
     * для чтения, обращение к серверу не выполняется.
     *
     * Если локальная фотография недоступна, но неисправность
     * синхронизирована, пытается восстановить изображение
     * через серверный API.
     *
     * При отсутствии интернета данные неисправности
     * остаются доступными для просмотра.
     *
     * @param id Уникальный идентификатор неисправности.
     * @return Найденная неисправность или null.
     */
    override suspend fun getDefectById(
        id: String
    ): Defect? {

        return syncMutex.withLock {

            val entity = dao.getById(id)
                ?: return@withLock null

            val defect = mapper.mapEntityToDomain(entity)

            // Если локальная фотография доступна,
            // используем её без обращения к серверу.
            if (isLocalPhotoAvailable(defect.photoUrl)) {

                return@withLock defect
            }

            // Не пытаемся получить фотографию записи,
            // которая ещё не зарегистрирована на сервере.
            if (!defect.isUploaded || !defect.isSynced) {

                return@withLock defect
            }

            // Если ссылка на фотографию отсутствует,
            // не выполняем лишний сетевой запрос.
            if (defect.photoUrl.isNullOrBlank()) {

                return@withLock defect
            }

            // Сохраняем возможность просмотра неисправности
            // даже при отсутствии подключения к интернету.
            if (!networkChecker.isNetworkAvailable()) {

                return@withLock defect
            }

            try {

                // Получаем фотографию через авторизованный API
                // и сохраняем её в постоянном каталоге приложения.
                val localPhotoPath = downloadPhotoToLocalStorage(
                    defectId = defect.id
                )

                // Заменяем недоступную серверную ссылку
                // на путь к сохранённому локальному изображению.
                val updatedEntity = entity.copy(
                    photoUrl = localPhotoPath
                )

                // Сохраняем запись без изменения её статуса
                // и признаков синхронизации.
                dao.update(updatedEntity)

                mapper.mapEntityToDomain(updatedEntity)

            } catch (e: CancellationException) {

                // Не перехватываем отмену корутины.
                throw e

            } catch (e: Exception) {

                // Ошибка получения фотографии не должна
                // препятствовать просмотру неисправности.
                defect
            }
        }
    }

    // --- СОХРАНЕНИЕ ЛОКАЛЬНЫХ ДАННЫХ ---

    /**
     * Сохраняет новую неисправность в локальной базе.
     *
     * Не требует непосредственного обращения к серверу.
     * Новая запись будет отправлена при синхронизации.
     *
     * @param defect Доменная модель неисправности.
     */
    override suspend fun saveDefect(defect: Defect) {

        require(!defect.shiftId.isNullOrBlank()) {
            "Неисправность должна быть привязана к смене"
        }

        syncMutex.withLock {

            val entity = mapper.mapDomainToEntity(defect)

            dao.insert(
                entity.copy(
                    isSynced = false,
                    isUploaded = false
                )
            )
        }
    }

    /**
     * Обновляет статус обработки неисправности.
     *
     * На текущем этапе сохраняет существующую логику
     * локального изменения статуса.
     *
     * Серверная синхронизация изменений статуса
     * реализуется отдельно.
     *
     * @param id Идентификатор неисправности.
     * @param newStatus Новый статус.
     */
    override suspend fun updateStatus(
        id: String,
        newStatus: DefectStatus
    ) {

        syncMutex.withLock {
            dao.updateStatus(id, newStatus.name)
        }
    }

    /**
     * Прикрепляет локальную фотографию к неисправности.
     *
     * Запись повторно отмечается как ожидающая
     * синхронизации, но признак создания неисправности
     * на сервере сохраняется.
     *
     * @param id Идентификатор неисправности.
     * @param photoPath URI или путь к фотографии.
     */
    override suspend fun attachPhoto(
        id: String,
        photoPath: String
    ) {

        require(photoPath.isNotBlank()) {
            "Не указан путь к фотографии"
        }

        syncMutex.withLock {

            check(dao.getById(id) != null) {
                "Неисправность не найдена"
            }

            dao.updatePhoto(
                id = id,
                photoPath = photoPath
            )
        }
    }

    /**
     * Загружает неисправности с удалённого сервера.
     *
     * Сохраняет локальные фотографии при обновлении
     * данных неисправностей.
     *
     * Не перезаписывает записи, ожидающие синхронизации.
     *
     * Если фотография имеется на устройстве, но отсутствует
     * на сервере, запись возвращается в очередь отправки.
     *
     * @return Список актуальных неисправностей.
     */
    override suspend fun fetchFromServer(): List<Defect> {

        return syncMutex.withLock {

            checkNetwork()

            val response = api.getDefects()

            val entities = response.items.map { dto ->

                // Получаем существующую локальную запись.
                val localEntity = dao.getById(dto.id)

                if (
                    localEntity != null &&
                    !localEntity.isSynced
                ) {

                    // Не перезаписываем неотправленные данные.
                    localEntity

                } else {

                    val serverEntity = mapper.mapDomainToEntity(
                        mapper.mapDtoToDomain(dto)
                    )

                    if (
                        localEntity != null &&
                        isLocalPhoto(localEntity.photoUrl)
                    ) {

                        // Сохраняем локальную фотографию,
                        // даже если сервер вернул свою ссылку.
                        // Это необходимо для офлайн-просмотра.
                        serverEntity.copy(
                            photoUrl = localEntity.photoUrl,

                            // Если фото отсутствует на сервере,
                            // потребуется повторная отправка.
                            isSynced = !dto.photoUrl.isNullOrBlank(),

                            // Сама неисправность уже существует
                            // на удалённом сервере.
                            isUploaded = true,

                            // Сохраняем локальный статус обработки.
                            status = localEntity.status
                        )

                    } else {

                        serverEntity
                    }
                }
            }

            // Обновляем локальную базу данных.
            if (entities.isNotEmpty()) {

                dao.insertAll(entities)
            }

            entities.map {
                mapper.mapEntityToDomain(it)
            }
        }
    }

    // --- ОТПРАВКА ДАННЫХ НА СЕРВЕР ---

    /**
     * Отправляет неисправность и её фотографию на сервер.
     *
     * Синхронизация выполняется в два этапа:
     *
     * 1. Регистрация самой неисправности.
     * 2. Загрузка прикреплённой фотографии.
     *
     * Если второй этап завершается ошибкой, запись
     * остаётся в очереди синхронизации. При следующей
     * попытке повторное создание не требуется.
     *
     * @param defect Неисправность для отправки.
     * @return Актуальная доменная модель неисправности.
     */
    override suspend fun pushToServer(
        defect: Defect
    ): Defect {

        return syncMutex.withLock {

            checkNetwork()

            // Повторно читаем запись из Room.
            // Переданная модель могла устареть, если
            // фоновая синхронизация уже обработала запись.
            val localEntity = dao.getById(defect.id)
                ?: error("Локальная неисправность не найдена")

            val localDefect =
                mapper.mapEntityToDomain(localEntity)

            // Если запись уже обработана, не отправляем её повторно.
            if (localDefect.isSynced) {
                return@withLock localDefect
            }

            val localPhoto = localDefect.photoUrl

            // --- ЭТАП 1. РЕГИСТРАЦИЯ НЕИСПРАВНОСТИ ---

            var serverDefect = if (localDefect.isUploaded) {

                // Запись уже была зарегистрирована ранее.
                api.getDefect(localDefect.id)

            } else {

                createOrRecoverDefect(localDefect)
            }

            val serverShiftId = serverDefect.shiftId
                ?: localDefect.shiftId
                ?: error("Сервер не вернул идентификатор смены")

            // Фиксируем успешную регистрацию до загрузки фото.
            // При ошибке загрузки этот признак сохранится.
            dao.markAsUploaded(
                id = localDefect.id,
                shiftId = serverShiftId
            )

            // --- ЭТАП 2. ЗАГРУЗКА ФОТОГРАФИИ ---

            if (isLocalPhoto(localPhoto)) {

                // Отправляем локальную фотографию отдельным запросом.
                serverDefect = uploadPhoto(
                    defectId = localDefect.id,
                    photoPath = requireNotNull(localPhoto)
                )

                // Не завершаем синхронизацию, если сервер
                // не подтвердил наличие фотографии.
                check(!serverDefect.photoUrl.isNullOrBlank()) {
                    "Сервер не подтвердил загрузку фотографии"
                }
            }

            // --- ЭТАП 3. ЗАВЕРШЕНИЕ СИНХРОНИЗАЦИИ ---

            val syncedDefect = mapper
                .mapDtoToDomain(serverDefect)
                .copy(
                    shiftId = serverShiftId,

                    // Сохраняем доступ к локальной фотографии
                    // для просмотра без подключения к интернету.
                    photoUrl = if (isLocalPhoto(localPhoto)) {
                        localPhoto
                    } else {
                        serverDefect.photoUrl
                    },

                    // Не перезаписываем локальный статус.
                    status = localDefect.status,

                    isSynced = true,
                    isUploaded = true
                )

            // Сохраняем итоговое состояние одной операцией.
            dao.update(
                mapper.mapDomainToEntity(syncedDefect)
            )

            syncedDefect
        }
    }

    /**
     * Создаёт неисправность или восстанавливает информацию
     * о ранее зарегистрированной записи.
     *
     * Используется для обработки ситуации, когда сервер
     * сохранил запись, но телефон не получил ответ.
     *
     * Повторный запрос использует тот же UUID.
     *
     * @param defect Локальная неисправность.
     * @return Серверная модель неисправности.
     */
    private suspend fun createOrRecoverDefect(
        defect: Defect
    ): com.example.metroosmotr.data.remote.dto.DefectDto {

        val shiftId = defect.shiftId

        // Старые записи без идентификатора смены
        // не привязываем автоматически к новой смене.
        if (shiftId.isNullOrBlank()) {

            error(
                "Неисправность не привязана к серверной смене"
            )
        }

        // Проверяем, не была ли запись уже создана
        // при предыдущей попытке синхронизации.
        val existingDefect = try {

            api.getDefect(defect.id)

        } catch (e: HttpException) {

            if (e.code() == 404) {
                null
            } else {
                throw e
            }
        }

        if (existingDefect != null) {

            check(existingDefect.shiftId == shiftId) {
                "Серверная запись относится к другой смене"
            }

            return existingDefect
        }

        // Формируем корректный запрос с обязательным shiftId.
        val request =
            mapper.mapDomainToCreateRequest(defect)

        return api.createDefect(request)
    }

    // --- ЗАГРУЗКА ФОТОГРАФИЙ ---

    /**
     * Загружает локальную фотографию на сервер.
     *
     * Создаёт временную копию файла для формирования
     * multipart-запроса.
     *
     * Исходная фотография не удаляется.
     *
     * @param defectId Идентификатор неисправности.
     * @param photoPath URI или путь к локальному изображению.
     * @return Обновлённая серверная модель неисправности.
     */
    private suspend fun uploadPhoto(
        defectId: String,
        photoPath: String
    ): com.example.metroosmotr.data.remote.dto.DefectDto {

        return withContext(Dispatchers.IO) {

            val temporaryFile = File.createTempFile(
                "defect_photo_",
                ".tmp",
                context.cacheDir
            )

            try {

                // Копируем исходное изображение
                // во временный файл.
                copyPhotoToFile(
                    photoPath = photoPath,
                    destination = temporaryFile
                )

                check(temporaryFile.length() > 0) {
                    "Файл фотографии пуст"
                }

                // Определяем реальный формат изображения.
                // Расширение файла может не соответствовать
                // содержимому фотографии из галереи.
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

                BitmapFactory.decodeFile(
                    temporaryFile.absolutePath,
                    options
                )

                val mimeType = options.outMimeType
                    ?: error("Не удалось определить формат фотографии")

                val extension = when (mimeType) {

                    "image/jpeg" -> "jpg"

                    "image/png" -> "png"

                    "image/webp" -> "webp"

                    "image/heic" -> "heic"

                    "image/heif" -> "heif"

                    else -> error(
                        "Неподдерживаемый формат фотографии"
                    )
                }

                // Создаём тело запроса с фактическим MIME-типом.
                val requestBody = temporaryFile.asRequestBody(
                    mimeType.toMediaType()
                )

                // Имя поля file соответствует документации API.
                val multipart = MultipartBody.Part.createFormData(
                    name = "file",
                    filename = "defect_$defectId.$extension",
                    body = requestBody
                )

                // Отправляем фотографию на сервер.
                api.uploadDefectPhoto(
                    defectId = defectId,
                    file = multipart
                )

            } finally {

                // Удаляем только временную копию.
                // Исходная фотография остаётся на устройстве.
                temporaryFile.delete()
            }
        }
    }

    /**
     * Копирует локальную фотографию во временный файл.
     *
     * Поддерживает content:// URI, file:// URI
     * и абсолютные пути к файлам.
     *
     * @param photoPath URI или путь к фотографии.
     * @param destination Файл назначения.
     */
    private fun copyPhotoToFile(
        photoPath: String,
        destination: File
    ) {

        val uri = Uri.parse(photoPath)

        val inputStream = when (uri.scheme) {

            "content" -> {

                context.contentResolver.openInputStream(uri)
            }

            "file" -> {

                val path = uri.path
                    ?: error("Некорректный путь к фотографии")

                File(path).inputStream()
            }

            null -> {

                File(photoPath).inputStream()
            }

            else -> {

                error("Неподдерживаемый URI фотографии")
            }
        } ?: throw IOException(
            "Не удалось открыть фотографию"
        )

        // use гарантирует закрытие потоков после копирования.
        inputStream.use { input ->

            destination.outputStream().use { output ->

                input.copyTo(output)
            }
        }
    }

    /**
     * Проверяет, является ли ссылка локальной фотографией.
     *
     * Серверные HTTP- и HTTPS-ссылки повторно
     * не загружаются.
     *
     * @param photoPath URI или путь к фотографии.
     * @return true, если фотография хранится на устройстве.
     */
    private fun isLocalPhoto(
        photoPath: String?
    ): Boolean {

        if (photoPath.isNullOrBlank()) return false

        return photoPath.startsWith("content://") ||
                photoPath.startsWith("file://") ||
                photoPath.startsWith("/")
    }

    /**
     * Проверяет фактическую доступность локальной фотографии.
     *
     * Наличие URI или пути в базе данных не гарантирует,
     * что соответствующий файл существует и доступен
     * для чтения.
     *
     * Поддерживает content:// URI, file:// URI
     * и абсолютные пути к файлам.
     *
     * @param photoPath URI или путь к фотографии.
     * @return true, если локальное изображение доступно.
     */
    private suspend fun isLocalPhotoAvailable(
        photoPath: String?
    ): Boolean = withContext(Dispatchers.IO) {

        if (
            photoPath.isNullOrBlank() ||
            !isLocalPhoto(photoPath)
        ) {

            return@withContext false
        }

        try {

            val uri = Uri.parse(photoPath)

            when (uri.scheme) {

                "content" -> {

                    context.contentResolver
                        .openInputStream(uri)
                        ?.use { input ->

                            input.read() != -1

                        } ?: false
                }

                "file" -> {

                    val path = uri.path
                        ?: return@withContext false

                    val file = File(path)

                    file.isFile &&
                            file.canRead() &&
                            file.length() > 0
                }

                null -> {

                    val file = File(photoPath)

                    file.isFile &&
                            file.canRead() &&
                            file.length() > 0
                }

                else -> false
            }

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            false
        }
    }

    /**
     * Загружает фотографию неисправности с сервера
     * и сохраняет её в постоянном хранилище приложения.
     *
     * Использует авторизованный метод MetroApiService,
     * поэтому не зависит от значения серверного photoUrl.
     *
     * Фотография сохраняется во внутреннем каталоге filesDir,
     * а не в кэше. Это позволяет просматривать изображение
     * после перезапуска приложения и без интернета.
     *
     * Временный файл удаляется при возникновении ошибки.
     *
     * @param defectId Идентификатор неисправности.
     * @return Абсолютный путь к сохранённой фотографии.
     */
    private suspend fun downloadPhotoToLocalStorage(
        defectId: String
    ): String = withContext(Dispatchers.IO) {

        // Проверяем корректность идентификатора.
        val safeId = java.util.UUID
            .fromString(defectId)
            .toString()

        // Создаём постоянный каталог фотографий.
        val photosDirectory = File(
            context.filesDir,
            "defect_photos"
        )

        if (!photosDirectory.exists()) {

            check(photosDirectory.mkdirs()) {
                "Не удалось создать каталог фотографий"
            }
        }

        // Создаём временный файл для безопасной загрузки.
        val temporaryFile = File.createTempFile(
            "download_${safeId}_",
            ".tmp",
            photosDirectory
        )

        try {

            // Получаем содержимое фотографии через API.
            api.downloadDefectPhoto(defectId).use { body ->

                // Проверяем тип полученного содержимого.
                val contentType = body.contentType()

                check(contentType?.type == "image") {
                    "Сервер не вернул изображение"
                }

                // Сохраняем изображение в локальный файл.
                body.byteStream().use { input ->

                    temporaryFile.outputStream().use { output ->

                        input.copyTo(output)
                    }
                }
            }

            // Проверяем, что файл не пустой.
            check(temporaryFile.length() > 0) {
                "Полученная фотография пуста"
            }

            // Определяем фактический формат изображения.
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                temporaryFile.absolutePath,
                options
            )

            check(
                options.outWidth > 0 &&
                        options.outHeight > 0
            ) {
                "Полученный файл не является изображением"
            }

            val extension = when (options.outMimeType) {

                "image/jpeg" -> "jpg"

                "image/png" -> "png"

                "image/webp" -> "webp"

                "image/heic" -> "heic"

                "image/heif" -> "heif"

                else -> "img"
            }

            // Используем уникальное имя, чтобы не перезаписывать
            // ранее сохранённую фотографию при ошибке загрузки.
            val destination = File(
                photosDirectory,
                "defect_${safeId}_${System.nanoTime()}.$extension"
            )

            // Перемещаем успешно загруженный файл
            // на постоянное место хранения.
            check(temporaryFile.renameTo(destination)) {
                "Не удалось сохранить фотографию"
            }

            // Возвращаем путь для сохранения в Room
            // и последующего отображения через Coil.
            destination.absolutePath

        } finally {

            // Удаляем временный файл, если загрузка
            // не завершилась успешно.
            if (temporaryFile.exists()) {

                temporaryFile.delete()
            }
        }
    }





    // --- СОСТОЯНИЕ СИНХРОНИЗАЦИИ ---

    /**
     * Получает неисправности, ожидающие синхронизации.
     *
     * @return Список не полностью отправленных записей.
     */
    override suspend fun getUnsyncedDefects(): List<Defect> {

        return dao.getUnsynced().map {
            mapper.mapEntityToDomain(it)
        }
    }

    /**
     * Отмечает неисправность как синхронизированную.
     *
     * Сохранён для совместимости с интерфейсом
     * DefectSyncSource.
     *
     * @param id Идентификатор неисправности.
     */
    override suspend fun markAsSynced(id: String) {

        syncMutex.withLock {
            dao.markAsSynced(id)
        }
    }

    /**
     * Проверяет наличие сетевого подключения.
     *
     * @throws IOException Если интернет недоступен.
     */
    private fun checkNetwork() {

        if (!networkChecker.isNetworkAvailable()) {

            throw IOException(
                "Нет подключения к интернету"
            )
        }
    }
}