package com.example.metroosmotr.presentation

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.domain.repository.AuthRepository
import com.example.metroosmotr.domain.usecase.LoginUseCase
import com.example.metroosmotr.presentation.login.LoginViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var prefs: UserPreferences
    private lateinit var authRepository: AuthRepository
    private lateinit var loginUseCase: LoginUseCase
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        prefs = mockk(relaxed = true)
        authRepository = mockk(relaxed = true)

        loginUseCase = LoginUseCase(authRepository)

        every { prefs.userRole } returns flowOf("WORKER")
        every { prefs.refreshToken } returns flowOf("test_refresh_token")
        every { prefs.userId } returns flowOf("test_user_id")

        viewModel = LoginViewModel(
            prefs = prefs,
            loginUseCase = loginUseCase,
            authRepository = authRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun httpError(code: Int): HttpException {
        return HttpException(
            Response.error<Unit>(
                code,
                "{}".toResponseBody()
            )
        )
    }

    // 1. Проверка пустых полей

    @Test
    fun `пустые поля дают ошибку`() = runTest {
        var successCalled = false

        viewModel.login("WORKER", "", "") {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Введите логин и пароль",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 0) {
            authRepository.login(any(), any())
        }
    }

    // 2. Проверка неправильного логина или пароля

    @Test
    fun `неверные данные дают ошибку`() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } throws httpError(401)

        var successCalled = false

        viewModel.login("WORKER", "unknown", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Неверный логин или пароль",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
    }

    // 3. Проверка несовпадения ролей

    @Test
    fun `неверная роль дает ошибку`() = runTest {
        every {
            prefs.userRole
        } returns flowOf("WORKER")

        var successCalled = false

        viewModel.login("FOREMAN", "ivanov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "У пользователя нет выбранной роли или она выбрана неправильно",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 1) {
            authRepository.logout()
        }
    }

    // 4. Успешный вход монтера

    @Test
    fun `успешный вход монтера вызывает колбэк`() = runTest {
        every {
            prefs.userRole
        } returns flowOf("WORKER")

        var successCalled = false

        viewModel.login("WORKER", "ivanov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertTrue(successCalled)
        assertNull(viewModel.error.value)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 1) {
            authRepository.login("ivanov", "pass")
        }
    }

    // 5. Успешный вход бригадира

    @Test
    fun `успешный вход бригадира`() = runTest {
        every {
            prefs.userRole
        } returns flowOf("FOREMAN")

        var successCalled = false

        viewModel.login("FOREMAN", "petrov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertTrue(successCalled)
        assertNull(viewModel.error.value)
        assertFalse(viewModel.isLoading.value)
    }

    // 6. Успешный вход диспетчера

    @Test
    fun `успешный вход диспетчера`() = runTest {
        every {
            prefs.userRole
        } returns flowOf("DISPATCHER")

        var successCalled = false

        viewModel.login("DISPATCHER", "sidorov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertTrue(successCalled)
        assertNull(viewModel.error.value)
        assertFalse(viewModel.isLoading.value)
    }

    // 7. Отсутствие подключения к серверу

    @Test
    fun `отсутствие интернета дает ошибку`() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } throws IOException()

        var successCalled = false

        viewModel.login("WORKER", "ivanov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Нет подключения к серверу",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
    }

    // 8. Превышение времени ожидания

    @Test
    fun `таймаут сервера дает ошибку`() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } throws SocketTimeoutException()

        var successCalled = false

        viewModel.login("WORKER", "ivanov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Сервер долго не отвечает. Повторите попытку",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
    }

    // 9. Ошибка сервера

    @Test
    fun `ошибка сервера 500`() = runTest {
        coEvery {
            authRepository.login(any(), any())
        } throws httpError(500)

        var successCalled = false

        viewModel.login("WORKER", "ivanov", "pass") {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Ошибка сервера. Попробуйте позже",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
    }

    // 10. Успешный вход по биометрии

    @Test
    fun `биометрия обновляет серверную сессию`() = runTest {
        var successCalled = false

        viewModel.loginWithBiometrics {
            successCalled = true
        }

        advanceUntilIdle()

        assertTrue(successCalled)
        assertNull(viewModel.error.value)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 1) {
            authRepository.refreshSession()
        }
    }

    // 11. Биометрия без сохраненной сессии

    @Test
    fun `биометрия без сессии дает ошибку`() = runTest {
        every {
            prefs.refreshToken
        } returns flowOf(null)

        every {
            prefs.userId
        } returns flowOf(null)

        var successCalled = false

        viewModel.loginWithBiometrics {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Сначала войдите по логину и паролю",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 0) {
            authRepository.refreshSession()
        }
    }

    // 12. Истекшая серверная сессия

    @Test
    fun `истекшая сессия требует повторного входа`() = runTest {
        coEvery {
            authRepository.refreshSession()
        } throws httpError(401)

        var successCalled = false

        viewModel.loginWithBiometrics {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Сессия истекла. Войдите по логину и паролю",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 1) {
            authRepository.logout()
        }
    }

    // 13. Биометрия без интернета

    @Test
    fun `биометрия без интернета дает ошибку`() = runTest {
        coEvery {
            authRepository.refreshSession()
        } throws IOException()

        var successCalled = false

        viewModel.loginWithBiometrics {
            successCalled = true
        }

        advanceUntilIdle()

        assertEquals(
            "Нет подключения к серверу",
            viewModel.error.value
        )

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)

        coVerify(exactly = 0) {
            authRepository.logout()
        }
    }
}