package com.example.metroosmotr.presentation.login

import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import com.example.metroosmotr.R
/**
 * Экран входа в приложение.
 * Позволяет войти с помощью логина/пароля или биометрии (отпечаток пальца).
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

    // Логика биометрии
    fun showBiometricPrompt() {
        val biometricManager = BiometricManager.from(context)
        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS) {
            val executor = ContextCompat.getMainExecutor(context)

            // Приводим контекст к FragmentActivity (это обязательно для биометрии)
            val activity = context as? FragmentActivity
            if (activity == null) {
                Toast.makeText(context, "Ошибка: Activity не является FragmentActivity", Toast.LENGTH_SHORT).show()
                return
            }

            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        viewModel.loginWithBiometrics(selectedRole) { onLoginSuccess() }
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        Toast.makeText(context, "Ошибка: $errString", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Вход в МетроОсмотр")
                .setSubtitle("Приложите палец к сканеру")
                .setNegativeButtonText("Отмена")
                .build()
            prompt.authenticate(promptInfo)
        } else {
            Toast.makeText(context, "Биометрия недоступна на устройстве", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF6F7F9)).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher), // <-- Твоя иконка
            contentDescription = "Логотип",
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text("МетроОсмотр", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Text("Вход для работников метрополитена", color = Color.Gray)
        Spacer(modifier = Modifier.height(32.dp))

        // Поля ввода
        OutlinedTextField(
            value = login,
            onValueChange = { login = it },
            label = { Text("Логин") },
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
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black
            )
        )

        // Отображение ошибки
        if (error != null) {
            Text(
                text = error!!,
                color = Color(0xFFC62828),
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Выбор роли
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(
                value = when(selectedRole) { "WORKER" -> "Монтёр"; "FOREMAN" -> "Бригадир"; else -> "Диспетчер" },
                onValueChange = {},
                readOnly = true,
                label = { Text("Роль") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                )
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                listOf("WORKER", "FOREMAN", "DISPATCHER").forEach { role ->
                    DropdownMenuItem(
                        text = { Text(when(role) { "WORKER" -> "Монтёр"; "FOREMAN" -> "Бригадир"; else -> "Диспетчер" }) },
                        onClick = { selectedRole = role; expanded = false }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                viewModel.loginLocally(selectedRole, login, password) { onLoginSuccess() }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B4F9C), contentColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) { Text("Войти", fontSize = 16.sp) }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showBiometricPrompt() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF1B4F9C)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1B4F9C))
        ) { Text("👆 Войти по биометрии", fontSize = 16.sp) }
    }
}