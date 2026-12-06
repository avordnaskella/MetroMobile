package com.example.metroosmotr.presentation.home

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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

@Composable
fun HomeScreen(
    navController: NavController,
    onNavigateToCreate: () -> Unit,
    darkTheme: Boolean = false,
    onThemeChange: (Boolean) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    val warningBackground = if (darkTheme) {
        Color(0xFF383052)
    } else {
        Color(0xFFEDE7F6)
    }

    val warningText = if (darkTheme) {
        Color(0xFFD9CAFF)
    } else {
        Color(0xFF5E358A)
    }

    val syncColor = if (darkTheme) {
        Color(0xFF81C784)
    } else {
        Color(0xFF2E7D32)
    }

    // Фоновая синхронизация
    LaunchedEffect(Unit) {
        viewModel.startBackgroundSync()
    }

    Scaffold(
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Шапка, переключатель темы и роль
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.main_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        onThemeChange(!darkTheme)
                    }
                ) {
                    Text(
                        text = if (darkTheme) "☀️" else "🌙",
                        fontSize = 26.sp,
                        color = colors.primary
                    )
                }

                Surface(
                    color = colors.primaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = when (userRole) {
                            "WORKER" -> "Монтёр"
                            "FOREMAN" -> "Бригадир"
                            else -> "Диспетчер"
                        },
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 4.dp
                        ),
                        fontSize = 12.sp,
                        color = colors.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Текущая смена
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        "Текущая смена",
                        fontSize = 13.sp
                    )

                    Text(
                        uiState.currentShift,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "с ${uiState.shiftTime} · бригада ${uiState.shiftTeam} чел.",
                        fontSize = 14.sp
                    )
                }
            }

            // Статистика неисправностей
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = warningBackground,
                        contentColor = warningText
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            uiState.unsyncedCount.toString(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Не отправлено",
                            fontSize = 13.sp
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = colors.errorContainer,
                        contentColor = colors.onErrorContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            uiState.criticalCount.toString(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Критических",
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Создание неисправности
            if (userRole != "DISPATCHER") {
                Button(
                    onClick = {
                        if (uiState.currentShift != "Смена не открыта") {
                            onNavigateToCreate()
                        } else {
                            Toast.makeText(
                                context,
                                "Сначала откройте смену!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        stringResource(R.string.btn_new_defect),
                        fontSize = 16.sp
                    )
                }
            }

            // Ручная синхронизация
            if (userRole == "FOREMAN" ||
                userRole == "DISPATCHER"
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.triggerManualSync { message ->
                            Toast.makeText(
                                context,
                                message,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, syncColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = syncColor
                        )
                    } else {
                        Text(
                            "🔄 Синхронизировать сейчас",
                            color = syncColor,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            // Список неисправностей
            OutlinedButton(
                onClick = {
                    navController.navigate("list")
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    "Список неисправностей",
                    color = colors.primary,
                    fontSize = 16.sp
                )
            }

            // Смена осмотра
            OutlinedButton(
                onClick = {
                    navController.navigate("shift")
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    "Смена осмотра",
                    color = colors.primary,
                    fontSize = 16.sp
                )
            }
        }
    }
}