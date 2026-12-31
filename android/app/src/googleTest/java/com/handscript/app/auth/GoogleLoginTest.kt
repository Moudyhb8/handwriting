package com.handscript.app.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.*
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale

class GoogleLoginTest {
    @Test fun oneTimeNonceIsBoundToOneExchange() = runBlocking {
        val seen = mutableSetOf<String>()
        repeat(2) {
            var presented = ""
            val result = googleAttempt({ digest ->
                presented = digest
                "provider-double"
            }) { token, raw ->
                assertTrue(seen.add(raw))
                assertEquals(32, Base64.getUrlDecoder().decode(raw).size)
                val expected = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
                    .joinToString("") { byte -> "%02x".format(Locale.ROOT, byte) }
                assertTrue(expected == presented)
                val body = googleGrant(token, raw)
                assertEquals(setOf("id_token", "provider", "nonce"), body.keys)
                assertEquals("google", body.getValue("provider").jsonPrimitive.content)
                assertTrue(body.getValue("id_token").jsonPrimitive.content == "provider-double")
                assertTrue(body.getValue("nonce").jsonPrimitive.content == raw)
                AuthResult.Notice("ok")
            }
            assertEquals(AuthResult.Notice("ok"), result)
        }
        assertEquals(2, seen.size)
    }

    @Test fun noGrantForUnexpectedOrEmptyResult() = runBlocking {
        for (invalid in listOf(null, " ", "")) {
            assertTrue(googleAttempt({ invalid }) { _, _ -> error("unexpected exchange") } is AuthResult.Error)
        }
    }

    @Test fun userMayCancelWithoutSigningIn() = runBlocking {
        val result = googleAttempt({ throw GetCredentialCancellationException() }) { _, _ -> error("exchange") }
        assertTrue(result is AuthResult.Error)
    }

    @Test fun noCredentialDoesNotStartImplicitRegistration() = runBlocking {
        val result = googleAttempt({ throw NoCredentialException() }) { _, _ -> error("exchange") }
        assertTrue(result is AuthResult.Error)
    }

    @Test fun noProviderDiagnosticsExposed() = runBlocking {
        val result = googleAttempt({ error("provider-specific-data") }) { _, _ -> error("exchange") }
        assertFalse((result as AuthResult.Error).message.contains("provider-specific-data"))
    }

    @Test(expected = CancellationException::class)
    fun cancelledCoroutineDoesNotExchange() {
        runBlocking { googleAttempt({ throw CancellationException() }) { _, _ -> error("exchange") } }
    }

    @Test fun backendStillMakesTheFinalDecision() = runBlocking {
        val rejected = AuthResult.Error("rejected")
        val result = googleAttempt({ "provider-double" }) { _, _ -> rejected }
        assertSame(rejected, result)
    }

    @Test fun providerClearIsBestEffort() = runBlocking {
        var clears = 0
        assertTrue(googleClear { clears++ })
        assertFalse(googleClear { clears++; error("provider unavailable") })
        assertEquals(2, clears)
    }

    @Test(expected = CancellationException::class)
    fun cancellingClearPropagates() {
        runBlocking { googleClear { throw CancellationException() } }
    }
}
