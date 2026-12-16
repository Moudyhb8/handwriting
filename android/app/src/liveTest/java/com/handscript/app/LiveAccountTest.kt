package com.handscript.app

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.handscript.app.auth.*
import com.handscript.app.presentation.studio.AccountModel
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.UUID

/** Two separate instrumentation invocations with a process stop in between. */
class LiveAccountTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val origin = "https://localhost:55443"
    private val callback = "com.handscript.app.debug.auth://callback/"
    private val model by lazy {
        check(BuildConfig.DEBUG && BuildConfig.SUPABASE_URL == origin)
        ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java] }
    }

    private fun follow(link: String) {
        val account = model
        val before = account.message
        ui.runOnUiThread {
            ui.activity.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(link))
                .setPackage(ui.activity.packageName).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }
        ui.waitUntil(15000) { !account.busy && account.message.isNotEmpty() && account.message!=before }
    }

    private fun mail(email: String, kind: String): String {
        val request = Request.Builder().url("$origin/mail/$kind").post(email.toRequestBody()).build()
        return OkHttpClient().newCall(request).execute().use {
            check(it.isSuccessful)
            it.body!!.string().also { uri -> check(uri.startsWith(callback)) }
        }
    }

    @Test fun create() = runBlocking {
        val account = model
        val email = UUID.randomUUID().toString()+"@example.com"
        assertTrue(account.auth.register(email, UUID.randomUUID().toString(), "") is AuthResult.Notice)
        val link = mail(email,"signup")
        follow(callback+"confirm?error=access_denied&error_code=otp_expired")
        assertTrue(account.error)
        follow(link)
        assertFalse(account.message,account.error)
        assertTrue(account.auth.currentSession()?.email==email)
        follow(link)
        assertTrue(account.error)
    }

    @Test fun resumeAndDelete() = runBlocking {
        val account = model
        ui.waitUntil(15000) { account.auth.currentSession()!=null && !account.busy }
        val auth = account.auth
        val email = requireNotNull(auth.currentSession()).email
        check(email.endsWith("@example.com"))
        assertTrue(auth.signOut() is AuthResult.Notice)
        assertTrue(auth.requestPasswordReset(email) is AuthResult.Notice)
        val link = mail(email,"recovery")
        follow(callback+"reset?error=access_denied&error_code=otp_expired")
        assertTrue(account.error)
        follow(link)
        assertTrue(account.message,auth.session.value?.recovery==true)
        val password = UUID.randomUUID().toString()
        assertTrue(auth.changePassword(password) is AuthResult.Notice)
        assertTrue(auth.signOut() is AuthResult.Notice)
        assertTrue(auth.signIn(email,password) is AuthResult.Success)
        assertTrue(auth.deleteAccount() is AuthResult.Notice)
        assertNull(auth.currentSession())
        assertTrue(auth.signIn(email,password) is AuthResult.Error)
    }
}
