package com.sinorus.tradelite.core.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class UserSession(
    val userId: Long,
    val login: String,
    val fullName: String,
    val roleCode: String,
    val companyId: Long,
    val companyName: String,
    val accessToken: String,
    val refreshToken: String
)

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = createSecurePrefs(context)

    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _baseUrl = MutableStateFlow(
        prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
    )
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    private fun createSecurePrefs(context: Context): SharedPreferences =
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "tradelite_secure_session",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Throwable) {
            context.getSharedPreferences("tradelite_session_fallback", Context.MODE_PRIVATE)
        }

    private fun loadSession(): UserSession? {
        val token = prefs.getString(KEY_ACCESS, null) ?: return null
        return UserSession(
            userId = prefs.getLong(KEY_USER_ID, 1L),
            login = prefs.getString(KEY_LOGIN, "") ?: "",
            fullName = prefs.getString(KEY_FULL_NAME, "") ?: "",
            roleCode = prefs.getString(KEY_ROLE, "buyer") ?: "buyer",
            companyId = prefs.getLong(KEY_COMPANY_ID, 1L),
            companyName = prefs.getString(KEY_COMPANY_NAME, "") ?: "",
            accessToken = token,
            refreshToken = prefs.getString(KEY_REFRESH, "") ?: ""
        )
    }

    fun saveSession(session: UserSession) {
        prefs.edit()
            .putLong(KEY_USER_ID, session.userId)
            .putString(KEY_LOGIN, session.login)
            .putString(KEY_FULL_NAME, session.fullName)
            .putString(KEY_ROLE, session.roleCode)
            .putLong(KEY_COMPANY_ID, session.companyId)
            .putString(KEY_COMPANY_NAME, session.companyName)
            .putString(KEY_ACCESS, session.accessToken)
            .putString(KEY_REFRESH, session.refreshToken)
            .apply()
        _session.value = session
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_USER_ID)
            .remove(KEY_LOGIN)
            .remove(KEY_FULL_NAME)
            .remove(KEY_ROLE)
            .remove(KEY_COMPANY_ID)
            .remove(KEY_COMPANY_NAME)
            .apply()
        _session.value = null
    }

    fun setBaseUrl(rawUrl: String) {
        val trimmed = rawUrl.trim().let { u ->
            val withScheme = if (u.startsWith("http://") || u.startsWith("https://")) u else "http://$u"
            if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
        prefs.edit().putString(KEY_BASE_URL, trimmed).apply()
        _baseUrl.value = trimmed
    }

    fun getAccessToken(): String? = _session.value?.accessToken
    fun getBaseUrl(): String = _baseUrl.value

    companion object {
        // Default to deployed Google Cloud Run backend (users can still override to LAN/emulator IP on login screen)
        private const val CLOUD_RUN_HOST = "sinorus-tradelite-web-849136206213.europe-west1.run.app"
        const val DEFAULT_BASE_URL = "https://" + CLOUD_RUN_HOST + "/"
        private const val KEY_BASE_URL = "server_base_url"
        private const val KEY_ACCESS = "jwt_access"
        private const val KEY_REFRESH = "jwt_refresh"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_LOGIN = "user_login"
        private const val KEY_FULL_NAME = "user_full_name"
        private const val KEY_ROLE = "user_role"
        private const val KEY_COMPANY_ID = "company_id"
        private const val KEY_COMPANY_NAME = "company_name"
    }
}
