package com.handscript.app

import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import java.util.UUID
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import org.junit.Test

/** Two independent local signups on one device. Passwords never leave the process except over local TLS. */
class PreviewIsolationTest {
    @Test fun switchAndErase() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        check(ctx.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
        fun client() = AuthRepository(ctx, OkHttpClient(), PREVIEW_ORIGIN, "sb_publishable_loopback",
            "auth02-isolation-test") { System.currentTimeMillis()/1000 }
        val auth=client()
        val a=synthetic()
        val b=synthetic()
        val pa=UUID.randomUUID().toString()
        val pb=UUID.randomUUID().toString()
        check(auth.register(a,pa,"Alpha") is AuthResult.Notice)
        val first=mailLink(a,"signup")
        check(auth.complete(first) is AuthResult.Success)
        val alice=requireNotNull(auth.currentSession())
        check(alice.displayName=="Alpha")
        check(auth.updateProfile("First","de") is AuthResult.Notice)
        check(auth.signOut() is AuthResult.Notice)
        check(client().restoreSession() is AuthResult.Notice)
        check(auth.register(b,pb,"Beta") is AuthResult.Notice)
        check(auth.complete(mailLink(b,"signup")) is AuthResult.Success)
        val second=requireNotNull(auth.currentSession())
        check(second.userId!=alice.userId && second.displayName=="Beta")
        check(auth.forRequest(alice.userId)==null)
        auth.rejectSession(alice)
        check(auth.complete(first) is AuthResult.Error)
        check(auth.currentSession()?.userId==second.userId)
        check(auth.updateProfile("Second","en") is AuthResult.Notice)
        check(auth.change(AuthRepository.Change.DELETE,pa) is AuthResult.Error)
        check(auth.signOut() is AuthResult.Notice)
        check(auth.signIn(a,pa) is AuthResult.Success)
        check(auth.currentSession()?.displayName=="First" && auth.currentSession()?.language=="de")
        check(auth.forRequest(second.userId)==null)
        check(auth.change(AuthRepository.Change.DELETE,pa) is AuthResult.Notice)
        check(auth.signIn(a,pa) is AuthResult.Error)
        check(auth.signIn(b,pb) is AuthResult.Success)
        check(auth.currentSession()?.displayName=="Second" && auth.currentSession()?.language=="en")
        check(auth.change(AuthRepository.Change.DELETE,pb) is AuthResult.Notice)
        check(client().restoreSession() is AuthResult.Notice)
    }
}
