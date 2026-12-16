package com.handscript.app.auth

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.handscript.app.BuildConfig
import com.handscript.app.presentation.studio.tr
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore by preferencesDataStore("handscript_auth")

@Serializable
class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long,
    val recovery: Boolean = false,
)

sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult
    data class Error(val message: String) : AuthResult
    data class Notice(val message: String) : AuthResult
}

private class Rejected(val status: Int) : Exception()
private fun JsonObject.field(key: String) = get(key)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_PADDING or Base64.NO_WRAP or Base64.URL_SAFE)

@Singleton
class AuthRepository internal constructor(
    private val context: Context, client: OkHttpClient, private val origin: String,
    private val publicKey: String, alias: String, private val now: () -> Long
) {
    @Inject constructor(@ApplicationContext context: Context, client: OkHttpClient) :
        this(context, client, BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY,
            "handwriting.auth.v2", { System.currentTimeMillis() / 1000 })

    private val http = client.newBuilder().callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
    private val vault = SessionVault(context, origin, alias)
    private val lock = Mutex()
    private val current = MutableStateFlow<AuthSession?>(null)
    val session = current.asStateFlow()
    private val callback = context.packageName + ".auth://callback/"
    private val badLink get() = AuthResult.Error(tr("Link ungültig oder abgelaufen. Auf diesem Gerät einen neuen Link anfordern.",
        "Invalid or expired link. Request another link on this device."))
    private val expired get() = AuthResult.Error(tr("Sitzung abgelaufen. Bitte erneut anmelden.", "Session expired. Sign in again."))

    fun isConfigured() = origin.startsWith("https://") && publicKey.isNotBlank()
    fun currentSession() = current.value?.takeIf { it.expiresAtEpochSec > now() && !it.recovery }
    fun accepts(uri: Uri) = uri.isHierarchical && uri.scheme == context.packageName + ".auth" &&
        uri.encodedAuthority == "callback" && uri.encodedPath in listOf("/confirm", "/reset")

    private fun save(value: AuthSession? = null, pending: PendingLink? = null) {
        vault.write(StoredAuth(value, pending))
        current.value = value
    }

    private suspend fun operation(message: String, block: () -> AuthResult): AuthResult = withContext(Dispatchers.IO) {
        lock.withLock {
            if (!isConfigured()) return@withLock AuthResult.Error(tr("Online-Konto nicht eingerichtet.", "Account service unavailable."))
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Rejected) {
                AuthResult.Error(if (e.status == 429) tr("Zu viele Anfragen. Bitte später versuchen.", "Try again later.") else message)
            } catch (_: IOException) {
                AuthResult.Error(tr("Dienst nicht erreichbar. Verbindung prüfen und erneut versuchen.",
                    "Service unavailable. Check your connection and try again."))
            } catch (_: Exception) {
                AuthResult.Error(message)
            }
        }
    }

    private fun call(path: String, body: JsonObject? = null, token: String? = null,
                     method: String = "POST", edge: Boolean = false): JsonObject {
        val base = if (edge) "/functions/v1/" else "/auth/v1/"
        val request = Request.Builder().url(origin + base + path).header("apikey", publicKey)
        if (token != null) request.header("Authorization", "Bearer $token")
        request.method(method, if (method == "GET") null else
            (body?.toString() ?: "{}").toRequestBody("application/json".toMediaType()))
        return http.newCall(request.build()).execute().use { response ->
            if (!response.isSuccessful) throw Rejected(response.code)
            val text = response.body?.string().orEmpty()
            Json.parseToJsonElement(text.ifBlank { "{}" }).jsonObject
        }
    }

    private fun parse(data: JsonObject, recovery: Boolean = false): AuthSession {
        val user = data.getValue("user").jsonObject
        return AuthSession(requireNotNull(data.field("access_token")), requireNotNull(data.field("refresh_token")),
            requireNotNull(user.field("id")), requireNotNull(user.field("email")),
            now() + data.getValue("expires_in").jsonPrimitive.long.also { require(it > 0) }, recovery)
    }

    private fun verify(s: AuthSession) {
        val user = call("user", token = s.accessToken, method = "GET")
        if (user.field("id") != s.userId) throw Rejected(401)
    }

    private fun fresh(stored: AuthSession): AuthSession {
        if (stored.expiresAtEpochSec > now() + 60) return stored
        val data = call("token?grant_type=refresh_token", buildJsonObject { put("refresh_token", stored.refreshToken) })
        val updated = parse(data, stored.recovery)
        require(updated.userId == stored.userId)
        save(updated)
        return updated
    }

    suspend fun restoreSession(): AuthResult {
        // Retire the obsolete unencrypted debug session without trusting its contents.
        try {
            context.authDataStore.edit { it.remove(stringPreferencesKey("session_json")) }
        } catch (_: IOException) { /* independent of the encrypted store */ }
        if (!isConfigured()) return AuthResult.Notice("")
        return operation(expired.message) {
            val stored = try { vault.read().session } catch (_: Exception) {
                save()
                return@operation expired
            } ?: return@operation AuthResult.Notice("")
            try {
                val s = fresh(stored)
                verify(s)
                current.value = s
                AuthResult.Success(s)
            } catch (e: Rejected) {
                if (e.status in listOf(400, 401, 403)) save()
                throw e
            }
        }
    }

    suspend fun signIn(email: String, password: String) =
        operation(tr("Anmeldung fehlgeschlagen. E-Mail, Bestätigung und Passwort prüfen.", "Check email, confirmation and password.")) {
            val s = parse(call("token?grant_type=password", buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }))
            save(s)
            AuthResult.Success(s)
        }

    suspend fun register(email: String, password: String, displayName: String) =
        sendLink(email, password, displayName)
    suspend fun requestPasswordReset(email: String) = sendLink(email, null, "")

    private suspend fun sendLink(email: String, password: String?, displayName: String) =
        operation(tr("Anfrage fehlgeschlagen. E-Mail und Passwort prüfen.", "Request failed. Check email and password.")) {
            val path = if (password == null) "reset" else "confirm"
            val endpoint = if (password == null) "recover" else "signup"
            val verifier = encode(ByteArray(48).also { SecureRandom().nextBytes(it) })
            val challenge = encode(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
            val reply = call(endpoint + "?redirect_to=" + Uri.encode(callback + path), buildJsonObject {
                put("email", email.trim())
                put("code_challenge", challenge)
                put("code_challenge_method", "s256")
                if (password != null) {
                    put("password", password)
                    if (displayName.isNotBlank()) putJsonObject("data") { put("display_name", displayName.take(60)) }
                }
            })
            if (password != null && reply.field("access_token") != null) {
                val s = parse(reply)
                save(s)
                AuthResult.Success(s)
            } else {
                save(pending = PendingLink(path, verifier, now()))
                AuthResult.Notice(tr("Wenn die Anfrage möglich ist, erhältst du eine E-Mail. Öffne den neuesten Link auf diesem Gerät.",
                    "If eligible, you will receive an email. Open the latest link on this device."))
            }
        }

    suspend fun complete(uri: Uri) = operation(badLink.message) {
        if (!accepts(uri) || uri.fragment != null || uri.queryParameterNames != setOf("code")) return@operation badLink
        val code = uri.getQueryParameters("code").singleOrNull()?.takeIf { it.length in 1..2048 } ?: return@operation badLink
        val pending = vault.read().pending ?: return@operation badLink
        if (uri.encodedPath != "/" + pending.path || now() - pending.created !in 0L..3600L) return@operation badLink
        val s = parse(call("token?grant_type=pkce", buildJsonObject {
            put("auth_code", code)
            put("code_verifier", pending.verifier)
        }), pending.path == "reset")
        verify(s)
        save(s)
        AuthResult.Success(s)
    }

    suspend fun changePassword(password: String) =
        operation(tr("Passwort nicht geändert. Neuen Link anfordern oder stärkeres Passwort wählen.", "Request a new link or choose a stronger password.")) {
            val s = fresh(current.value?.takeIf { it.recovery } ?: return@operation badLink)
            val user = call("user", buildJsonObject { put("password", password) }, s.accessToken, "PUT")
            require(user.field("id") == s.userId)
            val updated = AuthSession(s.accessToken, s.refreshToken, s.userId, s.email, s.expiresAtEpochSec)
            save(updated)
            AuthResult.Notice(tr("Passwort geändert.", "Password updated."))
        }

    suspend fun signOut() = operation(tr("Abmeldung fehlgeschlagen.", "Sign-out failed.")) {
        val previous = current.value ?: vault.read().session
        save()
        val remote = previous == null || runCatching { call("logout?scope=local", token = previous.accessToken) }.isSuccess
        AuthResult.Notice(if (remote) tr("Abgemeldet.", "Signed out.") else
            tr("Lokal abgemeldet. Server nicht bestätigt.", "Signed out locally. Server did not confirm."))
    }

    suspend fun deleteAccount() = operation(tr("Löschung nicht bestätigt. Bitte später erneut prüfen.", "Deletion not confirmed. Check again later.")) {
        val s = fresh(current.value?.takeUnless { it.recovery } ?: return@operation expired)
        val reply = call("delete-account", token = s.accessToken, edge = true)
        require(reply["deleted"] == JsonPrimitive(true))
        save()
        AuthResult.Notice(tr("Konto gelöscht. Lokale Dokumente bleiben erhalten.", "Account deleted. Local documents retained."))
    }
}
