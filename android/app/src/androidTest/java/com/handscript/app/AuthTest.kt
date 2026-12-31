package com.handscript.app

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import kotlinx.coroutines.*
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
    private val user = """{"id":"test-id","email":"a@example.invalid","email_confirmed_at":"2026-01-01T00:00:00Z"}"""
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
            "/auth/v1/signup", "/auth/v1/recover", "/auth/v1/resend" -> {
                val path = if (body!!.containsKey("password") || r.url.encodedPath.endsWith("/resend")) "confirm" else "reset"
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

    @Test fun forbiddenIdentityCheckImmediatelyLocksActiveStudio() = runBlocking {
        val auth = repo()
        assertTrue(auth.signIn("a@example.invalid","legacy") is AuthResult.Success)
        assertNotNull(auth.currentAccess())
        responseStatus = 403
        assertTrue((auth.restoreSession() as AuthResult.Error).expired)
        assertNull(auth.currentAccess())
        assertNull(auth.session.value)
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun absoluteExpiryCanShortenButNeverExtendTheGrant() = runBlocking {
        var deadline = time-1
        val dated = client.newBuilder().apply {
            interceptors().add(0,Interceptor { chain ->
                chain.proceed(chain.request()).newBuilder()
                    .body((tokens.dropLast(1) + ""","expires_at":$deadline}""").toResponseBody()).build()
            })
        }.build()
        val auth = AuthRepository(context,dated,"https://example.invalid","sb_publishable_test",alias) { time }
        assertTrue(auth.signIn("a@example.invalid","legacy") is AuthResult.Error)
        assertNull(auth.currentAccess())
        deadline = time + 30
        assertTrue(auth.signIn("a@example.invalid","legacy") is AuthResult.Success)
        assertEquals(deadline,requireNotNull(auth.currentSession()).expiresAtEpochSec)
        deadline = time + 600
        assertTrue(auth.signIn("a@example.invalid","legacy") is AuthResult.Success)
        assertEquals(time+120,requireNotNull(auth.currentSession()).expiresAtEpochSec)
    }

    @Test fun expiredAddressExchangeCannotUnlockPreviousVaultSession() = runBlocking {
        val previous = AuthSession("previous","refresh","test-id","a@example.invalid",time+100)
        val candidate = AuthSession("pending","refresh","test-id","b@example.invalid",time-1)
        SessionVault(context,"https://example.invalid",alias).write(StoredAuth(previous,
            PendingLink("email","",time,candidate.email,candidate.userId,candidate)))
        val auth = repo()
        assertTrue(auth.restoreSession() is AuthResult.Error)
        assertNull(auth.currentAccess())
        assertNull(auth.currentSession())
        assertEquals(0,count)
    }

    @Test fun expiredRestorationCannotUnlockStudioUntilIdentityIsChecked() = runBlocking {
        assertTrue(repo().signIn("a@example.invalid", "legacy") is AuthResult.Success)
        time += 121
        val interrupted = client.newBuilder().apply {
            interceptors().add(0,Interceptor { chain ->
                if (chain.request().url.encodedPath.endsWith("/user")) throw java.io.IOException()
                chain.proceed(chain.request())
            })
        }.build()
        val auth = AuthRepository(context,interrupted,"https://example.invalid","sb_publishable_test",alias) { time }
        assertTrue(auth.restoreSession() is AuthResult.Error)
        assertEquals(1,refresh)
        assertNull(auth.currentAccess())
        assertNull(auth.session.value)
        assertTrue(auth.canRetryRestore.value)
        val resumed = repo()
        assertTrue(resumed.restoreSession() is AuthResult.Success)
        assertNotNull(resumed.currentAccess())
        assertEquals(1,refresh)
    }

    @Test fun renewalKeepsAccessButExpiryAndReentryInvalidateOldWork() = runBlocking {
        val auth = repo()
        assertNull(auth.currentAccess())
        assertTrue(auth.signIn("a@example.invalid","legacy") is AuthResult.Success)
        val first = requireNotNull(auth.currentAccess())
        time += 65
        assertTrue(auth.restoreSession() is AuthResult.Success)
        assertSame(first,auth.currentAccess())
        val refreshed = requireNotNull(auth.currentSession())
        responseStatus = 503
        assertTrue(auth.restoreSession() is AuthResult.Error)
        assertSame(first,auth.currentAccess())
        time += 120
        assertNull(auth.currentAccess())
        assertTrue(auth.expireIfDue(refreshed))
        assertNull(auth.access.value)
        responseStatus = 200
        assertTrue(auth.restoreSession() is AuthResult.Success)
        assertNotSame(first,auth.currentAccess())
        auth.signOut()
        assertNull(auth.currentAccess())
    }

    @Test fun passwordPolicyRunsBeforeRequestsAndDoesNotLockOutExistingAccounts() = runBlocking {
        val auth = repo()
        val tooLong = "💡".repeat(18) + "a"
        assertTrue(auth.register("a@example.invalid", tooLong, "") is AuthResult.Error)
        assertTrue(auth.register("a@example.invalid", "💡".repeat(7), "") is AuthResult.Error)
        assertEquals(0, count)
        assertTrue(auth.signIn("a@example.invalid", "legacy") is AuthResult.Success)
        assertTrue(auth.change(AuthRepository.Change.PASSWORD, "legacy", tooLong) is AuthResult.Error)
        assertEquals(1, count)
        auth.signOut()
        auth.requestPasswordReset("a@example.invalid")
        assertTrue(auth.complete(Uri.parse(redirect + "reset?code=one")) is AuthResult.Success)
        val before = count
        assertTrue(auth.changePassword(tooLong) is AuthResult.Error)
        assertEquals(before, count)
        assertTrue(auth.changePassword("new password") is AuthResult.Notice)
    }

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
        assertNull(r.currentAccess())
        assertTrue(r.deleteAccount() is AuthResult.Error)
        assertTrue(r.changePassword("new password") is AuthResult.Notice)
        assertNull(r.currentSession())
        assertNull(r.currentAccess())
        assertTrue(prefs.all.isEmpty())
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

    @Test fun resendBindsFreshChallengeAndRespectsCooldown() = runBlocking {
        val auth = repo()
        assertTrue(auth.register("a@example.invalid", "test password", "") is AuthResult.Notice)
        val original = challenge
        assertTrue(auth.resendConfirmation() is AuthResult.Error)
        assertEquals(1,count)
        time += 60
        assertTrue(auth.resendConfirmation() is AuthResult.Notice)
        assertNotEquals(original, challenge)
        assertTrue(repo().complete(Uri.parse(redirect+"confirm?code=one")) is AuthResult.Success)
    }

    @Test fun refreshOnceForConcurrentRequestsAndDoNotResurrectAfterLogout() = runBlocking {
        val auth = repo()
        assertTrue(auth.signIn("a@example.invalid","test password") is AuthResult.Success)
        time += 100
        assertNull(auth.forRequest("wrong-owner"))
        assertEquals(0,refresh)
        val sessions = List(12) { async(Dispatchers.IO) { auth.forRequest("test-id") } }.awaitAll()
        assertTrue(sessions.all { it?.userId=="test-id" })
        assertEquals(1,refresh)
        auth.signOut()
        assertNull(auth.forRequest("test-id"))
        assertTrue(repo().restoreSession() is AuthResult.Notice)
    }

    @Test fun damagedRecordAndExpiredCallbackCannotRestoreCredentials() = runBlocking {
        val auth = repo()
        auth.signIn("a@example.invalid","test password")
        val n = count
        prefs.edit().putString("record","not-a-record").commit()
        val second = repo()
        assertTrue((second.restoreSession() as AuthResult.Error).expired)
        assertTrue(prefs.all.isEmpty())
        assertNull(second.currentSession())
        assertEquals(n,count)
    }

    @Test fun offlineRefreshRecoversAndOldResponseCannotClearNewOwner() = runBlocking {
        val auth=repo()
        auth.signIn("a@example.invalid","test password")
        time += 200
        responseStatus=503
        assertTrue(auth.restoreSession() is AuthResult.Error)
        assertNull(auth.currentSession())
        assertFalse(prefs.all.isEmpty())
        responseStatus=200
        assertTrue(auth.restoreSession() is AuthResult.Success)
        auth.rejectSession(AuthSession("inactive","other","wrong-owner","b@example.invalid",time))
        assertNotNull(auth.currentSession())
        auth.rejectSession(requireNotNull(auth.currentSession()))
        assertNull(auth.currentSession())
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun timeoutAndConnectionFailuresHideExceptionDetails() = runBlocking {
        for (error in listOf(java.net.SocketTimeoutException("private-test-value"),
            java.io.IOException("private-test-value"))) {
            val offline = OkHttpClient.Builder().addInterceptor { throw error }.build()
            val auth = AuthRepository(context, offline, "https://example.invalid", "sb_publishable_test", alias) { time }
            val result = auth.signIn("a@example.invalid","test password") as AuthResult.Error
            assertFalse(result.message.contains("private-test-value"))
            assertNull(auth.currentSession())
        }
    }

    @Test fun slowSubmitIsSingleFlightAndFailureLeavesNoLogin() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        val model = com.handscript.app.presentation.studio.AccountModel(repo())
        var calls = 0
        withContext(Dispatchers.Main) {
            repeat(3) {
                model.run {
                    calls++
                    entered.complete(Unit)
                    resume.await()
                    AuthResult.Error("offline")
                }
            }
        }
        withTimeout(5000) { entered.await() }
        assertTrue(model.busy)
        assertEquals(1,calls)
        resume.complete(Unit)
        withTimeout(5000) { while (model.busy) delay(50) }
        assertTrue(model.error)
        assertNull(model.auth.currentSession())
        assertEquals(1,calls)
    }

    @Test fun failedSendKeepsPreviousChallengeAndWrongIdentityIsRefused() = runBlocking {
        val auth=repo()
        auth.requestPasswordReset("a@example.invalid")
        val pending = requireNotNull(auth.waiting.value)
        responseStatus=503
        assertTrue(auth.requestPasswordReset("b@example.invalid") is AuthResult.Error)
        assertTrue(auth.waiting.value?.verifier == pending.verifier)
        responseStatus=200
        auth.requestPasswordReset("b@example.invalid")
        assertTrue(auth.complete(Uri.parse(redirect+"reset?code=one")) is AuthResult.Error)
        assertNull(auth.session.value)
    }

    @Test fun invalidatedAndroidKeyNeverRestoresASession() = runBlocking {
        val auth=repo()
        auth.signIn("a@example.invalid","test password")
        val ks=java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        ks.deleteEntry(alias)
        val restarted=repo()
        assertTrue((restarted.restoreSession() as AuthResult.Error).expired)
        assertNull(restarted.currentSession())
        assertTrue(prefs.all.isEmpty())
        assertTrue(restarted.signIn("a@example.invalid","test password") is AuthResult.Success)
    }

    @Test fun lostRequestCanBeReissuedAndDiscardedWithoutExchangingCode() = runBlocking {
        val auth = repo()
        assertTrue(auth.resendConfirmation("a@example.invalid") is AuthResult.Notice)
        val before = count
        assertTrue(auth.resendConfirmation("A@example.invalid") is AuthResult.Error)
        assertTrue(auth.cancelLink() is AuthResult.Notice)
        assertTrue(repo().complete(Uri.parse(redirect+"confirm?code=one")) is AuthResult.Error)
        assertEquals(before, count)
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun explicitLogoutOthersDoesNotForgetThisDeviceOrPendingEmail() = runBlocking {
        var scope = ""
        val capturing = client.newBuilder().apply {
            interceptors().add(0,Interceptor { chain ->
                scope = chain.request().url.queryParameter("scope").orEmpty()
                chain.proceed(chain.request())
            })
        }.build()
        val r = AuthRepository(context,capturing,"https://example.invalid","sb_publishable_test",alias) { time }
        assertTrue(r.signOutOthers() is AuthResult.Error)
        assertTrue(r.signIn("a@example.invalid","test password") is AuthResult.Success)
        assertTrue(r.resendConfirmation("a@example.invalid") is AuthResult.Error)
        assertTrue(r.signOutOthers() is AuthResult.Notice)
        assertEquals("others",scope)
        assertNotNull(r.currentSession())
        responseStatus = 503
        assertTrue(r.signOutOthers() is AuthResult.Error)
        assertNotNull(r.currentSession())
    }

    @Test fun temporaryFailureAfterCodeExchangeCanResumeOnceWithoutUnlockingCloud() = runBlocking {
        var exchanges = 0
        val flaky = client.newBuilder().apply {
            interceptors().add(0, Interceptor { chain ->
                if (chain.request().url.queryParameter("grant_type") == "pkce") exchanges++
                if (chain.request().url.encodedPath.endsWith("/user")) throw java.io.IOException()
                chain.proceed(chain.request())
            })
        }.build()
        val auth = AuthRepository(context,flaky,"https://example.invalid","sb_publishable_test",alias) { time }
        auth.requestPasswordReset("a@example.invalid")
        val link = Uri.parse(redirect+"reset?code=one")
        assertTrue(auth.complete(link) is AuthResult.Error)
        assertTrue(auth.canRetryRestore.value)
        assertNull(auth.currentSession())
        assertNull(auth.forRequest("test-id"))
        assertTrue(auth.complete(link) is AuthResult.Error)
        assertEquals(1,exchanges)
        assertFalse(prefs.getString("record",null)!!.contains("synthetic-token"))
        val restarted = repo()
        assertTrue(restarted.restoreSession() is AuthResult.Success)
        assertTrue(restarted.session.value!!.recovery)
        assertNull(restarted.currentSession())
        assertNull(restarted.waiting.value)
        assertFalse(restarted.canRetryRestore.value)
        assertTrue(restarted.signOutOthers() is AuthResult.Error)
        assertTrue(restarted.changePassword("weak") is AuthResult.Error)
        assertTrue(restarted.changePassword("new password") is AuthResult.Notice)
        assertNull(restarted.currentSession())
        assertNull(restarted.currentAccess())
    }

    @Test fun staleExchangeNeverBecomesAnActiveLogin() = runBlocking {
        val session = AuthSession("sample","sample","test-id","a@example.invalid",time-1)
        val vault = SessionVault(context,"https://example.invalid",alias)
        vault.write(StoredAuth(pending = PendingLink("confirm","",time,session.email,exchanged=session)))
        val restarted = repo()
        assertTrue(restarted.restoreSession() is AuthResult.Error)
        assertTrue(prefs.all.isEmpty())
        assertNull(restarted.session.value)
        assertEquals(0,count)
    }

    @Test fun unconfirmedIdentityAndMismatchedEmailCannotOpenProfile() = runBlocking {
        val pending = client.newBuilder().apply {
            interceptors().add(0,Interceptor { chain ->
                chain.proceed(chain.request()).newBuilder()
                    .body(tokens.replace("email_confirmed_at","ignored").toResponseBody()).build()
            })
        }.build()
        val r = AuthRepository(context,pending,"https://example.invalid","sb_publishable_test",alias) { time }
        assertTrue(r.signIn("a@example.invalid","test password") is AuthResult.Error)
        assertNull(r.session.value)
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun offlineRestartDoesNotForgetEncryptedSessionAndOffersRetry() = runBlocking {
        val auth = repo()
        auth.signIn("a@example.invalid","test password")
        responseStatus = 503
        val restarted = repo()
        assertTrue(restarted.restoreSession() is AuthResult.Error)
        assertTrue(restarted.canRetryRestore.value)
        assertNull(restarted.session.value)
        responseStatus = 200
        assertTrue(restarted.restoreSession() is AuthResult.Success)
        assertFalse(restarted.canRetryRestore.value)
        assertNotNull(restarted.currentSession())
    }

    @Test fun knownProviderErrorsUseLocalCopyWithoutDetails() = runBlocking {
        val messages = mutableSetOf<String>()
        for (code in listOf("weak_password","email_not_confirmed","same_password","email_address_not_authorized")) {
            val refused = OkHttpClient.Builder().addInterceptor { chain ->
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(422)
                    .message("refused").body("""{"error_code":"$code","msg":"server-details"}""".toResponseBody()).build()
            }.build()
            val auth = AuthRepository(context,refused,"https://example.invalid","sb_publishable_test",alias) { time }
            val result = auth.signIn("a@example.invalid","test password") as AuthResult.Error
            assertFalse(result.message.contains("server-details"))
            messages.add(result.message)
        }
        assertEquals(4,messages.size)
    }

    @Test fun expiredPasswordRecoveryCannotRotateOrChangePassword() = runBlocking {
        val auth = repo()
        auth.requestPasswordReset("a@example.invalid")
        check(auth.complete(Uri.parse(redirect+"reset?code=one")) is AuthResult.Success)
        val before = count
        time += 121
        check(auth.changePassword("new password") is AuthResult.Error)
        assertEquals(before,count)
        assertEquals(0,refresh)
        assertNull(auth.session.value)
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun legacyRecoveryDoesNotExtendItselfOnRestart() = runBlocking {
        val auth = repo()
        auth.requestPasswordReset("a@example.invalid")
        check(auth.complete(Uri.parse(redirect+"reset?code=one")) is AuthResult.Success)
        time += 61
        check(repo().restoreSession() is AuthResult.Success)
        assertEquals(0,refresh)
        time += 60
        check((repo().restoreSession() as AuthResult.Error).expired)
        assertEquals(0,refresh)
        assertTrue(prefs.all.isEmpty())
    }
}
