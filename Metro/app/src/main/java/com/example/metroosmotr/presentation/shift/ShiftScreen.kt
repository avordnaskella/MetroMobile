package com.example.metroosmotr.presentation.shift
/**
 * Экран смены осмотра.
 * Отображает текущую смену, сводку по неисправностям и позволяет закрыть смену (для бригадира)
 * или экспортировать отчет в PDF.
 */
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.res.stringResource
import com.example.metroosmotr.R


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftScreen(
    navController: NavController,
    onNavigateBack: () -> Unit,
    viewModel: ShiftViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shift_title), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White, titleContentColor = Color.Black, navigationIconContentColor = Color.Black)
            )
        },
        bottomBar = { BottomNavBar(navController) },
        containerColor = Color(0xFFF6F7F9)
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (uiState.shift == null) {
                Spacer(modifier = Modifier.height(48.dp))
                Text("Смена закрыта", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                Text("Создание новых неисправностей недоступно.", color = Color.Gray, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { viewModel.startNewShift() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B4F9C)),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Открыть новую смену", fontSize = 16.sp, color = Color.White) }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFD8E4F8))) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Text("Смена открыта", fontSize = 13.sp, color = Color(0xFF0B2A57))
                        Text(uiState.shift!!.sectionName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B2A57))
                        Text("с ${uiState.shift!!.startTime} · бригада ${uiState.shift!!.teamSize} чел.", fontSize = 14.sp, color = Color(0xFF0B2A57))
                    }
                }

                Text("Сводка смены", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(uiState.summary.criticalCount.toString(), "Критич.", Color(0xFFFBE3E3), Color(0xFF8E1B1B), Modifier.weight(1f))
                    StatCard(uiState.summary.mediumCount.toString(), "Средн.", Color(0xFFFFF0D6), Color(0xFF7A4800), Modifier.weight(1f))
                    StatCard(uiState.summary.lowCount.toString(), "Низк.", Color(0xFFDFF2E1), Color(0xFF1B5E20), Modifier.weight(1f))
                }

                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RowItem("Рельсовое полотно", uiState.summary.railCount.toString())
                        RowItem("Крепления", uiState.summary.fastenerCount.toString())
                        RowItem("Земляное полотно", uiState.summary.earthworkCount.toString())
                        RowItem("Конструкции тоннеля", uiState.summary.tunnelCount.toString())
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (userRole == "FOREMAN") {
                    Button(
                        onClick = { viewModel.closeShift { navController.navigate(Screen.Home.route) { popUpTo(Screen.Home.route) { inclusive = true } } } },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B4F9C)),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Закрыть смену", fontSize = 16.sp, color = Color.White) }
                }

                OutlinedButton(
                    onClick = {
                        val fileUri = PdfExporter.exportShiftSummary(
                            context = context,
                            shift = uiState.shift,
                            summary = uiState.summary,
                            defects = uiState.defects
                        )
                        if (fileUri != null) {
                            Toast.makeText(context, "PDF сохранен в Загрузки", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp), // <-- ВЕРНУЛИ РАЗМЕРЫ
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, Color(0xFF1B4F9C)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1B4F9C))
                ) { Text("Экспорт сводки в PDF", fontSize = 16.sp) }
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, bgColor: Color, textColor: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = bgColor), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = textColor)
            Text(label, fontSize = 13.sp, color = textColor)
        }
    }
}

@Composable
fun RowItem(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF4B5563))
        Text(value, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(color = Color(0xFFE6E9EE), thickness = 1.dp)
}