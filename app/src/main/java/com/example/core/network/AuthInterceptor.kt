package com.example.core.network

import com.example.core.auth.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val skipAuthExpiry = original.header("X-Skip-Auth-Expiry") == "true"

        val isPublicEndpoint = path.endsWith("/auth/login") ||
            path.endsWith("/student/auth/login") ||
            path.endsWith("/auth/forgot-password") ||
            (!path.contains("/admin/") && path.endsWith("/student/applications")) ||
            path.endsWith("/health") ||
            path.endsWith("/calendar/ethiopian")
        val token = sessionManager.currentToken()

        val builder = original.newBuilder()
            .removeHeader("X-Skip-Auth-Expiry")
            .header("Accept", "application/json")
        if (!isPublicEndpoint && !token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        val request = builder.build()

        val response = chain.proceed(request)
        if (!isPublicEndpoint &&
            !skipAuthExpiry &&
            response.code == 401 &&
            !token.isNullOrBlank() &&
            token == sessionManager.currentToken()
        ) {
            sessionManager.onTokenExpired()
        }
        return response
    }
}
