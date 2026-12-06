package com.example.metroosmotr.presentation.navigation

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.metroosmotr.presentation.create.CreateScreen
import com.example.metroosmotr.presentation.defect.DefectScreen
import com.example.metroosmotr.presentation.home.HomeScreen
import com.example.metroosmotr.presentation.list.ListScreen
import com.example.metroosmotr.presentation.login.LoginScreen
import com.example.metroosmotr.presentation.shift.ShiftScreen

/**
 * Главный компонент навигации.
 * Определяет все маршруты и переходы между экранами приложения.
 * Передаёт состояние темы на главный экран.
 */
@Composable
fun AppNavHost(
    windowSizeClass: WindowSizeClass? = null,
    darkTheme: Boolean = false,
    onThemeChange: (Boolean) -> Unit = {}
) {
    val navController = rememberNavController()

    val currentDarkTheme by rememberUpdatedState(darkTheme)
    val currentOnThemeChange by rememberUpdatedState(onThemeChange)

    NavHost(
        navController = navController,
        startDestination = Screen.Login.route
    ) {

        // Экран авторизации
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // Главный экран
        composable(Screen.Home.route) {
            HomeScreen(
                navController = navController,
                onNavigateToCreate = {
                    navController.navigate(Screen.Create.route)
                },
                darkTheme = currentDarkTheme,
                onThemeChange = currentOnThemeChange
            )
        }

        // Список неисправностей
        composable(Screen.List.route) {
            ListScreen(
                navController = navController,
                onNavigateToDefect = { id ->
                    navController.navigate("defect/$id")
                }
            )
        }

        // Создание новой неисправности
        composable(Screen.Create.route) {
            CreateScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Карточка неисправности
        composable(
            route = "defect/{defectId}",
            arguments = listOf(
                navArgument("defectId") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            val id = backStackEntry.arguments
                ?.getString("defectId") ?: ""

            DefectScreen(
                defectId = id,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Экран управления сменой
        composable(Screen.Shift.route) {
            ShiftScreen(
                navController = navController,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}