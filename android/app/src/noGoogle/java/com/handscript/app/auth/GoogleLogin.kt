@file:Suppress("UNUSED_PARAMETER")

package com.handscript.app.auth

import android.content.Context
import androidx.compose.runtime.Composable
import com.handscript.app.presentation.studio.tr

internal object GoogleLogin {
    val enabled: Boolean get() = false

    suspend fun request(context: Context, exchange: suspend (String, String) -> AuthResult): AuthResult =
        AuthResult.Error(tr("Google-Anmeldung nicht eingerichtet.", "Google sign-in is unavailable."))

    suspend fun clear(context: Context): Boolean = true
}

@Composable
internal fun GoogleLoginButton(enabled: Boolean, onClick: (Context) -> Unit) = Unit
