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
fun DefectScreen(
    defectId: String,
    onNavigateBack: () -> Unit,
    viewModel: DefectViewModel = hiltViewModel()
) {
    val defect by viewModel.uiState.collectAsState()
    val userRole by viewModel.userRole.collectAsState() // <-- Получаем роль

    LaunchedEffect(defectId) {
        viewModel.loadDefect(defectId)
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F7F9))) {
        TopAppBar(
            title = { Text("Неисправность", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White,
                titleContentColor = Color.Black, // <-- Черный заголовок
                navigationIconContentColor = Color.Black
            )
        )

        defect?.let { d ->
            Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {

                // Отображение фото, если оно есть
                if (d.photoUrl != null) {
                    AsyncImage(
                        model = d.photoUrl,
                        contentDescription = "Фото неисправности",
                        modifier = Modifier.fillMaxWidth().height(200.dp).background(Color.LightGray, RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Заголовок (черный)
                Text("Расшатан болт крепления", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                Spacer(modifier = Modifier.height(8.dp))

                // Данные
                Text("Участок: Перегон А — Б", fontSize = 16.sp, color = Color.Gray)
                Text("Пикет: ${d.picket}", fontSize = 16.sp, color = Color.Gray)
                Text("Комментарий: ${d.comment ?: "Нет"}", fontSize = 16.sp, color = Color.Black)

                Spacer(modifier = Modifier.weight(1f))

                // Блок с кнопками смены статуса
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {

                    // Если статус "Новая", показываем кнопку "В работу" (доступно всем)
                    if (d.status == DefectStatus.NEW) {
                        Button(
                            onClick = { viewModel.changeStatus(DefectStatus.IN_PROGRESS) },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A3FB5)), // Фиолетовый
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Взять в работу", color = Color.White, fontSize = 16.sp)
                        }
                    }

                    // Если статус "В работе", показываем кнопку "Устранено" (ТОЛЬКО БРИГАДИР/ДИСПЕТЧЕР)
                    if (d.status == DefectStatus.IN_PROGRESS && (userRole == "FOREMAN" || userRole == "DISPATCHER")) {
                        Button(
                            onClick = { viewModel.changeStatus(DefectStatus.FIXED) },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00695C)), // Зеленый
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Отметить устранённой", color = Color.White, fontSize = 16.sp)
                        }
                    }

                    // Если статус "В работе", но роль Монтёр - показываем текст
                    if (d.status == DefectStatus.IN_PROGRESS && userRole == "WORKER") {
                        Text(
                            "Ожидает проверки бригадиром",
                            color = Color(0xFF7A4800),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    // Если уже устранено
                    if (d.status == DefectStatus.FIXED) {
                        Text(
                            "Неисправность устранена",
                            color = Color(0xFF00695C),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF1B4F9C))
        }
    }
}