package com.sinorus.tradelite.core.network

import com.sinorus.tradelite.core.LocaleHelper
import com.sinorus.tradelite.core.auth.SessionManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthAndHostInterceptor @Inject constructor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()

        // Dynamically rewrite scheme/host/port to user-configured Django server URL
        val targetBase = sessionManager.getBaseUrl().toHttpUrlOrNull()
        if (targetBase != null) {
            val newUrl = original.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            builder.url(newUrl)
        }

        // Send current app language so Django LocaleMiddleware returns localized messages
        val appLang = LocaleHelper.currentLang.value.lowercase()
        val acceptLang = when {
            appLang.startsWith("zh") -> "zh-hans,zh;q=0.9"
            appLang.startsWith("en") -> "en"
            else -> "ru"
        }
        if (original.header("Accept-Language") == null) {
            builder.header("Accept-Language", acceptLang)
        }

        // Attach JWT Bearer token for protected endpoints (skip login / OTP / token / health)
        val path = original.url.encodedPath
        val isPublic = path.contains("/auth/login") ||
            path.contains("/auth/otp") ||
            path.contains("/auth/token") ||
            path.endsWith("/health/")
        val token = sessionManager.getAccessToken()
        if (!isPublic && !token.isNullOrBlank() && original.header("Authorization") == null) {
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}
