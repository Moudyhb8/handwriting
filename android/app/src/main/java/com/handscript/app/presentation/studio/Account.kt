@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.handscript.app.presentation.studio

import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.handscript.app.auth.*
import com.handscript.app.auth.AuthRepository.Change
import com.handscript.app.i18n.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject
import kotlinx.serialization.json.*
import java.util.UUID

internal val LocalLibraryContext = staticCompositionLocalOf<android.content.Context?> { null }
internal enum class Reachability { CHECKING, READY, OFFLINE, SERVER }

@HiltViewModel
class AccountModel @Inject constructor(val auth: AuthRepository) : ViewModel() {
    private val studioStore = ViewModelStore()
    private var workspace: StudioAccess? = null
    private var studio: StudioModel? = null
    var open by mutableStateOf(false)
    var creating by mutableStateOf(false)
    internal var connection by mutableStateOf(Reachability.CHECKING)
        private set
    internal var manifest by mutableStateOf<AccountIndex?>(null)
        private set
    private var generation = 0L
    private var detached = false
    private var verifying = false
    private var verifyAgain = false
    private var introSeen: StudioAccess? = null

    fun showLogin(create: Boolean) { creating = create; open = true }

    private fun block(reason: Reachability) {
        flushStudio()
        auth.paused = true
        connection = reason
    }

    fun networkChanged(online: Boolean) {
        detached = !online
        if (!online) {
            generation++
            block(Reachability.OFFLINE)
        } else if (connection != Reachability.READY && !verifying) checkSession()
    }

    internal fun finishIntro() {
        val access = auth.currentAccess() ?: return
        introSeen = access
        manifest = manifest?.copy(intro=1)
        viewModelScope.launch {
            try {
                auth.flowRequest(access, "intro", buildJsonObject { put("operation",UUID.randomUUID().toString()) })
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* Intro persistence is optional. Retry after a new sign-in. */ }
        }
    }

    private suspend fun confirm(expected: StudioAccess?, ticket: Long) {
        try {
            val result = if (expected == null) null else
                AccountIndex.decode(auth.flowRequest(expected,"state"), requireNotNull(auth.currentSession()).userId)
            if (ticket != generation || auth.access.value !== expected || detached) return
            manifest = if (expected != null && expected === introSeen) result?.copy(intro=1) else result
            auth.paused = false
            connection = Reachability.READY
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            if (generation == ticket && !detached) {
                if (auth.access.value == null) {
                    connection = Reachability.READY
                    auth.paused = false
                    expired = true
                    open = true
                } else block(Reachability.SERVER)
            }
        }
    }

    init {
        viewModelScope.launch {
            auth.access.collect { current ->
                if (workspace !== current) clearStudio()
                if (current == null) {
                    manifest = null
                    introSeen = null
                } else if (manifest == null && !detached) {
                    block(Reachability.CHECKING)
                    if (!verifying) confirm(current,generation)
                }
            }
        }
        viewModelScope.launch {
            auth.session.collectLatest { session ->
                if (session == null) return@collectLatest
                while (true) {
                    val remaining = session.expiresAtEpochSec * 1000 - System.currentTimeMillis()
                    if (remaining <= 0) break
                    delay(remaining.coerceAtMost(1000L))
                }
                if (auth.expireIfDue(session)) {
                    expired = true
                    open = true
                }
            }
        }
    }

    internal fun studio(activity: androidx.activity.ComponentActivity, access: StudioAccess): StudioModel? {
        if (auth.currentAccess() !== access) return null
        if (workspace !== access) {
            clearStudio()
            workspace = access
            studio = ViewModelProvider(studioStore, activity.defaultViewModelProviderFactory,
                activity.defaultViewModelCreationExtras)["studio-" + access.key, StudioModel::class.java]
        }
        return studio
    }

    fun flushStudio() { studio?.flush() }
    private fun clearStudio() {
        workspace = null
        studio = null
        studioStore.clear()
    }

    override fun onCleared() = clearStudio()
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf("")
    var error by mutableStateOf(false)
        private set
    var signedOut by mutableStateOf(false)
    var expired by mutableStateOf(false)
    var success by mutableIntStateOf(0)
        private set

    fun checkSession(background: Boolean = false) {
        if (detached) return
        if (!background) block(Reachability.CHECKING)
        if (verifying || busy) { if (!background) verifyAgain = true; return }
        verifying = true
        val ticket = ++generation
        viewModelScope.launch {
            try {
                val result = auth.restoreSession()
                if (ticket != generation || detached) return@launch
                if (result is AuthResult.Error && !result.expired) {
                    block(Reachability.SERVER)
                } else {
                    if (result is AuthResult.Error) {
                        expired = true
                        message = result.message
                        open = true
                    }
                    confirm(auth.access.value, ticket)
                }
            } finally {
                verifying = false
                if (verifyAgain && !busy) { verifyAgain = false; checkSession() }
            }
        }
    }

    fun refreshIfNeeded() {
        if (connection == Reachability.READY && auth.session.value != null) checkSession(background=true)
    }

    fun callback(uri: Uri) {
        open = true
        run(callback = true) { complete(uri) }
    }

    private var running = 0
    fun run(quiet: Boolean = false, callback: Boolean = false, done: () -> Unit = {},
            request: suspend AuthRepository.() -> AuthResult) {
        if (busy && !callback) return
        if (!quiet) message = ""
        running++
        busy = true
        viewModelScope.launch {
            try {
                val result = auth.request()
                if (quiet && result !is AuthResult.Error) {
                    if (error && result is AuthResult.Success) message = ""
                    return@launch
                }
                error = result is AuthResult.Error
                message = when (result) {
                    is AuthResult.Notice -> result.message
                    is AuthResult.Error -> result.message
                    is AuthResult.Success -> if (result.session.recovery)
                        tr("Link bestätigt. Neues Passwort wählen.", "Link verified. Choose a new password.")
                    else tr("Anmeldung bestätigt.", "Signed in.")
                }
                if (quiet && error && auth.session.value == null) expired = result is AuthResult.Error && result.expired
                if (!error) {
                    expired = false
                    signedOut = false
                    if (result is AuthResult.Success && !result.session.recovery) {
                        success++
                        if (manifest == null || connection == Reachability.CHECKING) open = false
                    }
                    done()
                }
            } finally {
                busy = --running > 0
                if (!busy && verifyAgain) { verifyAgain = false; checkSession() }
                if (!busy && auth.session.value == null && !detached && connection != Reachability.READY) checkSession()
            }
        }
    }
}

private enum class Mode { LOGIN, CREATE, RESET, CONFIRM, INBOX, PROFILE, SETTINGS, NAME, PASSWORD, EMAIL, DELETE, RECOVERY, SESSIONS }

@Composable
private fun AccountInput(id: String, label: String, text: String, enabled: Boolean,
                         secret: Boolean = false, new: Boolean = false, email: Boolean = false,
                         hint: String = "", invalid: Boolean = false, update: (String) -> Unit) {
    var show by remember(id) { mutableStateOf(false) }
    val fill = LocalAutofill.current
    val tree = LocalAutofillTree.current
    val write by rememberUpdatedState(update)
    val node = remember(id, secret, new, email) {
        val types = when {
            email -> listOf(AutofillType.EmailAddress, AutofillType.Username)
            new -> listOf(AutofillType.NewPassword)
            secret -> listOf(AutofillType.Password)
            else -> emptyList()
        }
        AutofillNode(types, onFill = { write(it) })
    }
    DisposableEffect(node, tree) {
        if (secret || email) tree += node
        onDispose { tree.children.remove(node.id) }
    }
    val target = Modifier.fillMaxWidth().testTag(id).onGloballyPositioned {
        node.boundingBox = it.boundsInWindow()
    }.onFocusChanged {
        if (secret || email) {
            if (it.isFocused && node.boundingBox != null) fill?.requestAutofillForNode(node)
            else fill?.cancelAutofillForNode(node)
        }
    }
    OutlinedTextField(text, update, target, enabled = enabled, singleLine = true, isError = invalid,
        label = { Text(label) }, shape = MaterialTheme.shapes.large,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surface, unfocusedContainerColor = scheme.surface,
            errorContainerColor = scheme.surface, unfocusedBorderColor = scheme.outline,
            unfocusedLabelColor = scheme.onSurfaceVariant
        ),
        supportingText = if (hint.isEmpty()) null else ({ Text(hint, fontSize = 14.sp, lineHeight = 20.sp) }),
        visualTransformation = if (secret && !show) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = when {
            secret -> KeyboardType.Password
            email -> KeyboardType.Email
            else -> KeyboardType.Text
        }),
        trailingIcon = if (!secret) null else ({
            IconButton({ show = !show }) {
                Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (show) tr("Passwort verbergen", "Hide password") else tr("Passwort anzeigen", "Show password"))
            }
        }))
}

@Composable
private fun AccountConsent(label:String, tag:String, checked:Boolean, enabled:Boolean, change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().testTag(tag).heightIn(min=48.dp)
        .toggleable(checked, enabled=enabled, role=Role.Checkbox, onValueChange=change),
        verticalAlignment=Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange=null, enabled=enabled, modifier=Modifier.size(48.dp))
        Text(label,Modifier.weight(1f).padding(vertical=6.dp))
    }
}

@Composable
internal fun AccountPolicies() {
    var terms by rememberSaveable { mutableStateOf(false) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        PrivacyNotice()
        TextButton({ terms = true }) { Text(tr("Nutzungsbedingungen", "Terms of use")) }
    }
    if (terms) {
        val ctx = LocalContext.current
        val body = remember(ctx) { ctx.assets.open(tr("terms-de.txt","terms-en.txt")).bufferedReader().use { it.readText() } }
        AlertDialog(onDismissRequest = { terms = false }, title = { Text(tr("Nutzungsbedingungen", "Terms of use")) },
            text = { Text(body, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ terms = false }) { Text(tr("Schließen", "Close")) } })
    }
}

@Composable
fun Account(model: AccountModel, back: () -> Unit) {
    val context = LocalContext.current
    val session by model.auth.session.collectAsState()
    val waiting by model.auth.waiting.collectAsState()
    val retry by model.auth.canRetryRestore.collectAsState()
    val user = session
    val enabled = model.auth.isConfigured() && !model.busy
    val initial = when {
        user?.recovery == true -> Mode.RECOVERY
        user != null -> Mode.PROFILE
        waiting != null -> Mode.INBOX
        model.creating -> Mode.CREATE
        else -> Mode.LOGIN
    }
    var mode by remember(initial, user?.userId) { mutableStateOf(initial) }
    var email by remember(user?.userId, waiting) { mutableStateOf(waiting?.email.orEmpty()) }
    var secret by remember(mode, user?.userId) { mutableStateOf("") }
    var password by remember(mode, user?.userId) { mutableStateOf("") }
    var repeat by remember(mode, user?.userId) { mutableStateOf("") }
    var agreed by remember(mode, user?.userId) { mutableStateOf(false) }
    val wrongEmail = email.isNotEmpty() && (email.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches())
    val validEmail = email.isNotBlank() && !wrongEmail && email.trim().length <= 254
    val samePassword = mode == Mode.PASSWORD && password.isNotEmpty() && password == secret
    val passwordIssue = newPasswordIssue(password)
    val validPassword = passwordIssue == null && password == repeat && !samePassword
    val title = when (mode) {
        Mode.LOGIN -> when {
            model.expired -> tr("Sitzung abgelaufen", "Session expired")
            model.signedOut -> tr("Abgemeldet", "Signed out")
            else -> tr("Anmelden", "Sign in")
        }
        Mode.CREATE -> tr("Konto erstellen", "Create account")
        Mode.RESET -> tr("Passwort vergessen", "Forgot password")
        Mode.INBOX -> if (waiting?.path == "reset") tr("Postfach prüfen", "Check your inbox")
            else tr("E-Mail bestätigen", "Confirm your email")
        Mode.CONFIRM -> tr("Bestätigungslink anfordern", "Request confirmation link")
        Mode.SESSIONS -> tr("Andere Geräte abmelden", "Sign out other devices")
        Mode.RECOVERY -> tr("Neues Passwort", "New password")
        Mode.PROFILE -> tr("Mein Konto", "My account")
        Mode.SETTINGS -> tr("Kontoeinstellungen", "Account settings")
        Mode.NAME -> tr("Profil bearbeiten", "Edit profile")
        Mode.EMAIL -> tr("E-Mail ändern", "Change email")
        Mode.PASSWORD -> tr("Passwort ändern", "Change password")
        Mode.DELETE -> tr("Konto löschen", "Delete account")
    }
    fun switch(to: Mode) {
        if (model.busy) return
        model.message = ""
        model.signedOut = false
        model.expired = false
        mode = to
    }
    fun leave() {
        when (mode) {
            Mode.LOGIN, Mode.PROFILE, Mode.RECOVERY -> back()
            Mode.SETTINGS -> switch(Mode.PROFILE)
            Mode.NAME, Mode.PASSWORD, Mode.EMAIL, Mode.DELETE, Mode.SESSIONS -> switch(Mode.SETTINGS)
            else -> switch(Mode.LOGIN)
        }
    }
    // Keep typed and autofilled credentials out of screenshots and recent-app previews.
    val secure = secret.isNotEmpty() || password.isNotEmpty() || repeat.isNotEmpty()
    Dialog(::leave, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
        securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit)) {
        Surface(Modifier.fillMaxSize(), color = scheme.background) {
            val scroll = rememberScrollState()
            LaunchedEffect(mode, model.message) { scroll.scrollTo(0) }
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .wrapContentWidth().widthIn(max=600.dp).fillMaxWidth().verticalScroll(scroll)
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    RoundButton(Icons.Outlined.ChevronLeft, tr("Zurück", "Back"), ::leave)
                    Logo(markOnly=LocalDensity.current.fontScale>=1.4f)
                }
                Heading(title, 28)
                if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (model.message.isNotBlank()) Text(model.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (model.error) scheme.error else accent)
                if (!model.auth.isConfigured()) Detail(tr("Der Kontodienst ist in dieser Version nicht eingerichtet.",
                    "Account services aren't configured in this build."))
                if (retry) {
                    Detail(tr("Prüfe die Verbindung. Du kannst die Kontoprüfung fortsetzen, ohne einen neuen Link anzufordern.",
                        "Check your connection. You can resume account verification without requesting a new link."))
                    Action(tr("Verbindung erneut prüfen", "Retry connection"), true, enabled) {
                        model.run { restoreSession() }
                    }
                    if (mode == Mode.LOGIN) TextButton({
                        model.run(done = { model.signedOut = true }) { signOut() }
                    }, enabled = enabled) { Text(tr("Auf diesem Gerät abmelden", "Sign out on this device")) }
                }
                if (mode == Mode.CONFIRM) Detail(tr(
                    "Gib die Adresse deiner Registrierung ein. Wenn eine Bestätigung aussteht, erhältst du einen neuen Link.",
                    "Enter the email you registered with. If confirmation is pending, you'll receive a new link."))
                if (mode == Mode.LOGIN) Detail(tr("Melde dich mit deinem bestätigten Konto an, um deine Bibliothek zu öffnen.",
                    "Sign in with your verified account to open your library."))
                if (mode == Mode.CREATE) Detail(tr("Bestätige nach der Registrierung deine E-Mail-Adresse.",
                    "Verify your email address after signing up."))
                if (mode == Mode.RESET) Detail(tr("Wir schicken dir einen Link, wenn der Zugang dafür eingerichtet ist.",
                    "If your account is eligible, we'll send you a reset link."))
                if (mode == Mode.DELETE) {
                    Detail(tr("Konto, Einstellungen, Kontingente, KI-Vorgänge und Meldungen werden endgültig gelöscht. Gespeicherte Schriften und Dokumente im Konto werden auf allen Geräten entfernt. Lokale Kopien bleiben gesperrt. Für Anbieterprotokolle gelten eigene Fristen.",
                        "Your account, settings, quotas, AI runs and reports will be deleted permanently. Saved handwriting and documents are deleted from the account on all devices. Local copies remain locked. Providers have separate log retention periods."))
                    Detail(tr("Ein Google-Play-Abo musst du zusätzlich bei Google Play kündigen.",
                        "Cancel any Google Play subscription separately in Google Play."))
                }
                if (mode in setOf(Mode.EMAIL, Mode.PASSWORD, Mode.DELETE)) {
                    Text(user?.email.orEmpty())
                    Detail(tr("Bestätige deine Identität erneut.", "Confirm your identity again."))
                }
                if (mode in setOf(Mode.LOGIN, Mode.CREATE, Mode.RESET, Mode.EMAIL, Mode.CONFIRM)) {
                    AccountInput("email", if (mode == Mode.EMAIL) tr("Neue E-Mail", "New email") else tr("E-Mail", "Email"),
                        email, enabled, email = true, invalid = wrongEmail,
                        hint = if (wrongEmail) tr("Gültige E-Mail-Adresse eingeben", "Enter a valid email address") else "") { email = it.trim() }
                }
                if (mode == Mode.LOGIN || (mode in setOf(Mode.EMAIL, Mode.PASSWORD, Mode.DELETE) && user?.google != true)) {
                    AccountInput("current", if (mode == Mode.LOGIN) tr("Passwort", "Password") else tr("Aktuelles Passwort", "Current password"),
                        secret, enabled, secret = true) { secret = it }
                }
                if (mode in setOf(Mode.CREATE, Mode.RECOVERY, Mode.PASSWORD)) {
                    val hint = when {
                        samePassword -> tr("Wähle ein anderes Passwort als bisher.", "Choose a different password.")
                        passwordIssue == PasswordIssue.TOO_LONG -> tr(
                            "Kürze dein Passwort auf höchstens 72 UTF-8-Bytes. Emojis brauchen mehrere Bytes.",
                            "Shorten your password to 72 UTF-8 bytes or less. Emoji take several bytes.")
                        passwordIssue == PasswordIssue.INVALID_UNICODE -> tr(
                            "Gib das Passwort erneut ein. Ein Zeichen ist unvollständig.",
                            "Re-enter your password. A character is incomplete.")
                        else -> tr("Mindestens 8 Zeichen, höchstens 72 UTF-8-Bytes", "At least 8 characters, up to 72 UTF-8 bytes")
                    }
                    AccountInput("password", tr("Neues Passwort", "New password"), password, enabled, secret = true, new = true,
                        hint = hint, invalid = samePassword || (password.isNotEmpty() && passwordIssue != null)) { password = it }
                    val mismatch = repeat.isNotEmpty() && repeat != password
                    AccountInput("repeat", tr("Passwort wiederholen", "Repeat password"), repeat, enabled, secret = true, new = true,
                        invalid = mismatch, hint = if (mismatch) tr("Passwörter stimmen nicht überein.", "Passwords don't match.") else "") { repeat = it }
                }
                when (mode) {
                    Mode.LOGIN -> {
                        Action(tr("Anmelden","Sign in"), true, enabled && validEmail && secret.isNotEmpty()) {
                            val value = secret
                            secret = ""
                            model.run { signIn(email, value) }
                        }
                        if (GoogleLogin.enabled) {
                            AccountConsent(tr("Bei der ersten Google-Anmeldung entsteht ein Konto. Ich akzeptiere die Nutzungsbedingungen und habe die Datenschutzhinweise gelesen.",
                                "First Google sign-in creates an account. I accept the terms and have read the privacy policy."),
                                "googleConsent",agreed,enabled) { agreed=it }
                            GoogleLoginButton(enabled && agreed) { activity -> model.run { signInGoogle(activity) } }
                        }
                        Action(tr("Konto erstellen", "Create account"), enabled = enabled) { switch(Mode.CREATE) }
                        TextButton({ switch(Mode.RESET) }, enabled = enabled) { Text(tr("Passwort vergessen?", "Forgot password?")) }
                        TextButton({ switch(Mode.CONFIRM) }, Modifier.heightIn(min = 52.dp), enabled = enabled) {
                            Text(tr("Bestätigungslink fehlt?", "Missing confirmation link?"))
                        }
                        AccountPolicies()
                    }
                    Mode.CREATE -> {
                        AccountConsent(tr("Ich akzeptiere die Nutzungsbedingungen und habe die Datenschutzhinweise gelesen.",
                            "I accept the terms of use and have read the privacy policy."),"agree",agreed,enabled) { agreed=it }
                        AccountPolicies()
                        Action(title, true, enabled && validEmail && validPassword && agreed) {
                            val value = password
                            password = ""; repeat = ""
                            model.run(done = { if (model.auth.waiting.value != null) mode = Mode.INBOX }) { register(email, value, "") }
                        }
                    }
                    Mode.CONFIRM -> Action(tr("Link anfordern","Send link"), true, enabled && validEmail) {
                        model.run(done = { mode = Mode.INBOX }) { resendConfirmation(email) }
                    }
                    Mode.RESET -> Action(tr("Link anfordern","Send link"), true, enabled && validEmail) {
                        model.run(done = { mode = Mode.INBOX }) { requestPasswordReset(email) }
                    }
                    Mode.INBOX -> if (waiting?.exchanged == null) {
                        Text(waiting?.email.orEmpty())
                        Detail(if(waiting?.path=="reset")
                            tr("Öffne den neuesten Link auf diesem Gerät und wähle ein neues Passwort.",
                                "Open the latest link on this device to choose a new password.")
                            else tr("Öffne den neuesten Link. Schon auf einem anderen Gerät bestätigt? Melde dich hier an.",
                                "Open the latest link. Already confirmed on another device? Sign in here."))
                        Action(tr("E-Mail-App öffnen", "Open email app"), true) {
                            runCatching { context.startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)) }
                                .onFailure { model.message = tr("Öffne dein Postfach im Browser.", "Open your inbox in your browser.") }
                        }
                        val pending = waiting
                        if (pending != null) {
                            var left by remember(pending) { mutableLongStateOf(60) }
                            LaunchedEffect(pending) {
                                do {
                                    left = (pending.created + 60 - System.currentTimeMillis() / 1000).coerceIn(0,60)
                                    delay(1000)
                                } while (left > 0)
                            }
                            Action(tr("Erneut senden","Resend") + if (left > 0) " · $left s" else "", enabled = enabled && left == 0L) {
                                model.run { if (pending.path == "reset") requestPasswordReset(pending.email) else resendConfirmation() }
                            }
                            TextButton({ switch(if (pending.path == "reset") Mode.RESET else Mode.CONFIRM) }) {
                                Text(tr("E-Mail-Adresse korrigieren", "Correct email address"))
                            }
                        }
                    }
                    Mode.SESSIONS -> {
                        Detail(tr("Du bleibst hier angemeldet. Andere Geräte können ihre Sitzung nicht mehr verlängern. Lokale Dateien bleiben erhalten.",
                            "You'll stay signed in here. Other devices won't be able to renew their sessions. Local files stay on those devices."))
                        Action(title, true, enabled) {
                            model.run(done = { mode = Mode.PROFILE }) { signOutOthers() }
                        }
                    }
                    Mode.RECOVERY -> Action(tr("Passwort speichern", "Save password"), true, enabled && validPassword) {
                        val value = password
                        password = ""; repeat = ""
                        model.run { changePassword(value) }
                    }
                    Mode.PROFILE -> {
                        if (!user?.displayName.isNullOrBlank()) Heading(user?.displayName.orEmpty(), 22)
                        Text(user?.email.orEmpty())
                        Detail(if (waiting?.path == "email" && !user?.email.equals(waiting?.email, true)) tr("Bestätigung in beiden Postfächern ausstehend.", "Waiting for both email confirmations.")
                            else tr("E-Mail bestätigt", "Email verified"))
                        Surface(shape = panel, color = scheme.surface) {
                            Option(Icons.Outlined.Settings, tr("Kontoeinstellungen", "Account settings"),
                                tr("Profil, Sicherheit und Sprache", "Profile, security and language")) { switch(Mode.SETTINGS) }
                        }
                        Detail(tr("Nur dieses Konto kann seine Bibliothek öffnen. Melde dich auf allen Geräten mit demselben Konto an.",
                            "Only this account can open its library. Sign in with the same account on all your devices."))
                        Action(tr("Zurück zur App", "Back to app"), true, onClick = back)
                    }
                    Mode.SETTINGS -> {
                        Surface(shape = panel, color = scheme.surface) {
                            Column {
                                Option(Icons.Outlined.PersonOutline, tr("Profil bearbeiten","Edit profile")) { switch(Mode.NAME) }
                                Option(Icons.Outlined.Lock, tr("Passwort ändern","Change password")) { switch(Mode.PASSWORD) }
                                Option(Icons.Outlined.Email, tr("E-Mail ändern","Change email")) { email = ""; switch(Mode.EMAIL) }
                                Option(Icons.Outlined.Devices, tr("Andere Geräte abmelden","Sign out other devices")) { switch(Mode.SESSIONS) }
                            }
                        }
                        LanguagePicker()
                        AccountPolicies()
                        Option(Icons.Outlined.DeleteOutline, tr("Konto löschen","Delete account"), tint = scheme.error) { switch(Mode.DELETE) }
                    }
                    Mode.NAME -> {
                        var name by remember { mutableStateOf(user?.displayName.orEmpty()) }
                        var lang by remember { mutableStateOf(user?.language?.takeIf { it in setOf("de","en") } ?: AppLanguage.current) }
                        AccountInput("name", tr("Anzeigename", "Display name"), name, enabled) { name = it.take(60) }
                        Detail(tr("Sprache für Konto-E-Mails", "Account email language"))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("de" to "Deutsch", "en" to "English").forEach { (code,label) ->
                                FilterChip(lang == code, { lang = code }, label = { Text(label) })
                            }
                        }
                        Action(tr("Profil speichern", "Save profile"), true, enabled) {
                            model.run(done = { mode = Mode.PROFILE }) { updateProfile(name, lang) }
                        }
                    }
                    Mode.PASSWORD, Mode.EMAIL, Mode.DELETE -> {
                        val action = when(mode) {
                            Mode.EMAIL -> Change.EMAIL
                            Mode.DELETE -> Change.DELETE
                            else -> Change.PASSWORD
                        }
                        val valid = when(action) {
                            Change.EMAIL -> validEmail && !email.equals(user?.email, true)
                            Change.PASSWORD -> validPassword
                            Change.DELETE -> agreed
                        }
                        if (action == Change.DELETE) AccountConsent(
                            tr("Ich möchte dieses Konto endgültig löschen.", "I want to delete this account permanently."),
                            "confirmDelete",agreed,enabled) { agreed=it }
                        fun submit(activity: android.content.Context? = null) {
                            val value = if (action == Change.EMAIL) email else password
                            val current = secret
                            secret = ""; password = ""; repeat = ""
                            model.run(done = {
                                if (action == Change.DELETE) model.signedOut = true else mode = Mode.PROFILE
                            }) { change(action, current, value, activity) }
                        }
                        if (user?.google == true || user?.linkedGoogle == true && GoogleLogin.enabled) {
                            if (action == Change.DELETE) Detail(tr("Mit der Google-Bestätigung löschst du das Konto endgültig.",
                                "Confirming with Google permanently deletes this account."))
                            if (GoogleLogin.enabled) GoogleLoginButton(enabled && valid) { submit(it) }
                            else Detail(tr("Google-Anmeldung in dieser Version nicht verfügbar.", "Google sign-in is unavailable in this build."))
                        }
                        if (user?.google != true) {
                            val label = if (action == Change.DELETE) tr("Endgültig löschen","Delete permanently") else title
                            Button({ submit() }, Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                enabled = enabled && valid && secret.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = if (action == Change.DELETE) scheme.error else accent)) { Text(label) }
                        }
                    }
                }
                if (mode == Mode.INBOX && waiting != null) {
                    TextButton({ model.run(done = { mode = Mode.LOGIN }) { cancelLink() } }, enabled = enabled) {
                        Text(tr("Anfrage auf diesem Gerät verwerfen", "Discard request on this device"))
                    }
                }
                if (mode in setOf(Mode.CREATE, Mode.RESET, Mode.INBOX, Mode.CONFIRM)) TextButton({ switch(Mode.LOGIN) }) {
                    Text(tr("Zur Anmeldung","Back to sign in"))
                }
                if (mode == Mode.PROFILE || mode == Mode.RECOVERY) Action(tr("Abmelden","Sign out"), enabled = enabled) {
                    model.run(done = { model.signedOut = true }) { signOut() }
                }
            }
        }
    }
}
