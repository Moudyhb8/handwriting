package com.handscript.app

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.ai.remote.*
import com.handscript.app.auth.*
import java.util.UUID
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import org.junit.Test

/** Separate instrumentation invocations. The only persisted input is the app's encrypted PKCE record. */
class PreviewRestartTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext.also {
        check(it.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
    }
    private fun repository(time: Long = System.currentTimeMillis() / 1000) =
        AuthRepository(context,OkHttpClient(),PREVIEW_ORIGIN,"sb_publishable_loopback","handwriting.auth.v2") { time }
    private val vault get() = SessionVault(context,PREVIEW_ORIGIN,"handwriting.auth.v2")

    @Test fun begin() = runBlocking {
        val auth = repository()
        val address = synthetic()
        check(auth.register(address,UUID.randomUUID().toString(),"") is AuthResult.Notice)
        check(auth.resendConfirmation() is AuthResult.Error)
        check(auth.currentSession()==null)
    }

    @Test fun resend() = runBlocking {
        val first = requireNotNull(vault.read().pending)
        check(first.path=="confirm")
        val auth = repository(first.created+61)
        check(auth.resendConfirmation() is AuthResult.Notice)
        val newer = requireNotNull(vault.read().pending)
        check(first.verifier != newer.verifier)
        // The signed session and local mail request are real. Restore wall clock after exercising cooldown.
        vault.write(StoredAuth(pending = PendingLink(newer.path,newer.verifier,System.currentTimeMillis()/1000,newer.email)))
    }

    private suspend fun cold(kind: String, recovery: Boolean, block: suspend (AuthRepository, String) -> Unit) {
        val email = requireNotNull(vault.read().pending).email
        val link = mailLink(email,kind)
        check(link.fragment == null && link.queryParameterNames == setOf("code"))
        val intent = Intent(Intent.ACTION_VIEW,link).setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            lateinit var model: com.handscript.app.presentation.studio.AccountModel
            scenario.onActivity { model=ViewModelProvider(it)[com.handscript.app.presentation.studio.AccountModel::class.java] }
            withTimeout(40000) {
                while (model.busy || model.auth.session.value?.email != email) delay(100)
            }
            check(model.auth.session.value?.recovery == recovery)
            check(vault.read().pending==null)
            block(model.auth,email)
        }
    }

    @Test fun coldConfirmation() = runBlocking {
        cold("signup",false) { auth,email ->
            val api = RemoteAiSolver(auth, OkHttpClient())
            val result = api.homework(api.account(), listOf(CloudPage(1,"2 + 3")), "de")
            check(result.exercises.single().finalResult.isNotBlank())
            check(auth.signOut() is AuthResult.Notice)
            check(runCatching { api.account() }.exceptionOrNull() is AiRemoteException)
            check(auth.requestPasswordReset(email) is AuthResult.Notice)
        }
    }

    @Test fun coldRecovery() = runBlocking {
        cold("recovery",true) { auth,_ ->
            check(auth.currentSession()==null)
            check(auth.deleteAccount() is AuthResult.Error)
        }
    }

    @Test fun finish() = runBlocking {
        val auth = repository()
        check(auth.restoreSession() is AuthResult.Success)
        val session = requireNotNull(auth.session.value)
        check(session.recovery && auth.currentSession()==null)
        val password = " " + UUID.randomUUID().toString() + " "
        check(auth.changePassword(password) is AuthResult.Notice)
        check(auth.session.value == null && auth.currentAccess() == null)
        check(auth.signIn(session.email,password.trim()) is AuthResult.Error)
        check(auth.signIn(session.email,password) is AuthResult.Success)
        check(auth.change(AuthRepository.Change.DELETE, UUID.randomUUID().toString()) is AuthResult.Error)
        check(auth.currentSession()?.userId == session.userId)
        check(auth.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
    }
}
