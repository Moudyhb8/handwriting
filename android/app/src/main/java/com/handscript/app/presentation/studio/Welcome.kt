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
fun Welcome(onPersonal: ()->Unit,onGuest: ()->Unit) {
    val light=!isSystemInDarkTheme()
    val wash=if(light) listOf(Color(0xfff8faff),Color(0xffe6ebff),Color(0xfff6f7fc),Color.White)
        else listOf(Color(0xff101426),Color(0xff252945),Color(0xff12141e),Color(0xff101118))
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(wash)).safeDrawingPadding(),contentAlignment=Alignment.TopCenter) {
        val h=maxHeight
        Column(Modifier.widthIn(max=530.dp).verticalScroll(rememberScrollState()).heightIn(min=h)
            .padding(horizontal=28.dp,vertical=24.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.SpaceBetween) {
            Logo()
            Stationery(Modifier.fillMaxWidth().height((h*.30f).coerceIn(105.dp,280.dp)))
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Text(tr("Deine PDF.","Your PDF."),fontSize=36.sp,lineHeight=41.sp,fontWeight=FontWeight.Bold,
                    letterSpacing=(-1.5).sp,textAlign=TextAlign.Center)
                Text(tr("Deine Schrift.","Your handwriting."),fontSize=32.sp,lineHeight=38.sp,fontWeight=FontWeight.Bold,
                    letterSpacing=(-1.5).sp,textAlign=TextAlign.Center,color=accent)
                Spacer(Modifier.height(14.dp))
                Text(tr("Aus einer getippten PDF wird eine neue PDF in deiner Handschrift. Dafür brauchst du eine Schriftprobe.",
                    "Use a handwriting sample to turn a typed PDF into a new PDF in your handwriting."),
                    color=muted,textAlign=TextAlign.Center,fontSize=16.sp,lineHeight=23.sp)
            }
            Column(Modifier.padding(top=22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Action(tr("Ohne Anmeldung starten","Start without signing in"),true,icon=Icons.AutoMirrored.Outlined.ArrowForward,onClick=onGuest)
                ExampleSheet()
                TextButton(onClick=onPersonal,modifier=Modifier.heightIn(min=52.dp)) {
                    Text(tr("Anzeigenamen festlegen","Set a display name"),fontSize=15.sp)
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun Personal(startName: String,first: Boolean,back: ()->Unit,done: (String)->Unit,account: (()->Unit)?) {
    val context=LocalContext.current
    val keyguard=context.getSystemService(KeyguardManager::class.java)
    var name by rememberSaveable { mutableStateOf(startName) }
    var cancelled by remember { mutableStateOf(false) }
    val confirm=rememberLauncherForActivityResult(StartActivityForResult()) {
        if (it.resultCode==Activity.RESULT_OK) done(name.trim()) else cancelled=true
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement=Arrangement.spacedBy(18.dp)) {
        RoundButton(Icons.Outlined.ChevronLeft,tr("Zurück","Back"),back)
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(76.dp).background(blueGradient,CircleShape),contentAlignment=Alignment.Center) {
            if (name.isBlank()) Icon(Icons.Outlined.PersonOutline,null,Modifier.size(42.dp),Color.White)
            else Text(name.trim().first().uppercase(),fontWeight=FontWeight.SemiBold,fontSize=32.sp,color=Color.White)
        }
        Heading(if (first) tr("Willkommen","Welcome") else tr("Mein Profil","My profile"))
        Detail(tr("Wie dürfen wir dich nennen? Dein Name bleibt auf diesem Gerät.",
            "What should we call you? Your name stays on this device."))
        TextField(name,{name=it.take(30)},Modifier.fillMaxWidth(),singleLine=true,
            placeholder={Text(tr("Vorname","First name"))},shape=RoundedCornerShape(18.dp),
            keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Words),
            colors=TextFieldDefaults.colors(focusedContainerColor=scheme.surface,unfocusedContainerColor=scheme.surface,
                focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent))
        val secure=keyguard.isDeviceSecure
        if(secure) Detail(tr("Zur lokalen Anmeldung bestätigst du deine Gerätesperre.","Confirm your screen lock to sign in locally."))
        else Detail(tr("Ohne Gerätesperre wird nur der Name gespeichert. Du brauchst kein Online-Konto.",
            "Without a screen lock, only your name is saved. No online account is needed."))
        if(cancelled) Text(tr("Anmeldung abgebrochen.","Sign-in cancelled."),color=scheme.error)
        Action(if(secure) tr("Lokal anmelden","Sign in locally") else tr("Profil verwenden","Use profile"),true,name.isNotBlank()) {
            if(secure) {
                val request=keyguard.createConfirmDeviceCredentialIntent("Handwriting",tr("Gerät bestätigen","Confirm device"))
                if(request!=null) confirm.launch(request) else cancelled=true
            } else done(name.trim())
        }
        LanguagePicker()
        PrivacyNotice()
        if(account!=null) Action(tr("Online-Konto","Online account"),false,true,onClick=account)
        if(!first) {
            if(startName.isNotBlank()) TextButton({done("")}) { Text(tr("Namen entfernen","Remove name")) }
            Detail(if(com.handscript.app.BuildConfig.HW_LUNA) tr(
                "Deine Profile und Dokumente sind lokal gespeichert. Nur für Luna werden freigegebene Inhalte übertragen. Das Profil ist keine Zugriffssperre.",
                "Profiles and documents are stored locally. Only approved content is sent for Luna. A profile is not an access lock.")
                else tr("Alle Dokumente und Schriften gehören zu diesem Gerät. Das Profil ist keine Zugriffssperre.",
                "Documents and samples belong to this device. The profile does not restrict access."))
        }
    }
}

@Composable
private fun LanguagePicker() {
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
        Detail(tr("PDF-Inhalte bleiben in ihrer Sprache. Bei unklarer Aufgabensprache gilt die App-Sprache.",
            "PDF content keeps its original language. If a worksheet’s language is unclear, solutions use the app language."))
    }
}

@Composable
private fun PrivacyNotice() {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({open=true}) { Text(tr("Datenschutz","Privacy policy")) }
    if(open) {
        val ctx=LocalContext.current
        val file=if(com.handscript.app.BuildConfig.HW_LUNA) tr("luna-de.txt","luna-en.txt") else tr("privacy-de.txt","privacy-en.txt")
        val body=remember(file) { ctx.assets.open(file).bufferedReader().use { it.readText() } }
        AlertDialog(onDismissRequest={open=false},title={Text(tr("Datenschutz","Privacy policy"))},
            text={Text(body,Modifier.verticalScroll(rememberScrollState()))},
            confirmButton={TextButton({open=false}) { Text(tr("Schließen","Close")) }})
    }
}
