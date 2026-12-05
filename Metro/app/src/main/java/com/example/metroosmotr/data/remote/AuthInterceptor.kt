package com.example.metroosmotr.data.remote

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenProvider: () -> String?
) : Interceptor {

    override fun intercept(
        chain: Interceptor.Chain
    ): Response {

        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        val isAuthRequest =
            path.endsWith("/auth/login") ||
                    path.endsWith("/auth/refresh")

        if (isAuthRequest) {
            return chain.proceed(originalRequest)
        }

        val token = tokenProvider()

        val newRequest = if (!token.isNullOrBlank()) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            originalRequest
        }

        return chain.proceed(newRequest)
    }
}