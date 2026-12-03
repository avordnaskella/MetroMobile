package com.example.metroosmotr.presentation.list

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.metroosmotr.R
import com.example.metroosmotr.domain.model.Defect
import com.example.metroosmotr.domain.model.DefectStatus
import com.example.metroosmotr.domain.model.Severity
import com.example.metroosmotr.presentation.navigation.BottomNavBar
/**
 * Экран списка неисправностей.
 * Отображает список карточек с возможностью поиска и фильтрации.
 * Адаптируется под альбомную ориентацию.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    navController: NavController,
    onNavigateToDefect: (String) -> Unit,
    viewModel: ListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Проверяем ориентацию
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.list_title), fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF6F7F9),
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black
                )
            )
        },
        bottomBar = { BottomNavBar(navController) },
        containerColor = Color(0xFFF6F7F9)
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {

            // В альбомной ориентации делаем поиск и фильтры компактными
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = {
                    Text(
                        text = if (isLandscape) "Поиск..." else "Поиск по пикету, тексту...",
                        fontSize = if (isLandscape) 12.sp else 14.sp // <-- Уменьшили шрифт (было 14, стало 14 для портрета)
                    )
                },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp), // <-- Уменьшили шрифт вводимого текста
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isLandscape) 4.dp else 8.dp)
                    .height(if (isLandscape) 40.dp else 52.dp), // <-- Увеличили высоту для портрета (было 48, стало 52)
                shape = RoundedCornerShape(8.dp),
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(if (isLandscape) 18.dp else 20.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isLandscape) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
            ) {
                FilterChip(
                    selected = uiState.selectedStatus == null,
                    onClick = { viewModel.onStatusFilterChange(null) },
                    label = { Text("Все", fontSize = if (isLandscape) 10.sp else 12.sp) },
                    modifier = Modifier.height(if (isLandscape) 28.dp else 32.dp)
                )
                FilterChip(
                    selected = uiState.selectedStatus == DefectStatus.NEW,
                    onClick = { viewModel.onStatusFilterChange(DefectStatus.NEW) },
                    label = { Text("Новые", fontSize = if (isLandscape) 10.sp else 12.sp) },
                    modifier = Modifier.height(if (isLandscape) 28.dp else 32.dp)
                )
                FilterChip(
                    selected = uiState.selectedStatus == DefectStatus.IN_PROGRESS,
                    onClick = { viewModel.onStatusFilterChange(DefectStatus.IN_PROGRESS) },
                    label = { Text("В работе", fontSize = if (isLandscape) 10.sp else 12.sp) },
                    modifier = Modifier.height(if (isLandscape) 28.dp else 32.dp)
                )
                FilterChip(
                    selected = uiState.selectedStatus == DefectStatus.FIXED,
                    onClick = { viewModel.onStatusFilterChange(DefectStatus.FIXED) },
                    label = { Text("Устранены", fontSize = if (isLandscape) 10.sp else 12.sp) },
                    modifier = Modifier.height(if (isLandscape) 28.dp else 32.dp)
                )
            }

            if (uiState.defects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Неисправностей нет", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(if (isLandscape) 8.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
                ) {
                    items(uiState.defects) { defect ->
                        DefectCard(defect) { onNavigateToDefect(defect.id) }
                    }
                }
            }
        }
    }
}

@Composable
fun DefectCard(defect: Defect, onClick: () -> Unit) {
    val severityColor = when (defect.severity) {
        Severity.CRITICAL -> Color(0xFFC62828)
        Severity.MEDIUM -> Color(0xFFB26A00)
        Severity.LOW -> Color(0xFF2E7D32)
    }

    // Маппинг для отображения
    val categoryName = when (defect.categoryId) {
        1 -> "Рельсовое полотно"
        2 -> "Крепления"
        3 -> "Земляное полотно"
        4 -> "Конструкции тоннеля"
        else -> "Другое"
    }
    val typeName = when (defect.typeId) {
        1 -> "Расшатан болт"
        2 -> "Трещина рельса"
        3 -> "Просадка пути"
        else -> "Неисправность"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(severityColor))
            Column(modifier = Modifier.padding(12.dp)) {
                Text(typeName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Перегон А — Б · Путь 1 · ПК ${defect.picket} ($categoryName)", fontSize = 13.sp, color = Color(0xFF4B5563))
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Badge(when(defect.severity) {
                        Severity.CRITICAL -> "Критическая";
                        Severity.MEDIUM -> "Средняя";
                        Severity.LOW -> "Низкая"
                    }, severityColor.copy(alpha = 0.15f), severityColor)

                    val (statusText, statusColor) = when (defect.status) {
                        DefectStatus.NEW -> "Новая" to Color(0xFF1565C0)
                        DefectStatus.IN_PROGRESS -> "В работе" to Color(0xFF6A3FB5)
                        DefectStatus.FIXED -> "Устранена" to Color(0xFF00695C)
                        DefectStatus.VERIFIED -> "Проверена" to Color(0xFF4B5563)
                    }
                    Badge(statusText, statusColor.copy(alpha = 0.15f), statusColor)
                }
            }
        }
    }
}

@Composable
fun Badge(text: String, bgColor: Color, textColor: Color) {
    Box(modifier = Modifier.background(bgColor, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = textColor, fontSize = 13.sp)
    }
}