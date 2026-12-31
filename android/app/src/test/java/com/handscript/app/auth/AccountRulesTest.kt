package com.handscript.app.auth

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class AccountRulesTest {
    @Test fun minimumCountsUnicodeCodePoints() {
        assertEquals(PasswordIssue.TOO_SHORT, newPasswordIssue("💡".repeat(7)))
        assertNull(newPasswordIssue("💡".repeat(8)))
        assertNull(newPasswordIssue(" abcdef "))
        assertNull(newPasswordIssue("e\u0301".repeat(4)))
        assertEquals(PasswordIssue.TOO_SHORT, newPasswordIssue("abcdefg"))
    }

    @Test fun maximumCountsUtf8BytesWithoutTruncation() {
        for (value in listOf("a".repeat(72), "ä".repeat(36), "字".repeat(24), "💡".repeat(18))) {
            assertNull(newPasswordIssue(value))
            assertEquals(PasswordIssue.TOO_LONG, newPasswordIssue(value + " "))
        }
    }

    @Test fun incompleteCharactersCannotBeSentAsReplacementCharacters() {
        assertEquals(PasswordIssue.INVALID_UNICODE, newPasswordIssue("abcdefgh\uD83D"))
        assertEquals(PasswordIssue.INVALID_UNICODE, newPasswordIssue("\uDCA1abcdefgh"))
    }

    @Test fun ordinaryUpdateCarriesCurrentPasswordButRecoveryAndOAuthOmitIt() {
        val password = "  💡Abcde "
        val current = "legacy"
        val update = passwordUpdate(password, current)
        assertEquals(JsonPrimitive(current), update["current_password"])
        assertEquals(JsonPrimitive(password), update["password"])
        val recovery = passwordUpdate(password)
        assertEquals(setOf("password"), recovery.keys)
        assertEquals(JsonPrimitive(password), recovery["password"])
    }

    @Test fun confirmationRequiresServerTimestamp() {
        for (value in listOf(JsonNull, JsonPrimitive(false), JsonPrimitive(1), JsonPrimitive("false"),
            JsonPrimitive(""), JsonPrimitive("2026-02-31T00:00:00Z"))) {
            assertFalse(buildJsonObject { put("email_confirmed_at", value) }.hasConfirmedEmail())
        }
        assertFalse(buildJsonObject {
            putJsonObject("user_metadata") { put("email_confirmed_at", "2026-01-01T00:00:00Z") }
        }.hasConfirmedEmail())
    }

    @Test fun supportsGoTrueTimestampsAndRejectsAnonymousAccounts() {
        assertTrue(buildJsonObject { put("email_confirmed_at", "2026-01-01T00:00:00Z") }.hasConfirmedEmail())
        for (value in listOf(JsonPrimitive(true), JsonPrimitive("false"), JsonNull, JsonPrimitive(false))) {
            val user = buildJsonObject {
                put("email_confirmed_at", "2026-01-01T00:00:00.123456+00:00")
                put("is_anonymous", value)
            }
            assertEquals(value == JsonPrimitive(false), user.hasConfirmedEmail())
        }
    }
}
