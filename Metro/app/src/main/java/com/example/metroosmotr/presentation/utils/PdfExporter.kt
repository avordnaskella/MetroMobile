import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.Shift
import com.example.metroosmotr.domain.usecase.ShiftSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
/**
 * Утилита для генерации PDF-отчетов.
 * Использует нативный Android PdfDocument для создания документа формата A4.
 */
object PdfExporter {
    fun exportShiftSummary(
        context: Context,
        shift: Shift?,
        summary: ShiftSummary,
        defects: List<Defect>
    ): Uri? {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val textPaint = Paint().apply { color = Color.BLACK; textSize = 12f }
        val titlePaint = Paint().apply { color = Color.BLACK; textSize = 20f; isFakeBoldText = true }
        val headerPaint = Paint().apply { color = Color.BLACK; textSize = 14f; isFakeBoldText = true }
        val linePaint = Paint().apply { color = Color.GRAY; strokeWidth = 1f }

        var y = 50f
        val margin = 50f
        val pageWidth = 595f

        // --- ЗАГОЛОВОК ---
        canvas.drawText("МетроОсмотр - Отчет о смене", margin, y, titlePaint)
        y += 20f

        val currentDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText("Сформировано: $currentDate", margin, y, textPaint)
        y += 30f

        // --- ИНФО О СМЕНЕ ---
        if (shift != null) {
            canvas.drawText("Участок: ${shift.sectionName}", margin, y, textPaint)
            y += 18f
            canvas.drawText("Начало смены: ${shift.startTime} | Бригада: ${shift.teamSize} чел.", margin, y, textPaint)
            y += 18f
        } else {
            canvas.drawText("Смена не была открыта", margin, y, textPaint)
            y += 18f
        }

        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 20f

        // --- СВОДКА ---
        canvas.drawText("Сводка по опасностям:", margin, y, headerPaint)
        y += 20f

        canvas.drawText("Критических: ${summary.criticalCount}", margin, y, textPaint)
        canvas.drawText("Средних: ${summary.mediumCount}", margin + 150f, y, textPaint)
        canvas.drawText("Низких: ${summary.lowCount}", margin + 300f, y, textPaint)
        y += 20f

        canvas.drawText("Разбивка по категориям:", margin, y, headerPaint)
        y += 20f
        canvas.drawText("Рельсовое полотно: ${summary.railCount}", margin, y, textPaint)
        canvas.drawText("Крепления: ${summary.fastenerCount}", margin + 150f, y, textPaint)
        canvas.drawText("Земляное полотно: ${summary.earthworkCount}", margin + 300f, y, textPaint)
        y += 18f
        canvas.drawText("Конструкции тоннеля: ${summary.tunnelCount}", margin, y, textPaint)
        y += 30f

        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 20f

        // --- СПИСОК НЕИСПРАВНОСТЕЙ ---
        canvas.drawText("Список зафиксированных неисправностей:", margin, y, headerPaint)
        y += 20f

        // Заголовки таблицы
        canvas.drawText("ПК", margin, y, textPaint)
        canvas.drawText("Тип", margin + 50f, y, textPaint)
        canvas.drawText("Опасность", margin + 250f, y, textPaint)
        canvas.drawText("Статус", margin + 380f, y, textPaint)
        y += 5f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 15f

        // Строки таблицы
        if (defects.isEmpty()) {
            canvas.drawText("Нет неисправностей", margin, y, textPaint)
        } else {
            for (defect in defects) {
                if (y > 800f) break // Если вылезаем за страницу, прерываем (в реальности нужна 2-я страница)

                val typeName = when (defect.typeId) {
                    1 -> "Расшатан болт"
                    2 -> "Трещина рельса"
                    3 -> "Просадка пути"
                    else -> "Другое"
                }
                val severityName = when (defect.severity) {
                    com.example.metroosmotr.domain.model.Severity.CRITICAL -> "Критич."
                    com.example.metroosmotr.domain.model.Severity.MEDIUM -> "Средн."
                    com.example.metroosmotr.domain.model.Severity.LOW -> "Низкая"
                }
                val statusName = when (defect.status) {
                    com.example.metroosmotr.domain.model.DefectStatus.NEW -> "Новая"
                    com.example.metroosmotr.domain.model.DefectStatus.IN_PROGRESS -> "В работе"
                    com.example.metroosmotr.domain.model.DefectStatus.FIXED -> "Устранена"
                    com.example.metroosmotr.domain.model.DefectStatus.VERIFIED -> "Проверена"
                }

                canvas.drawText(defect.picket.toString(), margin, y, textPaint)
                canvas.drawText(typeName, margin + 50f, y, textPaint)
                canvas.drawText(severityName, margin + 250f, y, textPaint)
                canvas.drawText(statusName, margin + 380f, y, textPaint)

                y += 15f

            }
        }

        document.finishPage(page)

        // --- СОХРАНЕНИЕ В ЗАГРУЗКИ ---


        val fileName = "shift_report_${System.currentTimeMillis()}.pdf"

        // Проверяем версию Android
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            // Для Android 10+ используем MediaStore
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            uri?.let {
                resolver.openOutputStream(it)?.use { outputStream ->
                    document.writeTo(outputStream)
                }
            }
            document.close()
            return uri
        } else {
            // Для старых Android (API 24-28) сохраняем просто в папку Downloads
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = java.io.File(downloadsDir, fileName)

            try {
                val outputStream = java.io.FileOutputStream(file)
                document.writeTo(outputStream)
                outputStream.close()
                document.close()

                // Возвращаем Uri для старых версий
                return androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            } catch (e: Exception) {
                e.printStackTrace()
                document.close()
                return null
            }
        }
    }
}