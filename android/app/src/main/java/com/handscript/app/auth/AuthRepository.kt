package com.handscript.app.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.handscript.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore by preferencesDataStore("handscript_auth")

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long,
)

data class AuthUser(
    val id: String,
    val email: String,
    val displayName: String? = null,
)

sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult
    data class Error(val message: String) : AuthResult
}

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val httpClient: OkHttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val sessionKey = stringPreferencesKey("session_json")

    private val _session = MutableStateFlow<AuthSession?>(null)
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun isConfigured(): Boolean =
        BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    fun currentSession(): AuthSession? = _session.value

    suspend fun restoreSession() = withContext(Dispatchers.IO) {
        val raw = context.authDataStore.data.first()[sessionKey]
        if (raw.isNullOrBlank()) {
            _session.value = null
            return@withContext
        }
        val stored = runCatching { json.decodeFromString<AuthSession>(raw) }.getOrNull()
        _session.value = stored
        if (stored != null && stored.expiresAtEpochSec < (System.currentTimeMillis() / 1000) + 30) {
            refresh(stored.refreshToken)
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult {
        if (!isConfigured()) {
            return AuthResult.Error("Supabase not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY.")
        }
        if (email.isBlank() || password.length < 6) {
            return AuthResult.Error("Enter a valid email and password (min 6 characters).")
        }
        return passwordGrant(email.trim(), password)
    }

    suspend fun register(email: String, password: String, displayName: String): AuthResult {
        if (!isConfigured()) {
            return AuthResult.Error("Supabase not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY.")
        }
        if (email.isBlank() || password.length < 6) {
            return AuthResult.Error("Enter a valid email and password (min 6 characters).")
        }
        return withContext(Dispatchers.IO) {
            val payload = json.encodeToString(
                SignUpBody(
                    email = email.trim(),
                    password = password,
                    data = mapOf("display_name" to displayName),
                )
            )
            val request = authRequest("signup").post(
                payload.toRequestBody("application/json".toMediaType())
            ).build()
            executeAuth(request)
        }
    }

    suspend fun requestPasswordReset(email: String): AuthResult {
        if (!isConfigured()) {
            return AuthResult.Error("Supabase not configured.")
        }
        if (email.isBlank()) return AuthResult.Error("Email required")
        return withContext(Dispatchers.IO) {
            val payload = json.encodeToString(RecoverBody(email = email.trim()))
            val request = authRequest("recover").post(
                payload.toRequestBody("application/json".toMediaType())
            ).build()
            try {
                httpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val message = "Check your inbox for reset instructions."
                        _statusMessage.value = message
                        // No session is created for recover; surface as Error message for UI status.
                        AuthResult.Error(message)
                    } else {
                        AuthResult.Error("Reset request failed (${resp.code})")
                    }
                }
            } catch (ex: Exception) {
                AuthResult.Error(ex.message ?: "Network error")
            }
        }
    }

    suspend fun signOut() {
        _session.value = null
        context.authDataStore.edit { it.remove(sessionKey) }
        _statusMessage.value = "Signed out"
    }

    /**
     * Soft local account wipe when backend credentials are absent.
     * With Supabase configured, also attempts user deletion via Edge Function later.
     */
    suspend fun deleteLocalAccountData() {
        signOut()
        _statusMessage.value = "Local session cleared. Cloud account deletion requires backend config."
    }

    private suspend fun refresh(refreshToken: String): AuthResult = withContext(Dispatchers.IO) {
        val payload = json.encodeToString(
            RefreshBody(refreshToken = refreshToken)
        )
        val request = authRequest("token?grant_type=refresh_token").post(
            payload.toRequestBody("application/json".toMediaType())
        ).build()
        executeAuth(request)
    }

    private suspend fun passwordGrant(email: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val payload = json.encodeToString(PasswordBody(email = email, password = password))
            val request = authRequest("token?grant_type=password").post(
                payload.toRequestBody("application/json".toMediaType())
            ).build()
            executeAuth(request)
        }

    private fun authRequest(path: String): Request.Builder {
        val base = BuildConfig.SUPABASE_URL.trimEnd('/')
        return Request.Builder()
            .url("$base/auth/v1/$path")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer ${BuildConfig.SUPABASE_ANON_KEY}")
    }

    private suspend fun executeAuth(request: Request): AuthResult {
        return try {
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        json.decodeFromString<AuthError>(raw).msg
                            ?: json.decodeFromString<AuthError>(raw).errorDescription
                    }.getOrNull() ?: "Auth failed (${resp.code})"
                    return AuthResult.Error(msg)
                }
                val token = json.decodeFromString<TokenResponse>(raw)
                val session = AuthSession(
                    accessToken = token.accessToken,
                    refreshToken = token.refreshToken,
                    userId = token.user?.id ?: "",
                    email = token.user?.email.orEmpty(),
                    expiresAtEpochSec = (System.currentTimeMillis() / 1000) + token.expiresIn,
                )
                persist(session)
                AuthResult.Success(session)
            }
        } catch (ex: Exception) {
            AuthResult.Error(ex.message ?: "Network error")
        }
    }

    private suspend fun persist(session: AuthSession) {
        _session.value = session
        context.authDataStore.edit {
            it[sessionKey] = json.encodeToString(session)
        }
        _statusMessage.value = "Signed in as ${session.email}"
    }

    @Serializable
    private data class PasswordBody(val email: String, val password: String)

    @Serializable
    private data class SignUpBody(
        val email: String,
        val password: String,
        val data: Map<String, String> = emptyMap(),
    )

    @Serializable
    private data class RecoverBody(val email: String)

    @Serializable
    private data class RefreshBody(
        @SerialName("refresh_token") val refreshToken: String,
    )

    @Serializable
    private data class TokenResponse(
        @SerialName("access_token") val accessToken: String,
        @SerialName("refresh_token") val refreshToken: String,
        @SerialName("expires_in") val expiresIn: Long = 3600,
        val user: TokenUser? = null,
    )

    @Serializable
    private data class TokenUser(
        val id: String,
        val email: String? = null,
    )

    @Serializable
    private data class AuthError(
        val msg: String? = null,
        val error: String? = null,
        @SerialName("error_description") val errorDescription: String? = null,
    )
}
