package com.handscript.app

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.*
import org.junit.Assert.*
import java.security.MessageDigest
import java.util.Base64

// Real AndroidKeyStore, callbacks and serialization. No sockets or real accounts.
class AuthTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val alias = "auth-instrumentation-only"
    private val prefs = context.getSharedPreferences(alias, 0)
    private var time = 1700000000L
    private var responseStatus = 200
    private var existingAccount = false
    private var allowDelete = false
    private var count = 0
    private var challenge = ""
    private var verifications = 0
    private var refresh = 0
    private val user = """{"id":"test-id","email":"a@example.invalid"}"""
    private val tokens = """{"access_token":"synthetic-token","refresh_token":"synthetic-refresh","user":$user,"expires_in":120}"""
    private val redirect = context.packageName + ".auth://callback/"
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        val r = chain.request()
        count++
        assertEquals("sb_publishable_test", r.header("apikey"))
        val body = r.body?.let { b -> Json.parseToJsonElement(Buffer().apply { b.writeTo(this) }.readUtf8()).jsonObject }
        fun field(key: String) = body!!.getValue(key).jsonPrimitive.content
        fun authorized() = assertEquals("Bearer synthetic-token", r.header("Authorization"))
        val result = when (r.url.encodedPath) {
            "/auth/v1/signup", "/auth/v1/recover" -> {
                val path = if (body!!.containsKey("password")) "confirm" else "reset"
                assertEquals(redirect + path, r.url.queryParameter("redirect_to"))
                assertEquals("s256", field("code_challenge_method"))
                challenge = field("code_challenge")
                if (existingAccount) """{"identities":[]}""" else user
            }
            "/auth/v1/token" -> {
                when (r.url.queryParameter("grant_type")) {
                    "pkce" -> {
                        val bytes = MessageDigest.getInstance("SHA-256").digest(field("code_verifier").toByteArray())
                        assertEquals(challenge, Base64.getUrlEncoder().withoutPadding().encodeToString(bytes))
                        assertEquals("one", field("auth_code"))
                    }
                    "refresh_token" -> { refresh++; assertEquals("synthetic-refresh", field("refresh_token")) }
                    "password" -> assertEquals("a@example.invalid", field("email"))
                    else -> fail()
                }
                tokens
            }
            "/auth/v1/user" -> {
                authorized()
                if (r.method == "PUT") assertEquals("new password", field("password")) else verifications++
                user
            }
            "/auth/v1/logout" -> { authorized(); "" }
            "/functions/v1/delete-account" -> {
                authorized()
                assertTrue(body!!.isEmpty())
                """{"deleted":$allowDelete}"""
            }
            else -> throw AssertionError()
        }
        Response.Builder().request(r).protocol(Protocol.HTTP_1_1).code(responseStatus)
            .message("test").body(result.toResponseBody()).build()
    }.build()
    private fun repo() = AuthRepository(context, client, "https://example.invalid", "sb_publishable_test", alias) { time }

    @Before @After fun clearRecord() { prefs.edit().clear().commit() }

    @Test fun verificationAndRecovery() = runBlocking {
        var r = repo()
        assertTrue(r.register("a@example.invalid", "password", "") is AuthResult.Notice)
        assertNull(r.session.value)
        r = repo()
        for (link in listOf("https://callback/confirm?code=one", redirect+"reset?code=one",
                redirect+"confirm#error", redirect+"confirm?code=one&code=two",
                redirect+"confirm?error=expired", redirect+"confirm/../reset?code=one")) {
            assertTrue(r.complete(Uri.parse(link)) is AuthResult.Error)
        }
        assertEquals(1,count)
        val confirm = Uri.parse(redirect+"confirm?code=one")
        assertTrue(r.complete(confirm) is AuthResult.Success)
        assertEquals(1, verifications)
        assertTrue(r.complete(confirm) is AuthResult.Error)
        r.signOut()
        r.requestPasswordReset("a@example.invalid")
        time += 3601
        val reset = Uri.parse(redirect+"reset?code=one")
        assertTrue(r.complete(reset) is AuthResult.Error)
        r.requestPasswordReset("a@example.invalid")
        assertTrue(r.complete(reset) is AuthResult.Success)
        assertTrue(r.session.value!!.recovery)
        assertNull(r.currentSession())
        assertTrue(r.deleteAccount() is AuthResult.Error)
        assertTrue(r.changePassword("new password") is AuthResult.Notice)
        assertNotNull(r.currentSession())
    }

    @Test fun restartRefreshAndDelete() = runBlocking {
        var r = repo()
        assertTrue(r.signIn("a@example.invalid","test password") is AuthResult.Success)
        val stored = prefs.getString("record",null)!!
        assertFalse(stored.contains("synthetic-token"))
        assertFalse(stored.contains("a@example.invalid"))
        time += 200
        r = repo()
        assertTrue(r.restoreSession() is AuthResult.Success)
        assertEquals(1,refresh)
        assertEquals(1,verifications)
        assertTrue(r.deleteAccount() is AuthResult.Error)
        assertNotNull(r.currentSession())
        allowDelete = true
        assertTrue(r.deleteAccount() is AuthResult.Notice)
        assertNull(r.currentSession())
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun expiredLinkNeverReachesExchange() = runBlocking {
        val auth = repo()
        assertTrue(auth.requestPasswordReset("a@example.invalid") is AuthResult.Notice)
        time += 3601
        val initial = count
        assertTrue(auth.complete(Uri.parse(redirect+"reset?code=one")) is AuthResult.Error)
        assertEquals(initial,count)
        assertNull(auth.currentSession())
    }

    @Test fun existingAccountNoticeDoesNotDiscloseMembership() = runBlocking {
        val auth = repo()
        val first = auth.register("a@example.invalid", "test password", "")
        existingAccount = true
        val second = auth.register("a@example.invalid", "test password", "")
        assertTrue(first is AuthResult.Notice)
        assertEquals(first,second)
        assertNull(auth.currentSession())
    }

    @Test fun refusedCredentialsAndRevokedSessionRetainNoSession() = runBlocking {
        val auth = repo()
        responseStatus = 400
        assertTrue(auth.signIn("a@example.invalid","test password") is AuthResult.Error)
        assertNull(auth.currentSession())
        responseStatus = 200
        assertTrue(auth.signIn("a@example.invalid","test password") is AuthResult.Success)
        val restarted = repo()
        responseStatus = 401
        assertTrue(restarted.restoreSession() is AuthResult.Error)
        assertNull(restarted.currentSession())
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun signOutClearsLocalStateEvenIfServerCannotConfirm() = runBlocking {
        val auth = repo()
        for (code in listOf(200, 503)) {
            responseStatus = 200
            assertTrue(auth.signIn("a@example.invalid","test password") is AuthResult.Success)
            responseStatus = code
            assertTrue(auth.signOut() is AuthResult.Notice)
            assertNull(auth.currentSession())
            assertTrue(prefs.all.isEmpty())
            assertTrue(repo().restoreSession() is AuthResult.Notice)
        }
    }
}
