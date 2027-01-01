package com.handscript.app.auth

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.handscript.app.BuildConfig
import com.handscript.app.i18n.AppLanguage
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
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private val Context.authDataStore by preferencesDataStore("handscript_auth")

/** An in-process capability. Never persist it in a Bundle or restore it from an intent. */
internal class StudioAccess {
    val key = java.util.UUID.randomUUID().toString()
}

@Serializable
class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long,
    val recovery: Boolean = false,
    val displayName: String = "",
    val language: String = "",
    val google: Boolean = false,
    val linkedGoogle: Boolean = false,
)

sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult
    data class Error(val message: String, val expired: Boolean = false) : AuthResult
    data class Notice(val message: String) : AuthResult
}

internal class FlowFailure(val status: Int) : IOException()
private class Rejected(val status: Int, val reason: String? = null) : Exception()
private const val MAX_AUTH_BYTES = 256L * 1024
private fun JsonObject.field(key: String) =
    (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }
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
    private val grant = MutableStateFlow<StudioAccess?>(null)
    internal val access = grant.asStateFlow()
    @Volatile internal var paused = false
    internal fun currentAccess() = grant.value?.takeIf { !paused && currentSession() != null }
    internal val waiting = MutableStateFlow<PendingLink?>(null)
    private val restoreUnavailable = MutableStateFlow(false)
    val canRetryRestore = restoreUnavailable.asStateFlow()
    private val callback = context.packageName + ".auth://callback/"
    private val badLink get() = AuthResult.Error(tr("Link ungültig oder abgelaufen. Auf diesem Gerät einen neuen Link anfordern.",
        "Invalid or expired link. Request another link on this device."))
    private val expired get() = AuthResult.Error(tr("Sitzung abgelaufen. Bitte erneut anmelden.", "Session expired. Sign in again."), expired = true)

    fun isConfigured() = origin.startsWith("https://") && publicKey.isNotBlank()
    fun currentSession() = current.value?.takeIf { it.expiresAtEpochSec > now() && !it.recovery }
    fun accepts(uri: Uri) = uri.isHierarchical && uri.scheme == context.packageName + ".auth" &&
        uri.encodedAuthority == "callback" && uri.encodedPath in listOf("/confirm", "/reset", "/email")

    @Synchronized private fun publish(value: AuthSession?) {
        val sameLogin = currentSession()?.userId == value?.userId && value != null
        if (!sameLogin || value?.recovery == true) grant.value = null
        current.value = value
        if (currentSession() != null && grant.value == null) grant.value = StudioAccess()
    }

    // Work and file pickers issued before logout must not revive on a later sign-in,
    // even if it is the same account. The vault can still be retried after a network outage.
    @Synchronized internal fun expireIfDue(expected: AuthSession): Boolean {
        if (current.value !== expected || expected.expiresAtEpochSec > now()) return false
        publish(null)
        restoreUnavailable.value = !expected.recovery
        return true
    }

    private fun save(value: AuthSession? = null, pending: PendingLink? = null) {
        if (value == null) publish(null)
        vault.write(StoredAuth(value, pending))
        restoreUnavailable.value = false
        waiting.value = pending
        if (value != null) publish(value)
    }

    private suspend fun operation(message: String, block: () -> AuthResult): AuthResult = withContext(Dispatchers.IO) {
        lock.withLock {
            if (!isConfigured()) return@withLock AuthResult.Error(tr("Online-Konto nicht eingerichtet.", "Account service unavailable."))
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Rejected) {
                AuthResult.Error(when {
                    e.status == 429 || e.reason == "over_email_send_rate_limit" -> tr("Zu viele Anfragen. Bitte später versuchen.", "Too many requests. Please try again later.")
                    e.reason == "same_password" -> tr("Wähle ein anderes Passwort als bisher.", "Choose a different password.")
                    e.reason == "weak_password" -> tr("Wähle ein längeres, stärkeres Passwort.", "Choose a longer, stronger password.")
                    e.reason == "email_not_confirmed" -> tr("Öffne den Bestätigungslink oder fordere einen neuen an.",
                        "Open the confirmation link or request a new one.")
                    e.reason == "email_address_not_authorized" -> tr("Der Mailversand ist für diese Adresse noch nicht eingerichtet.",
                        "Email delivery is not configured for this address yet.")
                    e.status in 500..599 -> tr("Kontodienst vorübergehend nicht verfügbar.", "Account service temporarily unavailable.")
                    else -> message
                })
            } catch (_: java.io.InterruptedIOException) {
                AuthResult.Error(tr("Zeitüberschreitung. Prüfe die Verbindung.", "Request timed out. Check your connection."))
            } catch (_: IOException) {
                AuthResult.Error(tr("Dienst nicht erreichbar. Verbindung prüfen und erneut versuchen.",
                    "Service unavailable. Check your connection and try again."))
            } catch (_: Exception) {
                AuthResult.Error(message)
            }
        }
    }

    private fun call(path: String, body: JsonObject? = null, token: String? = null,
                     method: String = "POST", edge: Boolean = false, flow: Boolean = false): JsonObject {
        val base = if (flow) "/rest/v1/rpc/" else if (edge) "/functions/v1/" else "/auth/v1/"
        val request = Request.Builder().url(origin + base + path).header("apikey", publicKey)
        if (token != null) request.header("Authorization", "Bearer $token")
        request.method(method, if (method == "GET") null else
            (body?.toString() ?: "{}").toRequestBody("application/json".toMediaType()))
        return http.newCall(request.build()).execute().use { response ->
            if (!response.isSuccessful || (edge && response.code != 200)) {
                // Only interpret stable protocol codes. Never show provider messages or request contents.
                val reason = if (!edge && response.code in 400..499) runCatching {
                    val raw = response.peekBody(4096).string()
                    Json.parseToJsonElement(raw).jsonObject.field("error_code")
                }.getOrNull() else null
                throw Rejected(response.code, reason)
            }
            val text = response.body?.let {
                // Bound bytes after decompression, including responses without Content-Length.
                val source = it.source()
                require(!source.request(if (flow) 2_500_001L else MAX_AUTH_BYTES + 1))
                source.readUtf8()
            }.orEmpty()
            Json.parseToJsonElement(text.ifBlank { "{}" }).jsonObject
        }
    }

    private fun parse(data: JsonObject, recovery: Boolean = false): AuthSession {
        val user = data.getValue("user").jsonObject
        val issued = now()
        val relative = data.getValue("expires_in").jsonPrimitive.long.also { require(it in 1..604800L) }
        val expires = minOf(issued + relative, data["expires_at"]?.jsonPrimitive?.long ?: Long.MAX_VALUE)
        if (expires <= issued) throw Rejected(401)
        return AuthSession(requireNotNull(data.field("access_token")), requireNotNull(data.field("refresh_token")),
            requireNotNull(user.field("id")), requireNotNull(user.field("email")),
            expires, recovery)
            .withUser(user)
    }

    private fun AuthSession.withUser(user: JsonObject): AuthSession {
        if (user.field("id") != userId || !user.hasConfirmedEmail()) throw Rejected(401)
        val meta = user["user_metadata"] as? JsonObject
        val app = user["app_metadata"] as? JsonObject
        val provider = app?.field("provider")
        return AuthSession(accessToken, refreshToken, userId, user.field("email") ?: email, expiresAtEpochSec,
            recovery, (meta?.get("display_name") as? JsonPrimitive)?.contentOrNull.orEmpty().take(60),
            (meta?.get("language") as? JsonPrimitive)?.contentOrNull.orEmpty(),
            if (provider == null) google else provider == "google",
            (app?.get("providers") as? JsonArray)?.contains(JsonPrimitive("google")) ?: linkedGoogle)
    }

    private fun verify(s: AuthSession) = s.withUser(call("user", token = s.accessToken, method = "GET"))

    private fun fresh(stored: AuthSession, restoring: Boolean = false): AuthSession {
        // Password recovery is a one-off privilege, never keep it alive via token rotation.
        if (stored.recovery) {
            if (stored.expiresAtEpochSec <= now()) {
                save()
                throw Rejected(401)
            }
            return stored
        }
        if (stored.expiresAtEpochSec > now() + 60) return stored
        val data = call("token?grant_type=refresh_token", buildJsonObject { put("refresh_token", stored.refreshToken) })
        val updated = parse(data, stored.recovery)
        require(updated.userId == stored.userId)
        val pending = validRecord().pending
        // Rotation invalidates the old refresh token. Persist the replacement now, but
        // never grant studio access on a cold start until /user confirms the identity.
        if (restoring) vault.write(StoredAuth(updated, pending)) else save(updated, pending)
        return updated
    }

    suspend fun restoreSession(): AuthResult {
        // Retire the obsolete unencrypted debug session without trusting its contents.
        try {
            context.authDataStore.edit { it.remove(stringPreferencesKey("session_json")) }
        } catch (_: IOException) { /* independent of the encrypted store */ }
        if (!isConfigured()) return AuthResult.Notice("")
        return operation(expired.message) {
            val record = try { validRecord().also { waiting.value = it.pending } } catch (_: Exception) {
                save()
                return@operation expired
            }
            val stored = record.session
            val pending = record.pending
            if (stored == null && pending?.exchanged == null) {
                restoreUnavailable.value = false
                return@operation AuthResult.Notice("")
            }
            try {
                if (pending?.exchanged != null) return@operation finishLink(record, pending)
                val s = verify(fresh(requireNotNull(stored), restoring = true))
                save(s, waiting.value)
                AuthResult.Success(s)
            } catch (e: Rejected) {
                if (e.status in listOf(400, 401, 403)) { save(); return@operation expired }
                restoreUnavailable.value = true
                throw e
            } catch (e: IOException) {
                restoreUnavailable.value = true
                throw e
            }
        }
    }

    // The mutex serializes rotation with logout. An in-flight job must keep the original owner.
    suspend fun forRequest(owner: String): AuthSession? = withContext(Dispatchers.IO) {
        lock.withLock {
            val s = current.value?.takeIf { !paused && it.userId == owner && !it.recovery } ?: return@withLock null
            try { fresh(s) } catch (e: Rejected) {
                if (e.status in listOf(400, 401, 403)) { save(); null } else throw IOException()
            }
        }
    }

    /** Only the account Edge Function handles binary data. No signed or public URLs. */
    internal suspend fun transferPdf(access:StudioAccess,document:String,id:String,digest:String,
                                     path:File,upload:Boolean) = withContext(Dispatchers.IO) {
        val login=requireNotNull(currentSession())
        check(currentAccess()===access && isConfigured())
        val limit=16L*1024*1024
        require(digest.matches(Regex("[a-f0-9]{64}")))
        val request=Request.Builder().url("$origin/functions/v1/account-file")
            .header("apikey",publicKey).header("Authorization","Bearer "+login.accessToken)
            .header("x-document-id",document).header("x-file-id",id)
            .header("x-content-sha256",digest).header("Cache-Control","no-store")
        if (upload) {
            if (path.length() !in 12..limit) throw FlowFailure(413)
            request.post(path.asRequestBody("application/pdf".toMediaType()))
        }
        try {
            val call=http.newCall(request.build())
            call.timeout().timeout(65,TimeUnit.SECONDS)
            call.execute().use { result ->
                if (result.code!=200) throw FlowFailure(result.code)
                val body=requireNotNull(result.body)
                if (upload) {
                    require(!body.source().request(4097))
                    val receipt=Json.parseToJsonElement(body.string()).jsonObject
                    check(receipt.field("sha256")==digest && receipt.field("file")==id &&
                        receipt.getValue("bytes").jsonPrimitive.long==path.length())
                } else {
                    check(result.header("x-content-sha256")==digest && body.contentType()?.subtype=="pdf")
                    val hash=MessageDigest.getInstance("SHA-256")
                    var size=0L
                    val input=body.byteStream()
                    path.outputStream().use { output ->
                        val buffer=ByteArray(32768)
                        while (true) {
                            ensureActive()
                            check(currentAccess()===access)
                            val count=input.read(buffer)
                            if (count<0) break
                            size+=count
                            if (size>limit) throw FlowFailure(413)
                            hash.update(buffer,0,count)
                            output.write(buffer,0,count)
                        }
                    }
                    check(size>=12L && hash.digest().joinToString("") { "%02x".format(it) }==digest)
                }
            }
            ensureActive()
            check(currentAccess()===access && currentSession()===login)
        } catch (failure:Exception) {
            if (!upload) path.delete()
            throw failure
        }
    }

    internal suspend fun flowRequest(access: StudioAccess, action: String,
                                     input: JsonObject = buildJsonObject {}): JsonObject = withContext(Dispatchers.IO) {
        lock.withLock {
            check(grant.value === access && (action == "state" || !paused))
            val login = requireNotNull(currentSession())
            val result = try {
                call("hw_flow", buildJsonObject { put("p_action", action); put("p_input",input) },
                    token=login.accessToken, flow=true)
            } catch (e: Rejected) {
                if (e.status == 401 || e.status == 403) save()
                throw FlowFailure(e.status)
            }
            check(grant.value === access && login === currentSession())
            result
        }
    }

    suspend fun rejectSession(rejected: AuthSession) = withContext(Dispatchers.IO) {
        lock.withLock {
            if (current.value?.accessToken == rejected.accessToken) save()
        }
    }

    private fun passwordGrant(email: String, password: String) =
        parse(call("token?grant_type=password", buildJsonObject {
            put("email", email.trim())
            put("password", password)
        }))

    private val credentials get() = tr(
        "Anmeldung nicht möglich. Prüfe E-Mail, Passwort und Bestätigung. Bei gesperrtem Zugang wende dich an den Support.",
        "Can't sign in. Check your email, password and confirmation. Contact support if your account is locked.")

    suspend fun signIn(email: String, password: String) = operation(credentials) {
        val s = passwordGrant(email, password)
        require(s.email.equals(email.trim(), ignoreCase = true))
        save(s)
        AuthResult.Success(s)
    }

    suspend fun signInGoogle(activity: Context) = GoogleLogin.request(activity) { token, nonce ->
        operation(credentials) {
            val s = parse(call("token?grant_type=id_token", googleGrant(token, nonce)))
            save(s)
            AuthResult.Success(s)
        }
    }

    suspend fun register(email: String, password: String, displayName: String) =
        sendLink(email, password, displayName)
    suspend fun requestPasswordReset(email: String) = sendLink(email, null, "")

    private suspend fun sendLink(email: String, password: String?, displayName: String) =
        operation(tr("Anfrage fehlgeschlagen. E-Mail und Passwort prüfen.", "Request failed. Check email and password.")) {
            require(email.trim().length in 3..254 && (password == null || newPasswordIssue(password) == null))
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
                    putJsonObject("data") {
                        put("language", AppLanguage.current)
                        if (displayName.isNotBlank()) put("display_name", displayName.trim().take(60))
                    }
                }
            })
            if (password != null && reply.field("access_token") != null) {
                val s = parse(reply)
                require(s.email.equals(email.trim(), ignoreCase = true))
                save(s)
                AuthResult.Success(s)
            } else {
                save(pending = PendingLink(path, verifier, now(), email.trim()))
                AuthResult.Notice(tr("Wenn die Anfrage möglich ist, erhältst du eine E-Mail. Öffne den neuesten Link auf diesem Gerät.",
                    "If eligible, you will receive an email. Open the latest link on this device."))
            }
        }

    private fun validRecord(): StoredAuth {
        val record = vault.read()
        val link = record.pending ?: return record
        if (now() - link.created in 0L..3600L) return record
        restoreUnavailable.value = false
        val cleaned = StoredAuth(record.session)
        vault.write(cleaned)
        waiting.value = null
        return cleaned
    }

    suspend fun complete(uri: Uri) = operation(badLink.message) {
        if (accepts(uri) && uri.encodedPath == "/email" && uri.getQueryParameter("code") == null &&
            validRecord().pending?.path == "email" && uri.fragment?.startsWith("message=") == true) {
            return@operation AuthResult.Notice(tr("Prüfe auch das zweite Postfach.", "Check the other inbox too."))
        }
        if (!accepts(uri) || uri.fragment != null || uri.queryParameterNames != setOf("code")) return@operation badLink
        val code = uri.getQueryParameters("code").singleOrNull()?.takeIf { it.length in 1..2048 } ?: return@operation badLink
        val record = validRecord()
        val pending = record.pending ?: return@operation badLink
        if (pending.exchanged != null || uri.encodedPath != "/" + pending.path) return@operation badLink
        val s = parse(call("token?grant_type=pkce", buildJsonObject {
            put("auth_code", code)
            put("code_verifier", pending.verifier)
        }), pending.path == "reset")
        if (!matches(pending, s)) return@operation badLink
        // The authorization code has been consumed. Keep the unverified grant encrypted and
        // strictly outside currentSession, so a failed /user request can resume after a restart.
        val next = PendingLink(pending.path, "", pending.created, pending.email, pending.owner, s)
        storeLink(record.session, next)
        try {
            finishLink(record, next)
        } catch (e: IOException) {
            restoreUnavailable.value = true
            throw e
        }
    }

    private fun matches(pending: PendingLink, session: AuthSession) =
        pending.email.isNotBlank() && session.email.equals(pending.email, ignoreCase = true) &&
            session.recovery == (pending.path == "reset") &&
            (pending.owner == null || pending.owner == session.userId)

    // Saving a pending or failed email change must not activate a session read from
    // the vault. On a cold callback /user has not confirmed that session yet.
    private fun storeLink(previous: AuthSession?, pending: PendingLink? = null) {
        vault.write(StoredAuth(previous, pending))
        restoreUnavailable.value = false
        waiting.value = pending
    }

    private fun finishLink(record: StoredAuth, pending: PendingLink): AuthResult {
        val candidate = requireNotNull(pending.exchanged)
        if (candidate.expiresAtEpochSec <= now() || !matches(pending, candidate)) {
            storeLink(record.session)
            return badLink
        }
        val checked = try { verify(candidate) } catch (e: Rejected) {
            if (e.status !in listOf(400, 401, 403)) {
                restoreUnavailable.value = true
                throw e
            }
            storeLink(record.session)
            return badLink
        }
        if (!matches(pending, checked)) {
            storeLink(record.session)
            return badLink
        }
        save(checked)
        return AuthResult.Success(checked)
    }

    suspend fun changePassword(password: String) =
        operation(tr("Passwort nicht geändert. Neuen Link anfordern oder stärkeres Passwort wählen.", "Request a new link or choose a stronger password.")) {
            require(newPasswordIssue(password) == null)
            val recovery = current.value?.takeIf { it.recovery } ?: return@operation badLink
            if (recovery.expiresAtEpochSec <= now()) {
                save()
                return@operation badLink
            }
            val s = fresh(recovery)
            val user = call("user", passwordUpdate(password), s.accessToken, "PUT")
            s.withUser(user)
            // A recovery grant authorizes this password reset only. Require a fresh login.
            save()
            val revoked = runCatching { call("logout?scope=local", token = s.accessToken) }.isSuccess
            AuthResult.Notice(if (revoked) tr(
                "Passwort geändert. Melde dich mit deinem neuen Passwort an.",
                "Password updated. Sign in with your new password.")
                else tr("Passwort geändert. Der Server hat die Abmeldung nicht bestätigt. Bitte erneut anmelden.",
                    "Password updated. The server did not confirm sign-out. Please sign in again."))
        }

    suspend fun signOut() = operation(tr("Abmeldung fehlgeschlagen.", "Sign-out failed.")) {
        val previous = current.value ?: runCatching { vault.read().session }.getOrNull()
        save()
        val remote = previous == null || runCatching { call("logout?scope=local", token = previous.accessToken) }.isSuccess
        AuthResult.Notice(if (remote) tr("Abgemeldet.", "Signed out.") else
            tr("Lokal abgemeldet. Server nicht bestätigt.", "Signed out locally. Server did not confirm."))
    }.also { if (it is AuthResult.Notice) GoogleLogin.clear(context) }

    suspend fun deleteAccount() = operation(tr("Löschung nicht bestätigt. Bitte später erneut prüfen.", "Deletion not confirmed. Check again later.")) {
        val s = fresh(current.value?.takeUnless { it.recovery } ?: return@operation expired)
        deleteVerified(s)
    }.also { if (it is AuthResult.Notice) GoogleLogin.clear(context) }

    private fun deleteVerified(s: AuthSession): AuthResult {
        val reply = call("delete-account", token = s.accessToken, edge = true)
        require(reply["deleted"] == JsonPrimitive(true))
        save()
        return AuthResult.Notice(tr("Konto gelöscht. Lokale Dokumente bleiben erhalten.", "Account deleted. Local documents retained."))
    }

    suspend fun cancelLink() = operation(badLink.message) {
        val record = validRecord()
        require(record.session == null)
        save()
        AuthResult.Notice("")
    }

    suspend fun resendConfirmation(address: String? = null) = operation(badLink.message) {
        val record = validRecord()
        val link = record.pending
        if (record.session != null || current.value != null) return@operation badLink
        val email = address?.trim() ?: link?.takeIf { it.path == "confirm" }?.email ?: return@operation badLink
        require(email.length in 3..254)
        if (link?.path == "confirm" && email.equals(link.email, true) && now() - link.created < 60) throw Rejected(429)
        // GoTrue otherwise returns an implicit fragment instead of a PKCE code.
        val verifier = encode(ByteArray(48).also { SecureRandom().nextBytes(it) })
        val challenge = encode(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        call("resend?redirect_to=" + Uri.encode(callback + "confirm"), buildJsonObject {
            put("type", "signup")
            put("email", email)
            put("code_challenge", challenge)
            put("code_challenge_method", "s256")
        })
        save(pending = PendingLink("confirm", verifier, now(), email))
        AuthResult.Notice(tr("Prüfe dein Postfach oder melde dich nach der Bestätigung an.",
            "Check your inbox or sign in after confirmation."))
    }

    suspend fun signOutOthers() = operation(tr("Andere Sitzungen konnten nicht beendet werden.",
        "Couldn't end the other sessions.")) {
        val s = fresh(current.value?.takeUnless { it.recovery } ?: return@operation expired)
        call("logout?scope=others", token = s.accessToken)
        AuthResult.Notice(tr("Andere Sitzungen abgemeldet. Bereits ausgestellte Zugänge können bis zum Ablauf gültig bleiben.",
            "Other sessions signed out. Existing access tokens may work until they expire."))
    }

    suspend fun updateProfile(name: String, language: String) =
        operation(tr("Profil nicht gespeichert.", "Profile wasn't saved.")) {
            require(name.length <= 60 && language in setOf("de","en"))
            val s = fresh(current.value?.takeUnless { it.recovery } ?: return@operation expired)
            val user = call("user", buildJsonObject {
                putJsonObject("data") { put("display_name", name.trim()); put("language", language) }
            }, s.accessToken, "PUT")
            save(s.withUser(user), waiting.value)
            AuthResult.Notice(tr("Profil gespeichert.", "Profile saved."))
        }

    enum class Change { EMAIL, PASSWORD, DELETE }

    suspend fun change(action: Change, password: String, value: String = "", activity: Context? = null): AuthResult {
        val before = current.value?.takeUnless { it.recovery } ?: return expired
        suspend fun apply(grant: () -> AuthSession) = operation(when(action) {
            Change.DELETE -> tr("Löschung nicht bestätigt. Anmeldung prüfen und erneut versuchen.",
                "Deletion not confirmed. Check your sign-in and try again.")
            else -> tr("Änderung fehlgeschlagen. Prüfe deine Eingaben.", "Update failed. Check your details.")
        }) {
            if (current.value !== before) return@operation expired
            if (action == Change.PASSWORD) require(newPasswordIssue(value) == null && (activity != null || password != value))
            if (action == Change.EMAIL) require(value.trim().length in 3..254 && !value.trim().equals(before.email, true))
            val s = grant()
            if (s.userId != before.userId) {
                runCatching { call("logout?scope=local", token = s.accessToken) }
                return@operation AuthResult.Error(credentials)
            }
            save(s)
            runCatching { call("logout?scope=local", token = before.accessToken) }
            when(action) {
                Change.DELETE -> deleteVerified(s)
                Change.PASSWORD -> {
                    val body = passwordUpdate(value, currentPassword = password.takeIf { activity == null })
                    val user = call("user", body, s.accessToken, "PUT")
                    save(s.withUser(user))
                    AuthResult.Notice(tr("Passwort geändert.", "Password updated."))
                }
                Change.EMAIL -> {
                    val verifier = encode(ByteArray(48).also { SecureRandom().nextBytes(it) })
                    val challenge = encode(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
                    val user = call("user?redirect_to=" + Uri.encode(callback + "email"), buildJsonObject {
                        put("email", value.trim())
                        put("code_challenge", challenge)
                        put("code_challenge_method", "s256")
                    }, s.accessToken, "PUT")
                    save(s.withUser(user), PendingLink("email", verifier, now(), value.trim(), s.userId))
                    AuthResult.Notice(tr("Bestätige die Änderung in beiden Postfächern.",
                        "Confirm the change in both inboxes."))
                }
            }
        }
        val result = if (activity != null) GoogleLogin.request(activity) { token, nonce ->
            apply { parse(call("token?grant_type=id_token", googleGrant(token, nonce))) }
        } else apply { passwordGrant(before.email, password) }
        if (action == Change.DELETE && result is AuthResult.Notice) GoogleLogin.clear(context)
        return result
    }
}
