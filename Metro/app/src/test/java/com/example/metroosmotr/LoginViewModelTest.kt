package com.example.metroosmotr.presentation

import com.example.metroosmotr.data.local.UserPreferences
import com.example.metroosmotr.presentation.login.LoginViewModel
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val prefs = mockk<UserPreferences>(relaxed = true)
    private val viewModel = LoginViewModel(prefs)
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `пустые поля дают ошибку`() = runTest {
        viewModel.loginLocally("WORKER", "", "", {})
        advanceUntilIdle()
        assertEquals("Введите логин и пароль", viewModel.error.value)
    }

    @Test
    fun `неверный логин дает ошибку`() = runTest {
        viewModel.loginLocally("WORKER", "unknown", "pass", {})
        advanceUntilIdle()
        assertEquals("Пользователь не найден", viewModel.error.value)
    }

    @Test
    fun `неверная роль дает ошибку`() = runTest {
        // Логин ivanov - это WORKER, а выбрали FOREMAN
        viewModel.loginLocally("FOREMAN", "ivanov", "pass", {})
        advanceUntilIdle()
        assertEquals("У пользователя ivanov нет роли, которую вы выбрали", viewModel.error.value)
    }

    @Test
    fun `успешный вход вызывает колбэк`() = runTest {
        var successCalled = false
        viewModel.loginLocally("WORKER", "ivanov", "pass") { successCalled = true }
        advanceUntilIdle()
        assertEquals(true, successCalled)
        coVerify { prefs.saveToken(any()) }
    }
}