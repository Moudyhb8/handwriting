package com.handscript.app.presentation.studio

import android.net.Uri
import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handscript.app.auth.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccountModel @Inject constructor(val auth: AuthRepository) : ViewModel() {
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf("")
    var error by mutableStateOf(false)
        private set

    fun checkSession() {
        if (!busy) run(true) { restoreSession() }
    }

    fun callback(uri: Uri) {
        run { complete(uri) }
    }

    private var running = 0
    fun run(quiet: Boolean = false, request: suspend AuthRepository.() -> AuthResult) {
        if (!quiet) message = ""
        running++
        busy = true
        viewModelScope.launch {
            try {
                val result = auth.request()
                if (quiet && result !is AuthResult.Error) return@launch
                error = result is AuthResult.Error
                message = when (result) {
                    is AuthResult.Notice -> result.message
                    is AuthResult.Error -> result.message
                    is AuthResult.Success -> if (result.session.recovery)
                        tr("Link bestätigt. Neues Passwort wählen.", "Link verified. Choose a new password.")
                    else tr("Anmeldung bestätigt.", "Signed in.")
                }
            } finally {
                busy = --running > 0
            }
        }
    }
}

private enum class Mode { LOGIN, CREATE, RESET }

@Composable
fun Account(model: AccountModel, back: () -> Unit) {
    val session by model.auth.session.collectAsState()
    val available = model.auth.isConfigured()
    val enabled = available && !model.busy
    val change = session?.recovery == true
    var mode by rememberSaveable(session?.userId) { mutableStateOf(Mode.LOGIN) }
    var email by remember { mutableStateOf("") }
    var password by remember(mode, session?.userId) { mutableStateOf("") }
    var confirm by remember(session?.userId) { mutableStateOf(false) }
    val title = when {
        change -> tr("Neues Passwort", "New password")
        session != null -> tr("Mein Konto", "My account")
        mode == Mode.CREATE -> tr("Konto erstellen", "Create account")
        mode == Mode.RESET -> tr("Passwort vergessen", "Reset password")
        else -> tr("Anmelden", "Sign in")
    }
    val navigateBack: () -> Unit = {
        if (session == null && mode != Mode.LOGIN && !model.busy) {
            mode = Mode.LOGIN
            model.message = ""
        } else back()
    }
    Dialog(navigateBack, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RoundButton(Icons.Outlined.ChevronLeft, tr("Zurück", "Back"), navigateBack)
                Heading(title)
                Detail(if(com.handscript.app.BuildConfig.HW_LUNA) tr(
                    "Nur Luna braucht ein Online-Konto. Nach deiner Freigabe gehen Aufgaben oder Schriftausschnitte über Supabase an OpenAI.",
                    "Only Luna needs an online account. After your approval, exercises or handwriting crops go to OpenAI via Supabase.")
                    else tr("Das Konto ist freiwillig. Dokumente und Schriftproben bleiben auf diesem Gerät.",
                    "Accounts are optional. Documents and handwriting samples stay on this device."))
                if (!available) Detail(tr("Diese Version ist für die lokale Nutzung eingerichtet. Online-Konten sind deaktiviert.",
                    "This build is set up for local use. Online accounts are disabled."))
                if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (model.message.isNotBlank()) Text(model.message, color = if (model.error)
                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                session?.let { Text(it.email) }
                if (session == null || change) {
                    if (!change) OutlinedTextField(email, { email = it.take(254) }, Modifier.fillMaxWidth(),
                        enabled = enabled, label = { Text(tr("E-Mail","Email")) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                    val reset = !change && mode == Mode.RESET
                    val minimum = if (change || mode == Mode.CREATE) 8 else 1
                    if (!reset) OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
                        enabled = enabled, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        label = { Text(tr("Passwort", "Password")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        supportingText = { if (minimum > 1) Text(tr("Mindestens 8 Zeichen", "At least 8 characters")) })
                    val valid = (change || Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) &&
                        (reset || password.length >= minimum)
                    Action(when {
                        reset -> tr("Link anfordern", "Send link")
                        change -> tr("Passwort speichern", "Save password")
                        else -> title
                    }, true, enabled && valid) {
                        val secret = password
                        password = ""
                        model.run {
                            when {
                                change -> changePassword(secret)
                                reset -> requestPasswordReset(email)
                                mode == Mode.CREATE -> register(email, secret, "")
                                else -> signIn(email, secret)
                            }
                        }
                    }
                    if (!change) {
                        fun switch(next: Mode) { mode = next; model.message = "" }
                        if (mode == Mode.LOGIN) {
                            TextButton({ switch(Mode.CREATE) }, enabled = !model.busy) { Text(tr("Konto erstellen", "Create account")) }
                            TextButton({ switch(Mode.RESET) }, enabled = !model.busy) { Text(tr("Passwort vergessen?", "Forgot password?")) }
                        } else TextButton({ switch(Mode.LOGIN) }, enabled = !model.busy) { Text(tr("Zur Anmeldung", "Back to sign in")) }
                    }
                }
                if (session != null) {
                    Action(tr("Abmelden", "Sign out"), false, enabled) { model.run { signOut() } }
                    if (!change) TextButton({ confirm = true }, enabled = enabled) {
                        Text(tr("Konto löschen", "Delete account"), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(back) { Text(tr("Zurück zum lokalen Profil", "Back to local profile")) }
            }
        }
        if (confirm) AlertDialog(onDismissRequest = { confirm = false },
            title = { Text(tr("Konto endgültig löschen?", "Delete account permanently?")) },
            text = { Text(if(com.handscript.app.BuildConfig.HW_LUNA) tr(
                "Das Supabase-Konto samt Vorgängen und Meldungen wird gelöscht. Lokale Daten bleiben erhalten. Für Anbieterprotokolle gelten eigene Fristen.",
                "This deletes your Supabase account, runs and reports. Local data stays on this device. Provider logs have separate retention periods.")
                else tr("Konto und Online-Einstellungen werden gelöscht. Die lokalen Daten bleiben auf diesem Gerät.",
                "Your account and online settings will be deleted. Local data stays on this device.")) },
            confirmButton = { TextButton({ confirm = false; model.run { deleteAccount() } }, enabled = enabled) {
                Text(tr("Endgültig löschen", "Delete permanently"), color = MaterialTheme.colorScheme.error)
            } },
            dismissButton = { TextButton({ confirm = false }) { Text(tr("Abbrechen", "Cancel")) } })
    }
}
