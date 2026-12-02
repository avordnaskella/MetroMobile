package com.example.metroosmotr.domain.repository
/**
 * Интерфейс для проверки доступности сети.
 */
interface NetworkChecker {
    fun isNetworkAvailable(): Boolean
}