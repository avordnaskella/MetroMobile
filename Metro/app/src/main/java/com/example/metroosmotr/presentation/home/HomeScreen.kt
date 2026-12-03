package com.example.metroosmotr.presentation.home

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.metroosmotr.R
import com.example.metroosmotr.presentation.navigation.BottomNavBar

/**
 * Главный экран приложения.
 * Отображает информацию о текущей смене, статистику по неисправностям
 * и предоставляет навигацию к другим экранам (с учетом ролей).
 */
@Composable
fun HomeScreen(
    navController: NavController,
    onNavigateToCreate: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val context = LocalContext.current

    // Запускаем фоновую синхронизацию при открытии экрана
    LaunchedEffect(Unit) {
        viewModel.startBackgroundSync()
    }

    Scaffold(
        bottomBar = { BottomNavBar(navController) },
        containerColor = Color(0xFFF6F7F9)
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Шапка с ролью
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.main_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Surface(color = Color(0xFFD8E4F8), shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = when(userRole) {
                            "WORKER" -> "Монтёр"
                            "FOREMAN" -> "Бригадир"
                            else -> "Диспетчер"
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        color = Color(0xFF0B2A57),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFD8E4F8)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Текущая смена", fontSize = 13.sp, color = Color(0xFF0B2A57))
                    Text(uiState.currentShift, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B2A57))
                    Text("с ${uiState.shiftTime} · бригада ${uiState.shiftTeam} чел.", fontSize = 14.sp, color = Color(0xFF0B2A57))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0D6)), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(uiState.unsyncedCount.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7A4800))
                        Text("Не отправлено", fontSize = 13.sp, color = Color(0xFF7A4800))
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFBE3E3)), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(uiState.criticalCount.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8E1B1B))
                        Text("Критических", fontSize = 13.sp, color = Color(0xFF8E1B1B))
                    }
                }
            }

            // Кнопка создания (скрыта для Диспетчера)
            if (userRole != "DISPATCHER") {
                Button(
                    onClick = {
                        if (uiState.currentShift != "Смена не открыта") onNavigateToCreate()
                        else Toast.makeText(context, "Сначала откройте смену!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B4F9C)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text(stringResource(R.string.btn_new_defect), color = Color.White, fontSize = 16.sp) }
            }

            // Кнопка синхронизации (только для Бригадира и Диспетчера)
            if (userRole == "FOREMAN" || userRole == "DISPATCHER") {
                OutlinedButton(
                    onClick = { viewModel.triggerManualSync { message -> Toast.makeText(context, message, Toast.LENGTH_LONG).show() } },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, Color(0xFF4CAF50)),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    if (uiState.isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFF4CAF50))
                    else Text("🔄 Синхронизировать сейчас", color = Color(0xFF4CAF50), fontSize = 16.sp)
                }
            }

            OutlinedButton(
                onClick = { navController.navigate("list") },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, Color(0xFF1B4F9C)),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Список неисправностей", color = Color(0xFF1B4F9C), fontSize = 16.sp) }

            OutlinedButton(
                onClick = { navController.navigate("shift") },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, Color(0xFF1B4F9C)),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("Смена осмотра", color = Color(0xFF1B4F9C), fontSize = 16.sp) }
        }
    }
}