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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    navController: NavController,
    onNavigateToDefect: (String) -> Unit,
    viewModel: ListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.list_title), fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background, titleContentColor = colors.onBackground, navigationIconContentColor = colors.onBackground)
            )
        },
        bottomBar = { BottomNavBar(navController) },
        containerColor = colors.background,
        contentColor = colors.onBackground
    ) { paddingValues ->
        Column(Modifier.fillMaxSize().padding(paddingValues)) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = { Text(if (isLandscape) "Поиск..." else "Поиск по пикету, тексту...", fontSize = if (isLandscape) 12.sp else 14.sp) },
                textStyle = TextStyle(fontSize = 14.sp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (isLandscape) 4.dp else 8.dp).heightIn(min = 56.dp),
                shape = RoundedCornerShape(8.dp),
                leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(20.dp)) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
                    focusedTextColor = colors.onSurface, unfocusedTextColor = colors.onSurface,
                    focusedPlaceholderColor = colors.onSurfaceVariant, unfocusedPlaceholderColor = colors.onSurfaceVariant,
                    focusedLeadingIconColor = colors.primary, unfocusedLeadingIconColor = colors.onSurfaceVariant,
                    focusedBorderColor = colors.primary, unfocusedBorderColor = colors.outline, cursorColor = colors.primary
                )
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = if (isLandscape) 2.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
            ) {
                val filters = listOf(null to "Все", DefectStatus.NEW to "Новые", DefectStatus.IN_PROGRESS to "В работе", DefectStatus.FIXED to "Устранены")
                filters.forEach { (status, label) ->
                    FilterChip(
                        selected = uiState.selectedStatus == status,
                        onClick = { viewModel.onStatusFilterChange(status) },
                        label = { Text(label, fontSize = if (isLandscape) 10.sp else 12.sp) },
                        modifier = Modifier.height(if (isLandscape) 28.dp else 32.dp),
                        colors = FilterChipDefaults.filterChipColors(labelColor = colors.onSurfaceVariant, selectedContainerColor = colors.primaryContainer, selectedLabelColor = colors.onPrimaryContainer)
                    )
                }
            }
            if (uiState.defects.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Неисправностей нет", color = colors.onSurfaceVariant) }
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(if (isLandscape) 8.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)) {
                    items(uiState.defects) { defect -> DefectCard(defect) { onNavigateToDefect(defect.id) } }
                }
            }
        }
    }
}

@Composable
fun DefectCard(defect: Defect, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val severityColor = when (defect.severity) {
        Severity.CRITICAL -> if (dark) Color(0xFFFFB4AB) else Color(0xFFC62828)
        Severity.MEDIUM -> if (dark) Color(0xFFFFD477) else Color(0xFF805000)
        Severity.LOW -> if (dark) Color(0xFFA5D6A7) else Color(0xFF2E7D32)
    }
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
    Card(colors = CardDefaults.cardColors(containerColor = colors.surface, contentColor = colors.onSurface), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(severityColor))
            Column(Modifier.padding(12.dp)) {
                Text(typeName, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Перегон А — Б · Путь 1 · ПК ${defect.picket} ($categoryName)", fontSize = 13.sp, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Badge(when (defect.severity) { Severity.CRITICAL -> "Критическая"; Severity.MEDIUM -> "Средняя"; Severity.LOW -> "Низкая" }, severityColor.copy(alpha = 0.15f), severityColor)
                    val (statusText, statusColor) = when (defect.status) {
                        DefectStatus.NEW -> "Новая" to colors.primary
                        DefectStatus.IN_PROGRESS -> "В работе" to (if (dark) Color(0xFFD9CAFF) else Color(0xFF6A3FB5))
                        DefectStatus.FIXED -> "Устранена" to (if (dark) Color(0xFF99E2DB) else Color(0xFF00695C))
                        DefectStatus.VERIFIED -> "Проверена" to colors.onSurfaceVariant
                    }
                    Badge(statusText, statusColor.copy(alpha = 0.15f), statusColor)
                }
            }
        }
    }
}

@Composable
fun Badge(text: String, bgColor: Color, textColor: Color) {
    Box(Modifier.background(bgColor, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) { Text(text, color = textColor, fontSize = 13.sp) }
}
