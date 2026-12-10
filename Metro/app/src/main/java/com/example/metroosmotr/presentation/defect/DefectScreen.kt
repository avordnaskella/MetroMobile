package com.example.metroosmotr.presentation.defect

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.metroosmotr.domain.model.DefectStatus
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefectScreen(
    defectId: String,
    onNavigateBack: () -> Unit,
    viewModel: DefectViewModel = hiltViewModel()
) {

    val defect by viewModel.uiState.collectAsState()

    val userRole by viewModel.userRole.collectAsState()

    val aiState by viewModel.aiState.collectAsState()

    val colors = MaterialTheme.colorScheme

    val dark = colors.background.luminance() < 0.5f

    val progressBackground =
        if (dark) Color(0xFF383052)
        else Color(0xFF6A3FB5)

    val progressText =
        if (dark) Color(0xFFD9CAFF)
        else Color.White

    val fixedBackground =
        if (dark) Color(0xFF173E42)
        else Color(0xFF00695C)

    val fixedText =
        if (dark) Color(0xFF99E2DB)
        else Color.White

    LaunchedEffect(defectId) {
        viewModel.loadDefect(defectId)
    }

    Scaffold(

        topBar = {

            TopAppBar(

                title = {
                    Text(
                        "Неисправность",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },

                navigationIcon = {

                    IconButton(
                        onClick = onNavigateBack
                    ) {

                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },

                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface,
                    titleContentColor = colors.onSurface,
                    navigationIconContentColor = colors.onSurface
                )
            )
        },

        containerColor = colors.background,

        contentColor = colors.onBackground

    ) { paddingValues ->

        defect?.let { d ->

            Column(

                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),

                verticalArrangement =
                    Arrangement.spacedBy(12.dp)

            ) {

                // Фотография неисправности

                if (d.photoUrl != null) {

                    AsyncImage(
                        model = d.photoUrl,
                        contentDescription =
                            "Фото неисправности",

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(
                                colors.surfaceVariant,
                                RoundedCornerShape(8.dp)
                            ),

                        contentScale = ContentScale.Crop
                    )
                }

                // Основная информация

                Text(
                    text = "Расшатан болт крепления",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground
                )

                Text(
                    text = "Участок: Перегон А — Б",
                    fontSize = 16.sp,
                    color = colors.onSurfaceVariant
                )

                Text(
                    text = "Пикет: ${d.picket}",
                    fontSize = 16.sp,
                    color = colors.onSurfaceVariant
                )

                Text(
                    text = "Комментарий: ${d.comment ?: "Нет"}",
                    fontSize = 16.sp,
                    color = colors.onBackground
                )

                Spacer(Modifier.height(4.dp))

                // ИИ-помощник

                AiSuggestionCard(
                    state = aiState,
                    onAnalyze = {
                        viewModel.analyzeWithAi()
                    }
                )

                Spacer(Modifier.height(8.dp))

                // Управление статусом

                Column(

                    modifier = Modifier.fillMaxWidth(),

                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)

                ) {

                    if (d.status == DefectStatus.NEW) {

                        Button(

                            onClick = {
                                viewModel.changeStatus(
                                    DefectStatus.IN_PROGRESS
                                )
                            },

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),

                            colors = ButtonDefaults.buttonColors(
                                containerColor =
                                    progressBackground,
                                contentColor = progressText
                            ),

                            shape = RoundedCornerShape(12.dp)

                        ) {

                            Text(
                                "Взять в работу",
                                fontSize = 16.sp
                            )
                        }
                    }

                    if (
                        d.status == DefectStatus.IN_PROGRESS &&
                        (
                                userRole == "FOREMAN" ||
                                        userRole == "DISPATCHER"
                                )
                    ) {

                        Button(

                            onClick = {
                                viewModel.changeStatus(
                                    DefectStatus.FIXED
                                )
                            },

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),

                            colors = ButtonDefaults.buttonColors(
                                containerColor = fixedBackground,
                                contentColor = fixedText
                            ),

                            shape = RoundedCornerShape(12.dp)

                        ) {

                            Text(
                                "Отметить устранённой",
                                fontSize = 16.sp
                            )
                        }
                    }

                    if (
                        d.status == DefectStatus.IN_PROGRESS &&
                        userRole == "WORKER"
                    ) {

                        Text(

                            text =
                                "Ожидает проверки бригадиром",

                            color =
                                if (dark) Color(0xFFFFD477)
                                else Color(0xFF7A4800),

                            fontWeight = FontWeight.Bold,

                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),

                            textAlign = TextAlign.Center
                        )
                    }

                    if (d.status == DefectStatus.FIXED) {

                        Text(

                            text = "Неисправность устранена",

                            color =
                                if (dark) Color(0xFF99E2DB)
                                else Color(0xFF00695C),

                            fontWeight = FontWeight.Bold,

                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),

                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }

        } ?: Box(

            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),

            contentAlignment = Alignment.Center

        ) {

            CircularProgressIndicator(
                color = colors.primary
            )
        }
    }
}


// Карточка ИИ-помощника

@Composable
private fun AiSuggestionCard(
    state: AiUiState,
    onAnalyze: () -> Unit
) {

    val colors = MaterialTheme.colorScheme

    val dark = colors.background.luminance() < 0.5f

    val aiBackground =
        if (dark) Color(0xFF30283F)
        else Color(0xFFF3EDF9)

    val aiAccent =
        if (dark) Color(0xFFD9CAFF)
        else Color(0xFF6A3FB5)

    val aiBorder =
        if (dark) Color(0xFF665382)
        else Color(0xFFD3C1ED)

    val buttonBackground =
        if (dark) Color(0xFF594080)
        else Color(0xFF6A3FB5)

    Card(

        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(16.dp),

        border = BorderStroke(
            1.dp,
            aiBorder
        ),

        colors = CardDefaults.cardColors(
            containerColor = aiBackground,
            contentColor = colors.onBackground
        )

    ) {

        Column(

            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalArrangement =
                Arrangement.spacedBy(12.dp)

        ) {

            Text(
                text = "✦ ИИ-помощник",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = aiAccent
            )

            Text(
                text = "Дополнительный анализ обнаруженной неисправности.",
                fontSize = 14.sp,
                color = colors.onSurfaceVariant
            )

            // Результат анализа

            state.suggestion?.let { suggestion ->

                HorizontalDivider(
                    color = aiBorder
                )

                Text(
                    text = "Результат анализа",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = aiAccent
                )

                AiResultField(
                    label = "Предполагаемая категория",
                    value = state.categoryName
                        ?: "Категория №${suggestion.categoryId}"
                )

                AiResultField(
                    label = "Предполагаемый тип",
                    value = state.typeName
                        ?: "Тип №${suggestion.typeId}"
                )

                Text(
                    text = "Рекомендуемая степень опасности",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariant
                )

                val severityText =
                    when (suggestion.severity.uppercase()) {

                        "LOW" -> "Низкая"

                        "MEDIUM" -> "Средняя"

                        "CRITICAL" -> "Критическая"

                        else -> "Не определена"
                    }

                val severityBackground =
                    when (suggestion.severity.uppercase()) {

                        "LOW" ->
                            if (dark) Color(0xFF203D29)
                            else Color(0xFFDFF2E1)

                        "MEDIUM" ->
                            if (dark) Color(0xFF40391E)
                            else Color(0xFFFFF0D6)

                        "CRITICAL" ->
                            colors.errorContainer

                        else ->
                            colors.surfaceVariant
                    }

                val severityColor =
                    when (suggestion.severity.uppercase()) {

                        "LOW" ->
                            if (dark) Color(0xFFA5D6A7)
                            else Color(0xFF1B5E20)

                        "MEDIUM" ->
                            if (dark) Color(0xFFFFD477)
                            else Color(0xFF7A4800)

                        "CRITICAL" ->
                            colors.onErrorContainer

                        else ->
                            colors.onSurfaceVariant
                    }

                Surface(

                    color = severityBackground,

                    shape = RoundedCornerShape(8.dp)

                ) {

                    Text(

                        text = severityText,

                        color = severityColor,

                        fontWeight = FontWeight.Bold,

                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        )
                    )
                }

                // Уверенность ИИ

                val confidence = suggestion.confidence

                if (confidence in 0.0..1.0) {

                    val confidencePercent =
                        (confidence * 100).roundToInt()

                    Row(

                        modifier = Modifier.fillMaxWidth(),

                        horizontalArrangement =
                            Arrangement.SpaceBetween,

                        verticalAlignment =
                            Alignment.CenterVertically

                    ) {

                        Text(
                            text = "Уверенность анализа",
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariant
                        )

                        Text(
                            text = "$confidencePercent%",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = aiAccent
                        )
                    }

                    Box(

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(
                                aiBorder,
                                RoundedCornerShape(4.dp)
                            )

                    ) {

                        Box(

                            modifier = Modifier
                                .fillMaxWidth(
                                    confidence.toFloat()
                                )
                                .fillMaxHeight()
                                .background(
                                    aiAccent,
                                    RoundedCornerShape(4.dp)
                                )
                        )
                    }

                } else {

                    AiResultField(
                        label = "Показатель уверенности",
                        value = confidence.toString()
                    )
                }

                HorizontalDivider(
                    color = aiBorder
                )

                Text(
                    text = "Заключение",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground
                )

                Text(
                    text = suggestion.summary,
                    fontSize = 15.sp,
                    color = colors.onBackground,
                    lineHeight = 22.sp
                )

                AiResultField(
                    label = "Источник",
                    value = if (
                        suggestion.source.equals(
                            "ai",
                            ignoreCase = true
                        )
                    ) {
                        "ИИ"
                    } else {
                        suggestion.source
                    }
                )

                Surface(

                    color = colors.surface,

                    shape = RoundedCornerShape(10.dp)

                ) {

                    Text(

                        text = "Результат носит рекомендательный характер. Окончательную оценку неисправности выполняет специалист.",

                        fontSize = 13.sp,

                        color = colors.onSurfaceVariant,

                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Сообщение об ошибке

            state.errorMessage?.let { message ->

                Surface(

                    modifier = Modifier.fillMaxWidth(),

                    color = colors.errorContainer,

                    shape = RoundedCornerShape(10.dp)

                ) {

                    Text(

                        text = message,

                        fontSize = 14.sp,

                        color = colors.onErrorContainer,

                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Кнопка анализа

            Button(

                onClick = onAnalyze,

                enabled = !state.isLoading,

                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),

                shape = RoundedCornerShape(12.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonBackground,
                    contentColor = Color.White
                )

            ) {

                if (state.isLoading) {

                    CircularProgressIndicator(

                        modifier = Modifier.size(20.dp),

                        color = aiAccent,

                        strokeWidth = 2.dp
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        text = "Выполняется анализ...",
                        fontSize = 15.sp
                    )

                } else {

                    Text(

                        text = when {

                            state.errorMessage != null ->
                                "Повторить попытку"

                            state.suggestion != null ->
                                "Повторить анализ"

                            else ->
                                "Анализ с помощью ИИ"
                        },

                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}


// Строка результата анализа

@Composable
private fun AiResultField(
    label: String,
    value: String
) {

    val colors = MaterialTheme.colorScheme

    Column(

        verticalArrangement =
            Arrangement.spacedBy(4.dp)

    ) {

        Text(
            text = label,
            fontSize = 13.sp,
            color = colors.onSurfaceVariant
        )

        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onBackground
        )
    }
}