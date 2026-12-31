package com.handscript.app.auth

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okio.utf8Size
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

internal enum class PasswordIssue { TOO_SHORT, TOO_LONG, INVALID_UNICODE }

// Supabase Auth applies the minimum in Unicode code points and bcrypt's limit in
// UTF-8 bytes. Never trim, truncate, normalize or pre-hash a password.
internal fun newPasswordIssue(value: String): PasswordIssue? = when {
    value.length > 72 || value.utf8Size() > 72 -> PasswordIssue.TOO_LONG
    value.codePointCount(0, value.length) < 8 -> PasswordIssue.TOO_SHORT
    value.codePoints().anyMatch { it in 0xD800..0xDFFF } -> PasswordIssue.INVALID_UNICODE
    else -> null
}

// Password recovery and OAuth reauthentication have no existing password grant.
internal fun passwordUpdate(password: String, currentPassword: String? = null) = buildJsonObject {
    put("password", password)
    if (currentPassword != null) put("current_password", currentPassword)
}

// Only inspect the Auth server's top-level fields, never editable user metadata.
internal fun JsonObject.hasConfirmedEmail(): Boolean {
    if (containsKey("is_anonymous") && get("is_anonymous") != JsonPrimitive(false)) return false
    val confirmed = (get("email_confirmed_at") as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
        ?: return false
    return try {
        OffsetDateTime.parse(confirmed)
        true
    } catch (_: DateTimeParseException) {
        false
    }
}
