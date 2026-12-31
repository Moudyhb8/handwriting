package com.handscript.app

import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.presentation.studio.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Rule
import org.junit.Test

internal const val PREVIEW_ORIGIN = "https://localhost:56343"
internal const val PREVIEW_CALLBACK = "com.handscript.app.authpreview.auth://callback/"
internal fun synthetic() = "auth02-" + UUID.randomUUID().toString().take(12) + "@example.com"
internal fun mailLink(email: String, kind: String): Uri {
    check(BuildConfig.DEBUG && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
    val request = Request.Builder().url("$PREVIEW_ORIGIN/mail/$kind").post(email.toRequestBody()).build()
    return OkHttpClient().newCall(request).execute().use {
        check(it.isSuccessful)
        val link = it.body!!.string()
        check(link.startsWith(PREVIEW_CALLBACK))
        Uri.parse(link)
    }
}

internal fun fixture(name: String): Uri {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val ctx = instrumentation.targetContext
    val target = File(File(ctx.cacheDir,"exports").apply { mkdirs() }, name)
    instrumentation.context.assets.open(name).use { input -> target.outputStream().use { input.copyTo(it) } }
    return FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",target)
}

internal fun previewStudio(activity: MainActivity): StudioModel {
    check(activity.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
    return verifiedStudio(activity)
}

internal suspend fun localProfile(studio: StudioModel): HandwritingProfile {
    val samples = PdfInput(InstrumentationRegistry.getInstrumentation().targetContext)
        .samples(fixture("demo-accept.pdf")) { _, _ -> }
    val profile = studio.store.save(HandwritingProfile.create("Auth Preview").addSamples(samples.mapNotNull { it.glyph }))
    check(profile.glyphs.isNotEmpty())
    studio.store.setActiveAsync(profile.id)
    return profile
}

/** Runs against the snapshot BEFORE install -r, then against the upgraded APK. */
class PreviewUpdateTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val auth by lazy { ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java].auth } }
    private val studio by lazy { ui.runOnIdle { previewStudio(ui.activity) } }

    @Test fun before() = runBlocking {
        check(ui.activity.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
        val email = synthetic()
        check(auth.register(email, UUID.randomUUID().toString(), "") is AuthResult.Notice)
        check(auth.complete(mailLink(email,"signup")) is AuthResult.Success)
        val profile = localProfile(studio)
        for (i in 1..2) {
            var persisted = false
            ui.runOnIdle {
                studio.draft.value = Draft("preview-$i",DocumentContent(title="Preview $i",body="abc"),profile)
                studio.save { persisted=true }
            }
            ui.waitUntil(20000) { persisted }
        }
        check(auth.currentSession()?.email == email)
    }

    @Test fun after() = runBlocking {
        val repository = auth
        ui.waitUntil(20000) { repository.currentAccess() != null }
        val model = studio
        check(repository.currentSession()!!.email.matches(Regex("auth02-[a-z0-9-]+@example.com")))
        for (i in 1..2) {
            var loaded = false
            ui.runOnIdle { model.open("preview-$i") { loaded = true } }
            ui.waitUntil(20000) { loaded }
            val draft = requireNotNull(studio.draft.value)
            check(draft.profile.name == "Auth Preview" && draft.profile.glyphs.isNotEmpty())
            check(draft.doc.title == "Preview $i" && draft.doc.body == "abc")
        }
        check(repository.signOut() is AuthResult.Notice)
    }
}
