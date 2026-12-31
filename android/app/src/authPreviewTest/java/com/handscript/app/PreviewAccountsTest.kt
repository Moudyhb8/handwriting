package com.handscript.app

import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import org.junit.Test

/** Only synthetic accounts on the private TLS loopback. No instrumentation arguments carry credentials. */
class PreviewAccountsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext.also {
        check(it.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
    }
    private fun repository(id: String, failProfile: Boolean = false, offset: Long = 0): AuthRepository {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            check(request.url.host == "localhost" && request.url.port == 56343)
            if (failProfile && request.method == "GET" && request.url.encodedPath == "/auth/v1/user") throw IOException()
            chain.proceed(request)
        }.build()
        return AuthRepository(context,client,PREVIEW_ORIGIN,"sb_publishable_loopback","auth10-$id") {
            System.currentTimeMillis() / 1000 + offset
        }
    }

    @Test fun secondDeviceLogoutOnlyRevokesTheOtherRefresh() = runBlocking {
        val address = synthetic()
        val password = UUID.randomUUID().toString()
        val owner = repository("owner")
        val other = repository("other")
        check(owner.register(address,password,"") is AuthResult.Notice)
        check(owner.complete(mailLink(address,"signup")) is AuthResult.Success)
        check(other.signIn(address,password) is AuthResult.Success)
        val lifetime = requireNotNull(other.currentSession()).expiresAtEpochSec - System.currentTimeMillis()/1000
        check(owner.signOutOthers() is AuthResult.Notice)
        check(repository("other",offset=lifetime+1).restoreSession() is AuthResult.Error)
        check(repository("owner",offset=lifetime+1).restoreSession() is AuthResult.Success)
        val current = repository("owner")
        check(current.restoreSession() is AuthResult.Success)
        check(current.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
    }

    @Test fun lostLinkResendAndInterruptedAccountVerification() = runBlocking {
        val address = synthetic()
        val password = UUID.randomUUID().toString()
        val pending = repository("resend", failProfile = true)
        check(pending.register(address,password,"") is AuthResult.Notice)
        check(pending.cancelLink() is AuthResult.Notice)
        delay(3000) // Local Mailpit lab has a two-second resend interval.
        check(pending.resendConfirmation(address) is AuthResult.Notice)
        val link = mailLink(address,"signup")
        check(pending.complete(link) is AuthResult.Error)
        check(pending.canRetryRestore.value && pending.session.value == null)
        check(pending.waiting.value?.exchanged != null)
        val current = repository("resend")
        check(current.restoreSession() is AuthResult.Success)
        check(current.currentSession()?.email == address)
        check(current.complete(link) is AuthResult.Error)
        check(current.change(AuthRepository.Change.DELETE,password) is AuthResult.Notice)
    }
}
