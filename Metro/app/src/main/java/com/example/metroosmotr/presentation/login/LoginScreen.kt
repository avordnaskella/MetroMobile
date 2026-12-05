package com.example.metroosmotr.presentation.login

import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.metroosmotr.R

/**
 * Экран входа в приложение.
 * Позволяет авторизоваться через сервер
 * с помощью логина и пароля или восстановить
 * сохранённую сессию через биометрию.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("WORKER") }
    var expanded by remember { mutableStateOf(false) }

    val error by viewModel.error.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Логика биометрической авторизации
    fun showBiometricPrompt() {
        val biometricManager = BiometricManager.from(context)

        val authenticators =
            BiometricManager.Authenticators.BIOMETRIC_STRONG

        if (
            biometricManager.canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS
        ) {
            val executor = ContextCompat.getMainExecutor(context)

            val activity = context as? FragmentActivity

            if (activity == null) {
                Toast.makeText(
                    context,
                    "Ошибка: Activity не является FragmentActivity",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {

                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        viewModel.loginWithBiometrics {
                            onLoginSuccess()
                        }
                    }

                    override fun onAuthenticationError(
                        errorCode: Int,
                        errString: CharSequence
                    ) {
                        if (
                            errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                            errorCode != BiometricPrompt.ERROR_CANCELED
                        ) {
                            Toast.makeText(
                                context,
                                "Ошибка: $errString",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )

            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Вход в МетроОсмотр")
                .setSubtitle("Приложите палец к сканеру")
                .setAllowedAuthenticators(authenticators)
                .setNegativeButtonText("Отмена")
                .build()

            prompt.authenticate(promptInfo)

        } else {
            Toast.makeText(
                context,
                "Биометрия недоступна на устройстве",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F7F9))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Логотип
        Image(
            painter = painterResource(id = R.drawable.ic_launcher),
            contentDescription = "Логотип",
            modifier = Modifier.size(80.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "МетроОсмотр",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Text(
            text = "Вход для работников метрополитена",
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Поле ввода логина
        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Логин") },
            enabled = !isLoading,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Поле ввода пароля
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            enabled = !isLoading,
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black
            )
        )

        // Отображение ошибки авторизации
        error?.let { errorMessage ->
            Text(
                text = errorMessage,
                color = Color(0xFFC62828),
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Выбор роли пользователя
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = {
                if (!isLoading) {
                    expanded = !expanded
                }
            }
        ) {
            OutlinedTextField(
                value = when (selectedRole) {
                    "WORKER" -> "Монтёр"
                    "FOREMAN" -> "Бригадир"
                    else -> "Диспетчер"
                },
                onValueChange = {},
                readOnly = true,
                enabled = !isLoading,
                label = { Text("Роль") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(
                        expanded = expanded
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(
                        ExposedDropdownMenuAnchorType.PrimaryNotEditable
                    ),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                )
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                listOf(
                    "WORKER",
                    "FOREMAN",
                    "DISPATCHER"
                ).forEach { role ->

                    DropdownMenuItem(
                        text = {
                            Text(
                                when (role) {
                                    "WORKER" -> "Монтёр"
                                    "FOREMAN" -> "Бригадир"
                                    else -> "Диспетчер"
                                }
                            )
                        },
                        onClick = {
                            selectedRole = role
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Кнопка настоящей серверной авторизации
        Button(
            onClick = {
                viewModel.login(
                    selectedRole,
                    login,
                    password
                ) {
                    onLoginSuccess()
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1B4F9C),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Вход...",
                    fontSize = 16.sp
                )
            } else {
                Text(
                    text = "Войти",
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Кнопка входа по отпечатку пальца
        OutlinedButton(
            onClick = { showBiometricPrompt() },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                2.dp,
                Color(0xFF1B4F9C)
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color(0xFF1B4F9C)
            )
        ) {
            Text(
                text = "👆 Войти по биометрии",
                fontSize = 16.sp
            )
        }
    }
}