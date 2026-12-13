package com.example.metroosmotr.presentation
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.metroosmotr.presentation.login.LoginScreen
import com.example.metroosmotr.presentation.login.LoginViewModel
import com.example.metroosmotr.presentation.ui.theme.MetroOsmotrTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Инструментальные UI-тесты экрана авторизации
 * приложения «МетроОсмотр».
 *
 * Проверяют отображение элементов интерфейса,
 * ввод данных, выбор роли пользователя,
 * отображение ошибок и состояние загрузки.
 *
 * Для изоляции пользовательского интерфейса
 * используется имитация LoginViewModel.
 *
 * Запросы к реальному серверу не выполняются.
 */
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: LoginViewModel

    private lateinit var errorState: MutableStateFlow<String?>
    private lateinit var loadingState: MutableStateFlow<Boolean>

    /**
     * Подготавливает состояние ViewModel
     * перед выполнением каждого теста.
     */
    @Before
    fun setup() {

        errorState = MutableStateFlow(null)
        loadingState = MutableStateFlow(false)

        viewModel = mockk(relaxed = true)

        every { viewModel.error } returns errorState
        every { viewModel.isLoading } returns loadingState
    }

    /**
     * Отображает экран авторизации
     * с тестовой ViewModel и темой приложения.
     */
    private fun launchScreen() {

        composeTestRule.setContent {

            MetroOsmotrTheme(darkTheme = false) {

                LoginScreen(
                    onLoginSuccess = {},
                    viewModel = viewModel
                )
            }
        }
    }

    /**
     * 1. Проверка отображения основных
     * элементов экрана авторизации.
     */
    @Test
    fun loginScreenDisplaysMainElements() {

        launchScreen()

        composeTestRule
            .onNodeWithText("МетроОсмотр")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText(
                "Вход для работников метрополитена"
            )
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithContentDescription("Логотип")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Логин")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Пароль")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Роль")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Войти")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText(
                "Войти по биометрии",
                substring = true
            )
            .assertIsDisplayed()
    }

    /**
     * 2. Проверка возможности ввода логина.
     */
    @Test
    fun loginFieldAcceptsText() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Логин")
            .performTextInput("ivanov")

        composeTestRule
            .onNodeWithText("ivanov")
            .assertIsDisplayed()
    }

    /**
     * 3. Проверка ввода и маскирования пароля.
     *
     * Проверяет возможность ввода пароля,
     * наличие визуального маскирования
     * и специального семантического признака
     * защищённого поля ввода.
     */
    @Test
    fun passwordFieldMasksInput() {

        launchScreen()

        val password = "test123"

        // Вводим пароль.
        composeTestRule
            .onNodeWithText("Пароль")
            .performTextInput(password)

        // Проверяем наличие замаскированного текста.
        composeTestRule
            .onNodeWithText("•".repeat(password.length))
            .assertIsDisplayed()

        // Проверяем, что поле имеет признак пароля.
        composeTestRule
            .onNodeWithText("Пароль")
            .assert(
                SemanticsMatcher.keyIsDefined(
                    androidx.compose.ui.semantics.SemanticsProperties.Password
                )
            )
    }

    /**
     * 4. Проверка роли пользователя,
     * выбранной по умолчанию.
     */
    @Test
    fun defaultRoleIsWorker() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Монтёр")
            .assertIsDisplayed()
    }

    /**
     * 5. Проверка выбора роли бригадира.
     */
    @Test
    fun userCanSelectForemanRole() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Монтёр")
            .performClick()

        composeTestRule
            .onNodeWithText("Бригадир")
            .assertIsDisplayed()
            .performClick()

        composeTestRule
            .onNodeWithText("Бригадир")
            .assertIsDisplayed()
    }

    /**
     * 6. Проверка выбора роли диспетчера.
     */
    @Test
    fun userCanSelectDispatcherRole() {

        launchScreen()

        composeTestRule
            .onNodeWithText("Монтёр")
            .performClick()

        composeTestRule
            .onNodeWithText("Диспетчер")
            .assertIsDisplayed()
            .performClick()

        composeTestRule
            .onNodeWithText("Диспетчер")
            .assertIsDisplayed()
    }

    /**
     * 7. Проверка отображения сообщения
     * об ошибке авторизации.
     */
    @Test
    fun authorizationErrorIsDisplayed() {

        launchScreen()

        composeTestRule.runOnIdle {

            errorState.value =
                "Неверный логин или пароль"
        }

        composeTestRule
            .onNodeWithText(
                "Неверный логин или пароль"
            )
            .assertIsDisplayed()
    }

    /**
     * 8. Проверка состояния загрузки.
     *
     * Во время авторизации поля ввода
     * и кнопки должны быть недоступны.
     */
    @Test
    fun loadingStateDisablesControls() {

        loadingState.value = true

        launchScreen()

        composeTestRule
            .onNodeWithText("Вход...")
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Логин")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Пароль")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Роль")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText(
                "Войти по биометрии",
                substring = true
            )
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Войти")
            .assertDoesNotExist()
    }
}