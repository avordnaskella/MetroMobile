package com.example.metroosmotr.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val login: String,
    val password: String
)

@Serializable
data class RefreshRequestDto(
    val refreshToken: String
)

@Serializable
data class UserDto(
    val id: String,
    val login: String,
    val lastName: String,
    val firstName: String,
    val middleName: String? = null,
    val role: String
)

@Serializable
data class TokenPairDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Int = 900,
    val user: UserDto? = null
)