package com.example.metroosmotr.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val login: String,
    val password: String
)

@Serializable
data class TokenPairDto(
    val accessToken: String,
    val refreshToken: String
)