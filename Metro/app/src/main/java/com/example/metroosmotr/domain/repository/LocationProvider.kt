package com.example.metroosmotr.domain.repository
/**
 * Интерфейс для получения данных о текущем местоположении.
 */
interface LocationProvider {
    suspend fun getCurrentLocation(): Pair<Double, Double>?
}