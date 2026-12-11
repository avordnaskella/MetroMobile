package com.example.metroosmotr.presentation.shift

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.metroosmotr.presentation.navigation.BottomNavBar
import com.example.metroosmotr.presentation.navigation.Screen
import com.example.metroosmotr.R

/**
 * Экран управления рабочей сменой.
 *
 * Позволяет просматривать состояние текущей смены,
 * выбирать участок, открывать и закрывать смену,
 * просматривать статистику обнаруженных неисправностей
 * и экспортировать сводку в PDF.
 *
 * Открытие смены выполняется через сервер.
 * Закрытие смены выполняется локально без удаления
 * накопленных неисправностей.
 *
 * @param navController Контроллер навигации приложения.
 * @param onNavigateBack Действие при возврате назад.
 * @param viewModel ViewModel управления сменой.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftScreen(
    navController: NavController,
    onNavigateBack: () -> Unit,
    viewModel: ShiftViewModel = hiltViewModel()
) {

    // --- СОСТОЯНИЕ ЭКРАНА ---

    val uiState by viewModel.uiState.collectAsState()
    val userRole by viewModel.userRole.collectAsState()

    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    // Определяем текущую цветовую тему приложения.
    val dark = colors.background.luminance() < 0.5f

    // Состояние выпадающего списка участков.
    var sectionExpanded by remember {
        mutableStateOf(false)
    }

    val shift = uiState.shift

    Scaffold(

        // --- ВЕРХНЯЯ ПАНЕЛЬ ---

        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.shift_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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

        // --- НИЖНЯЯ НАВИГАЦИЯ ---

        bottomBar = {
            BottomNavBar(navController)
        },

        containerColor = colors.background,
        contentColor = colors.onBackground

    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // --- СООБЩЕНИЕ ОБ ОШИБКЕ ---

            uiState.errorMessage?.let { message ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = colors.errorContainer,
                        contentColor = colors.onErrorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {

                        Text(
                            text = message,
                            fontSize = 14.sp
                        )

                        TextButton(
                            onClick = {
                                viewModel.clearError()
                            },
                            modifier = Modifier.align(Alignment.End),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = colors.onErrorContainer
                            )
                        ) {
                            Text("Закрыть")
                        }
                    }
                }
            }

            // --- СОСТОЯНИЕ ЗАКРЫТОЙ СМЕНЫ ---

            if (shift == null) {

                Spacer(Modifier.height(48.dp))

                Text(
                    text = "Смена закрыта",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground
                )

                Text(
                    text = "Создание новых неисправностей недоступно.",
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                // Открытие новой смены доступно только бригадиру.
                if (userRole == "FOREMAN") {

                    // --- ВЫБОР УЧАСТКА ---

                    if (uiState.isSectionsLoading) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = colors.primary
                        )

                        Text(
                            text = "Загрузка участков...",
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp
                        )

                    } else if (uiState.sections.isEmpty()) {

                        Text(
                            text = "Нет доступных участков",
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        OutlinedButton(
                            onClick = {
                                viewModel.loadSections()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Повторить загрузку")
                        }

                    } else {

                        // Выпадающий список реальных участков,
                        // полученных из серверного справочника.
                        ExposedDropdownMenuBox(
                            expanded = sectionExpanded,
                            onExpandedChange = {
                                if (!uiState.isLoading) {
                                    sectionExpanded = !sectionExpanded
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {

                            OutlinedTextField(
                                value = uiState.selectedSection
                                    ?.name.orEmpty(),

                                onValueChange = {},

                                readOnly = true,

                                enabled = !uiState.isLoading,

                                label = {
                                    Text("Участок осмотра")
                                },

                                trailingIcon = {
                                    ExposedDropdownMenuDefaults
                                        .TrailingIcon(
                                            expanded = sectionExpanded
                                        )
                                },

                                modifier = Modifier
                                    .menuAnchor(
                                        type = ExposedDropdownMenuAnchorType.PrimaryNotEditable
                                    )
                                    .fillMaxWidth(),

                                shape = RoundedCornerShape(12.dp),

                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = colors.onSurface,
                                    unfocusedTextColor = colors.onSurface,
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.outline,
                                    focusedLabelColor = colors.primary,
                                    unfocusedLabelColor =
                                        colors.onSurfaceVariant
                                )
                            )

                            ExposedDropdownMenu(
                                expanded = sectionExpanded,
                                onDismissRequest = {
                                    sectionExpanded = false
                                }
                            ) {

                                uiState.sections.forEach { section ->

                                    DropdownMenuItem(
                                        text = {
                                            Text(section.name)
                                        },
                                        onClick = {
                                            viewModel.selectSection(section)
                                            sectionExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // --- ОТКРЫТИЕ НОВОЙ СМЕНЫ ---

                    Button(
                        onClick = {
                            viewModel.startNewShift()
                        },

                        enabled = !uiState.isLoading &&
                                !uiState.isSectionsLoading &&
                                uiState.selectedSection != null,

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),

                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),

                        shape = RoundedCornerShape(12.dp)
                    ) {

                        if (uiState.isLoading) {

                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.onSurfaceVariant
                            )

                            Spacer(Modifier.width(10.dp))

                            Text(
                                text = "Открытие смены...",
                                fontSize = 16.sp
                            )

                        } else {

                            Text(
                                text = "Открыть новую смену",
                                fontSize = 16.sp
                            )
                        }
                    }

                } else {

                    // Остальные пользователи не могут
                    // самостоятельно регистрировать смену.
                    Text(
                        text = "Открыть смену может только бригадир.",
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }

            } else {

                // --- ИНФОРМАЦИЯ ОБ АКТИВНОЙ СМЕНЕ ---

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth()
                    ) {

                        Text(
                            text = "Смена открыта",
                            fontSize = 13.sp
                        )

                        Text(
                            text = shift.sectionName,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // Отображаем время открытия текущей смены.
                        Text(
                            text = "с ${shift.startTime}",
                            fontSize = 14.sp
                        )

                    }
                }

                // --- СТАТИСТИКА ТЕКУЩЕЙ СМЕНЫ ---

                Text(
                    text = "Сводка смены",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                // Распределение неисправностей по опасности.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    StatCard(
                        value = uiState.summary.criticalCount.toString(),
                        label = "Критич.",
                        bgColor = colors.errorContainer,
                        textColor = colors.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        value = uiState.summary.mediumCount.toString(),
                        label = "Средн.",
                        bgColor = if (dark) {
                            Color(0xFF40391E)
                        } else {
                            Color(0xFFFFF0D6)
                        },
                        textColor = if (dark) {
                            Color(0xFFFFD477)
                        } else {
                            Color(0xFF7A4800)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    StatCard(
                        value = uiState.summary.lowCount.toString(),
                        label = "Низк.",
                        bgColor = if (dark) {
                            Color(0xFF203D29)
                        } else {
                            Color(0xFFDFF2E1)
                        },
                        textColor = if (dark) {
                            Color(0xFFA5D6A7)
                        } else {
                            Color(0xFF1B5E20)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // --- РАСПРЕДЕЛЕНИЕ ПО КАТЕГОРИЯМ ---

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = colors.surface,
                        contentColor = colors.onSurface
                    )
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        RowItem(
                            label = "Рельсовое полотно",
                            value = uiState.summary.railCount.toString()
                        )

                        RowItem(
                            label = "Крепления",
                            value = uiState.summary.fastenerCount.toString()
                        )

                        RowItem(
                            label = "Земляное полотно",
                            value = uiState.summary.earthworkCount.toString()
                        )

                        RowItem(
                            label = "Конструкции тоннеля",
                            value = uiState.summary.tunnelCount.toString()
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // --- ЗАКРЫТИЕ СМЕНЫ ---

                // Закрытие смены доступно только бригадиру.
                if (userRole == "FOREMAN") {

                    Button(
                        onClick = {
                            viewModel.closeShift {

                                // Возвращаемся на главный экран
                                // после успешного закрытия смены.
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.Home.route) {
                                        inclusive = true
                                    }
                                }
                            }
                        },

                        enabled = !uiState.isLoading,

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),

                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),

                        shape = RoundedCornerShape(12.dp)
                    ) {

                        if (uiState.isLoading) {

                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.onSurfaceVariant
                            )

                            Spacer(Modifier.width(10.dp))

                            Text(
                                text = "Закрытие смены...",
                                fontSize = 16.sp
                            )

                        } else {

                            Text(
                                text = "Закрыть смену",
                                fontSize = 16.sp
                            )
                        }
                    }
                }

                // --- ЭКСПОРТ СВОДКИ В PDF ---

                OutlinedButton(
                    onClick = {

                        // Экспортируем только неисправности,
                        // принадлежащие текущей смене.
                        val fileUri = PdfExporter.exportShiftSummary(
                            context = context,
                            shift = shift,
                            summary = uiState.summary,
                            defects = uiState.defects
                        )

                        if (fileUri != null) {

                            Toast.makeText(
                                context,
                                "PDF сохранен в Загрузки",
                                Toast.LENGTH_LONG
                            ).show()

                        } else {

                            Toast.makeText(
                                context,
                                "Не удалось сохранить PDF",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },

                    enabled = !uiState.isLoading,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),

                    shape = RoundedCornerShape(12.dp),

                    border = BorderStroke(
                        2.dp,
                        colors.primary
                    ),

                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.primary
                    )
                ) {

                    Text(
                        text = "Экспорт сводки в PDF",
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

/**
 * Карточка статистики неисправностей.
 *
 * Отображает количество неисправностей определённого
 * уровня опасности с соответствующим цветовым оформлением.
 *
 * @param value Количество неисправностей.
 * @param label Название уровня опасности.
 * @param bgColor Цвет фона карточки.
 * @param textColor Цвет текста.
 * @param modifier Модификатор компонента.
 */
@Composable
fun StatCard(
    value: String,
    label: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {

    Card(
        colors = CardDefaults.cardColors(
            containerColor = bgColor,
            contentColor = textColor
        ),
        modifier = modifier
    ) {

        Column(
            modifier = Modifier.padding(12.dp)
        ) {

            Text(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = label,
                fontSize = 13.sp
            )
        }
    }
}

/**
 * Строка статистики по категории неисправностей.
 *
 * @param label Название категории.
 * @param value Количество неисправностей данной категории.
 */
@Composable
fun RowItem(
    label: String,
    value: String
) {

    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(
            text = label,
            color = colors.onSurfaceVariant
        )

        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface
        )
    }

    HorizontalDivider(
        color = colors.outline.copy(alpha = 0.35f),
        thickness = 1.dp
    )
}