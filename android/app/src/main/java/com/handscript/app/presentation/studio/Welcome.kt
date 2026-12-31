@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.handscript.app.presentation.studio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.navigation.compose.*
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.*
import kotlinx.coroutines.flow.MutableStateFlow

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.handscript.app.data.model.DocumentContent

import android.app.KeyguardManager
import android.app.Activity
import com.handscript.app.i18n.AppLanguage
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization

@Composable
fun Welcome(account: (() -> Unit)?) {
    val wash=if(!isSystemInDarkTheme()) listOf(Color(0xfff8faff),Color(0xffe6ebff),Color.White)
        else listOf(Color(0xff101426),Color(0xff252945),Color(0xff101118))
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(wash)).safeDrawingPadding(),
        contentAlignment=Alignment.TopCenter) {
        val h=maxHeight
        val scale=LocalDensity.current.fontScale
        val short=h<510.dp || scale>=1.5f
        Column(Modifier.widthIn(max=500.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min=h)
            .padding(horizontal=22.dp,vertical=18.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.SpaceBetween) {
            if(!short) {
                Logo()
                Stationery(Modifier.fillMaxWidth().height((h*.32f).coerceIn(100.dp,265.dp)))
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Text(tr("Deine PDF.","Your PDF."),fontSize=if(short) 25.sp else 36.sp,
                    lineHeight=if(short) 30.sp else 42.sp,fontWeight=FontWeight.Bold,
                    letterSpacing=(-1).sp,textAlign=TextAlign.Center)
                Text(tr("Deine Schrift.","Your handwriting."),fontSize=if(short) 25.sp else 32.sp,
                    lineHeight=if(short) 30.sp else 38.sp,fontWeight=FontWeight.Bold,
                    letterSpacing=(-1).sp,textAlign=TextAlign.Center,color=accent)
                Spacer(Modifier.height(12.dp))
                Text(tr("Mit einer Schriftprobe verwandelst du getippten Text in eine handgeschriebene PDF.",
                    "Use a sample of your writing to turn typed text into a handwritten PDF."),
                    color=muted,textAlign=TextAlign.Center,fontSize=16.sp,lineHeight=23.sp)
            }
            Column(Modifier.padding(top=20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                if (account != null) {
                    Detail(tr("Melde dich mit einem bestätigten Konto an, um HANDWRITING zu verwenden.",
                        "Sign in with a verified account to use HANDWRITING."))
                    Spacer(Modifier.height(12.dp))
                    Action(tr("Online-Konto", "Online account"),true,
                        icon=Icons.AutoMirrored.Outlined.ArrowForward,onClick=account)
                } else Detail(tr("Der Kontodienst ist in dieser Version nicht eingerichtet. Ohne Anmeldung bleiben die App und der PDF-Export gesperrt.",
                    "Account services aren't configured in this build. The app and PDF export stay locked until you sign in."))
                AccountPolicies()
                LanguagePicker()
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
                Detail(if(com.handscript.app.BuildConfig.HW_LUNA) tr(
                    "Dokumente und Schriften bleiben auf diesem Gerät. Luna erhält nur freigegebene Inhalte.",
                    "Documents and handwriting stay on this device. Luna only receives content you approve.")
                    else tr("Dokumente und Schriften bleiben auf diesem Gerät.",
                            "Documents and handwriting stay on this device."))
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
