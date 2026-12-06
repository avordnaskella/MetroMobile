package com.example.metroosmotr.presentation.defect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefectScreen(defectId: String, onNavigateBack: () -> Unit, viewModel: DefectViewModel = hiltViewModel()) {
    val defect by viewModel.uiState.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val progressBackground = if (dark) Color(0xFF383052) else Color(0xFF6A3FB5)
    val progressText = if (dark) Color(0xFFD9CAFF) else Color.White
    val fixedBackground = if (dark) Color(0xFF173E42) else Color(0xFF00695C)
    val fixedText = if (dark) Color(0xFF99E2DB) else Color.White
    LaunchedEffect(defectId) { viewModel.loadDefect(defectId) }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Неисправность", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface, titleContentColor = colors.onSurface, navigationIconContentColor = colors.onSurface))
        }, containerColor = colors.background, contentColor = colors.onBackground
    ) { paddingValues ->
        defect?.let { d ->
            Column(Modifier.fillMaxSize().padding(paddingValues).padding(16.dp)) {
                if (d.photoUrl != null) {
                    AsyncImage(model = d.photoUrl, contentDescription = "Фото неисправности", modifier = Modifier.fillMaxWidth().height(200.dp).background(colors.surfaceVariant, RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    Spacer(Modifier.height(16.dp))
                }
                Text("Расшатан болт крепления", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.onBackground)
                Spacer(Modifier.height(8.dp))
                Text("Участок: Перегон А — Б", fontSize = 16.sp, color = colors.onSurfaceVariant)
                Text("Пикет: ${d.picket}", fontSize = 16.sp, color = colors.onSurfaceVariant)
                Text("Комментарий: ${d.comment ?: "Нет"}", fontSize = 16.sp, color = colors.onBackground)
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.status == DefectStatus.NEW) {
                        Button(onClick = { viewModel.changeStatus(DefectStatus.IN_PROGRESS) }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = progressBackground, contentColor = progressText), shape = RoundedCornerShape(12.dp)) { Text("Взять в работу", fontSize = 16.sp) }
                    }
                    if (d.status == DefectStatus.IN_PROGRESS && (userRole == "FOREMAN" || userRole == "DISPATCHER")) {
                        Button(onClick = { viewModel.changeStatus(DefectStatus.FIXED) }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = fixedBackground, contentColor = fixedText), shape = RoundedCornerShape(12.dp)) { Text("Отметить устранённой", fontSize = 16.sp) }
                    }
                    if (d.status == DefectStatus.IN_PROGRESS && userRole == "WORKER") {
                        Text("Ожидает проверки бригадиром", color = if (dark) Color(0xFFFFD477) else Color(0xFF7A4800), fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
                    }
                    if (d.status == DefectStatus.FIXED) {
                        Text("Неисправность устранена", color = if (dark) Color(0xFF99E2DB) else Color(0xFF00695C), fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center)
                    }
                }
            }
        } ?: Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colors.primary) }
    }
}