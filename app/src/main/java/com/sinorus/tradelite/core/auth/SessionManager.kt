package com.sinorus.tradelite.core.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed class OfflineLoginCheck {
    data class Success(val session: UserSession) : OfflineLoginCheck()
    data object WrongPassword : OfflineLoginCheck()
    data object NotCached : OfflineLoginCheck()
}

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
    private val chatReadPrefs: SharedPreferences =
        context.getSharedPreferences("tradelite_chat_read_state", Context.MODE_PRIVATE)

    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _cachedOfflineSession = MutableStateFlow(loadLastCachedSession())
    val cachedOfflineSession: StateFlow<UserSession?> = _cachedOfflineSession.asStateFlow()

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

    private fun loadLastCachedSession(): UserSession? {
        val token = prefs.getString(KEY_LAST_ACCESS, null)
            ?: prefs.getString(KEY_ACCESS, null)
            ?: return null
        return UserSession(
            userId = prefs.getLong(KEY_LAST_USER_ID, prefs.getLong(KEY_USER_ID, 1L)),
            login = prefs.getString(KEY_LAST_LOGIN, prefs.getString(KEY_LOGIN, "")) ?: "",
            fullName = prefs.getString(KEY_LAST_FULL_NAME, prefs.getString(KEY_FULL_NAME, "")) ?: "",
            roleCode = prefs.getString(KEY_LAST_ROLE, prefs.getString(KEY_ROLE, "buyer")) ?: "buyer",
            companyId = prefs.getLong(KEY_LAST_COMPANY_ID, prefs.getLong(KEY_COMPANY_ID, 1L)),
            companyName = prefs.getString(KEY_LAST_COMPANY_NAME, prefs.getString(KEY_COMPANY_NAME, "")) ?: "",
            accessToken = token,
            refreshToken = prefs.getString(KEY_LAST_REFRESH, prefs.getString(KEY_REFRESH, "")) ?: ""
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
            .putLong(KEY_LAST_USER_ID, session.userId)
            .putString(KEY_LAST_LOGIN, session.login)
            .putString(KEY_LAST_FULL_NAME, session.fullName)
            .putString(KEY_LAST_ROLE, session.roleCode)
            .putLong(KEY_LAST_COMPANY_ID, session.companyId)
            .putString(KEY_LAST_COMPANY_NAME, session.companyName)
            .putString(KEY_LAST_ACCESS, session.accessToken)
            .putString(KEY_LAST_REFRESH, session.refreshToken)
            .apply()
        _session.value = session
        _cachedOfflineSession.value = session
    }

    private fun hashWithSalt(salt: String, secret: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$secret".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun saveOfflinePasswordHash(login: String, password: String) {
        val cleanLogin = login.trim().lowercase()
        if (cleanLogin.isEmpty() || password.isEmpty()) return
        val salt = UUID.randomUUID().toString()
        val hash = hashWithSalt(salt, password)
        prefs.edit()
            .putString(KEY_OFFLINE_LOGIN, cleanLogin)
            .putString(KEY_OFFLINE_PWD_SALT, salt)
            .putString(KEY_OFFLINE_PWD_HASH, hash)
            .apply()
    }

    fun tryOfflinePasswordLogin(login: String, password: String): OfflineLoginCheck {
        val cached = loadLastCachedSession() ?: return OfflineLoginCheck.NotCached
        val input = login.trim().lowercase()
        val savedLogin = prefs.getString(KEY_OFFLINE_LOGIN, "")?.trim()?.lowercase().orEmpty()
        val matchesLogin = input.isNotEmpty() && (
            input == savedLogin || input == cached.login.trim().lowercase()
            )
        if (!matchesLogin) return OfflineLoginCheck.NotCached
        val salt = prefs.getString(KEY_OFFLINE_PWD_SALT, null) ?: return OfflineLoginCheck.NotCached
        val savedHash = prefs.getString(KEY_OFFLINE_PWD_HASH, null) ?: return OfflineLoginCheck.NotCached
        if (hashWithSalt(salt, password) != savedHash) return OfflineLoginCheck.WrongPassword
        saveSession(cached)
        return OfflineLoginCheck.Success(cached)
    }

    fun restoreCachedSessionOffline(): UserSession? {
        val cached = _session.value ?: loadLastCachedSession() ?: return null
        saveSession(cached)
        return cached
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

    fun getChatReadWatermarks(userId: Long): Map<Long, Long> = runCatching {
        if (userId <= 0L) return@runCatching emptyMap()
        val prefix = "u_${userId}_t_"
        val result = mutableMapOf<Long, Long>()
        chatReadPrefs.all.forEach { (key, value) ->
            if (key.startsWith(prefix) && value is Number) {
                val threadId = key.removePrefix(prefix).toLongOrNull()
                if (threadId != null && value.toLong() > 0L) {
                    result[threadId] = value.toLong()
                }
            }
        }
        result
    }.getOrElse { emptyMap() }

    fun markThreadRead(userId: Long, threadId: Long, lastMessageId: Long): Map<Long, Long> = runCatching {
        val current = getChatReadWatermarks(userId)
        if (userId <= 0L || threadId <= 0L || lastMessageId <= 0L) return@runCatching current
        val existing = current[threadId] ?: 0L
        if (lastMessageId <= existing) return@runCatching current
        chatReadPrefs.edit()
            .putLong("u_${userId}_t_${threadId}", lastMessageId)
            .apply()
        current + (threadId to lastMessageId)
    }.getOrElse { emptyMap() }

    fun markAllThreadsRead(userId: Long, threadMaxIds: Map<Long, Long>): Map<Long, Long> = runCatching {
        val current = getChatReadWatermarks(userId)
        if (userId <= 0L || threadMaxIds.isEmpty()) return@runCatching current
        val updated = current.toMutableMap()
        val editor = chatReadPrefs.edit()
        var changed = false
        threadMaxIds.forEach { (threadId, maxId) ->
            if (threadId > 0L && maxId > 0L) {
                val existing = updated[threadId] ?: 0L
                if (maxId > existing) {
                    editor.putLong("u_${userId}_t_${threadId}", maxId)
                    updated[threadId] = maxId
                    changed = true
                }
            }
        }
        if (changed) editor.apply()
        updated
    }.getOrElse { emptyMap() }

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
        private const val KEY_LAST_ACCESS = "last_jwt_access"
        private const val KEY_LAST_REFRESH = "last_jwt_refresh"
        private const val KEY_LAST_USER_ID = "last_user_id"
        private const val KEY_LAST_LOGIN = "last_user_login"
        private const val KEY_LAST_FULL_NAME = "last_user_full_name"
        private const val KEY_LAST_ROLE = "last_user_role"
        private const val KEY_LAST_COMPANY_ID = "last_company_id"
        private const val KEY_LAST_COMPANY_NAME = "last_company_name"
        private const val KEY_OFFLINE_LOGIN = "offline_login_id"
        private const val KEY_OFFLINE_PWD_SALT = "offline_pwd_salt"
        private const val KEY_OFFLINE_PWD_HASH = "offline_pwd_hash"
    }
}
