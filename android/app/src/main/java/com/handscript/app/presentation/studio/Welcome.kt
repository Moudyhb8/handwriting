@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.handscript.app.i18n.AppLanguage

@Composable
fun Welcome(account: (() -> Unit)?, create: (() -> Unit)? = account) {
    val wash = Brush.verticalGradient(listOf(
        scheme.background, lerp(scheme.background, scheme.primaryContainer, .52f), scheme.background
    ))
    BoxWithConstraints(
        Modifier.fillMaxSize().background(wash).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val height = maxHeight
        val scale = LocalDensity.current.fontScale
        val wide = maxWidth >= 760.dp && scale < 1.4f
        val short = height < 520.dp || scale >= 1.5f
        val inset = if (maxWidth < 360.dp) 16.dp else 22.dp
        val markOnly = maxWidth < 160.dp + (140 * scale).dp
        Column(
            Modifier.widthIn(max = if (wide) 988.dp else 520.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).heightIn(min = height)
                .padding(horizontal = inset, vertical = if (short) 6.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Logo(markOnly)
                WelcomeLanguage()
            }
            if (wide) {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Stationery(Modifier.weight(1f).aspectRatio(340f / 256f))
                    WelcomeActions(account, create, short, Modifier.weight(1f))
                }
            } else {
                Column(Modifier.padding(vertical = if (short) 12.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    if (!short) Stationery(Modifier.fillMaxWidth().height((height * .32f).coerceAtMost(290.dp)))
                    WelcomeActions(account, create, short, Modifier.fillMaxWidth())
                }
            }
            Box(Modifier.widthIn(max = 440.dp)) { AccountPolicies() }
        }
    }
}

@Composable
private fun WelcomeActions(account: (() -> Unit)?, create: (() -> Unit)?, short: Boolean, modifier: Modifier) {
    val size = if (short) 26 else 34
    val ink = accent
    val title = tr("Deine PDFs in deiner Handschrift", "Your PDFs in your handwriting")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(buildAnnotatedString {
            append(title)
            addStyle(SpanStyle(color = ink), title.lastIndexOf(' ') + 1, title.length)
        }, Modifier.semantics { heading() }, color = scheme.onBackground,
            style = MaterialTheme.typography.headlineMedium.copy(lineBreak = LineBreak.Heading),
            fontSize = size.sp, lineHeight = (size + 7).sp, letterSpacing = (-.8).sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(if (short) 18.dp else 32.dp))
        if (account != null && create != null) {
            Action(tr("Konto erstellen", "Create account"), true,
                icon = Icons.AutoMirrored.Outlined.ArrowForward, onClick = create)
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = account, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(tr("Ich habe schon ein Konto – Anmelden", "I already have an account – Sign in"),
                    textAlign = TextAlign.Center, fontSize = 16.sp, lineHeight = 22.sp)
            }
        } else {
            Detail(tr("Der Kontodienst ist in dieser Version nicht eingerichtet. Ohne Anmeldung bleiben die App und der PDF-Export gesperrt.",
                "Account services aren't configured in this build. The app and PDF export stay locked until you sign in."))
        }
    }
}

@Composable
private fun WelcomeLanguage() {
    val activity = LocalActivity.current ?: return
    var expanded by remember { mutableStateOf(false) }
    val choice = remember(activity, expanded) { AppLanguage.preference(activity) }
    Box {
        TextButton(onClick = { expanded = true }, modifier = Modifier.heightIn(min = 48.dp),
            colors = ButtonDefaults.textButtonColors(containerColor = scheme.surface, contentColor = scheme.onSurface)) {
            Icon(Icons.Outlined.Language, tr("App-Sprache", "App language"), Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (AppLanguage.german) "DE" else "EN", fontWeight = FontWeight.SemiBold)
            Icon(Icons.Outlined.ExpandMore, null, Modifier.size(20.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("" to tr("Gerätesprache", "Device language"), "de" to "Deutsch", "en" to "English")
                .forEach { (tag, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).semantics { selected = choice == tag },
                        trailingIcon = { if (choice == tag) Icon(Icons.Outlined.Check, null, tint = accent) },
                        onClick = {
                            expanded = false
                            AppLanguage.select(activity, tag)
                        }
                    )
                }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun Personal(startName: String,back: ()->Unit,done: (String)->Unit,account: (()->Unit)?) {
    val context=LocalContext.current
    val keyguard=context.getSystemService(KeyguardManager::class.java)
    var name by rememberSaveable { mutableStateOf(startName) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var cancelled by remember { mutableStateOf(false) }
    fun closeEditor() {
        name=startName
        cancelled=false
        editing=false
    }
    BackHandler(enabled=editing) { closeEditor() }
    val confirm=rememberLauncherForActivityResult(StartActivityForResult()) {
        if (it.resultCode==Activity.RESULT_OK) done(name.trim()) else cancelled=true
    }
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter) {
        PageColumn {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                RoundButton(Icons.Outlined.ChevronLeft,tr("Zurück","Back")) { if(editing) closeEditor() else back() }
                Heading(if(editing) tr("Anzeigename","Display name") else tr("Mein Profil","My profile"),26)
            }
            if(editing) {
                val secure=keyguard.isDeviceSecure
                OutlinedTextField(name,{name=it.take(30)},Modifier.fillMaxWidth(),singleLine=true,
                    label={Text(tr("Anzeigename","Display name"))},shape=RoundedCornerShape(16.dp),
                    keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Words))
                Detail(tr("Der Name erscheint nur auf diesem Gerät. Er schützt deine Dateien nicht.",
                    "This name only appears on this device. It doesn’t lock your files."))
                if(secure) Detail(tr("Zum Speichern bestätigst du deine Gerätesperre.","Confirm your screen lock to save."))
                if(cancelled) Text(tr("Bestätigung abgebrochen.","Confirmation cancelled."),color=scheme.error)
                Action(tr("Namen speichern","Save name"),true,name.isNotBlank() && name.trim()!=startName) {
                    if(secure) {
                        val request=keyguard.createConfirmDeviceCredentialIntent("Handwriting",tr("Gerät bestätigen","Confirm device"))
                        if(request!=null) confirm.launch(request) else cancelled=true
                    } else done(name.trim())
                }
                if(startName.isNotBlank()) TextButton({done("")}) { Text(tr("Namen entfernen","Remove name")) }
            } else {
                Group {
                    Option(Icons.Outlined.PersonOutline,
                        if(startName.isBlank()) tr("Anzeigenamen festlegen","Set a display name") else tr("Namen ändern","Change name"),
                        startName.ifEmpty { tr("Optional · nur auf diesem Gerät","Optional · on this device only") }) { editing=true }
                    if(account!=null) {
                        Rule()
                        Option(Icons.Outlined.AccountCircle,tr("Online-Konto","Online account"),onClick=account)
                    }
                }
                LanguagePicker()
                Detail(tr("Profile und Textlösungen werden mit deinem Konto abgeglichen. PDFs mit Originalhintergrund bleiben derzeit auf diesem Gerät. Nur bestätigte Inhalte gehen an OpenAI.",
                    "Profiles and text solutions sync with your account. PDFs with original backgrounds currently stay on this device. Only approved content goes to OpenAI."))
                PrivacyNotice()
            }
        }
    }
}

@Composable
internal fun LanguagePicker() {
    val activity = LocalActivity.current ?: return
    var choice by remember { mutableStateOf(AppLanguage.preference(activity)) }
    Column {
        SectionTitle(tr("App-Sprache", "App language"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("" to tr("Gerätesprache", "Device language"),
                "de" to tr("Deutsch", "German"), "en" to tr("Englisch", "English")).forEach { (tag, title) ->
                FilterChip(selected = tag == choice, onClick = {
                    choice = tag
                    AppLanguage.select(activity, tag)
                }, label = { Text(title) }, shape = CircleShape)
            }
        }

    }
}

@Composable
internal fun PrivacyNotice() {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({open=true}) { Text(tr("Datenschutz","Privacy policy")) }
    if(open) {
        val ctx=LocalContext.current
        val file = when {
            com.handscript.app.BuildConfig.HW_LUNA -> tr("luna-de.txt","luna-en.txt")
            com.handscript.app.BuildConfig.HW_AUTH -> tr("account-de.txt","account-en.txt")
            else -> tr("privacy-de.txt","privacy-en.txt")
        }
        val body=remember(file) { ctx.assets.open(file).bufferedReader().use { it.readText() } }
        AlertDialog(onDismissRequest={open=false},title={Text(tr("Datenschutz","Privacy policy"))},
            text={Text(body,Modifier.verticalScroll(rememberScrollState()))},
            confirmButton={TextButton({open=false}) { Text(tr("Schließen","Close")) }})
    }
}
