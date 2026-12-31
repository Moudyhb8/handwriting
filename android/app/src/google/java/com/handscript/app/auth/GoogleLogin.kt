package com.handscript.app.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.handscript.app.BuildConfig
import com.handscript.app.presentation.studio.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

private fun unavailable() = AuthResult.Error(tr(
    "Google-Anmeldung nicht verfügbar. Versuche es später oder melde dich per E-Mail an.",
    "Google sign-in is unavailable. Try later or sign in with email."
))

internal object GoogleLogin {
    val enabled: Boolean get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() &&
        BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    suspend fun request(context: Context, exchange: suspend (String, String) -> AuthResult): AuthResult {
        if (!enabled) return unavailable()
        val activity = context.activity()?.takeUnless { it.isFinishing || it.isDestroyed } ?: return unavailable()
        return googleAttempt({ digest ->
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .setNonce(digest).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) GoogleIdTokenCredential.createFrom(credential.data).idToken else null
        }, exchange)
    }

    suspend fun clear(context: Context): Boolean = !enabled || googleClear {
        CredentialManager.create(context.applicationContext).clearCredentialState(ClearCredentialStateRequest())
    }
}

// Keep the raw value inside this one attempt until Supabase can verify its digest in Google's token.
internal suspend fun googleAttempt(
    select: suspend (digest: String) -> String?,
    exchange: suspend (idToken: String, rawNonce: String) -> AuthResult
): AuthResult {
    val nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
    val digest = MessageDigest.getInstance("SHA-256").digest(nonce.toByteArray()).joinToString("") {
        (it.toInt() and 255).toString(16).padStart(2, '0')
    }
    val token = try {
        select(digest)?.takeIf { it.isNotBlank() } ?: return unavailable()
    } catch (e: CancellationException) {
        throw e
    } catch (_: GetCredentialCancellationException) {
        // A Notice marks a committed account change. Cancellation must leave the form and session intact.
        return AuthResult.Error(tr("Google-Anmeldung abgebrochen.", "Google sign-in cancelled."))
    } catch (_: NoCredentialException) {
        return AuthResult.Error(tr("Kein Google-Konto verfügbar. Du kannst dich per E-Mail anmelden.",
            "No Google account available. You can sign in with email."))
    } catch (_: Exception) {
        return unavailable()
    }
    currentCoroutineContext().ensureActive()
    return exchange(token, nonce)
}

internal suspend fun googleClear(clear: suspend () -> Unit): Boolean = try {
    clear()
    true
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    false
}
