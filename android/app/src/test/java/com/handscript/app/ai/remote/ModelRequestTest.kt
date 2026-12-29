package com.handscript.app.ai.remote

import okhttp3.Request
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class ModelRequestTest {
    private fun build(action: String?) = Request.Builder()
        .url("https://example.invalid/")
        .modelRequestKey(action).build()

    @Test fun oneIdentifierPerSubmissionSurvivesRebuildingTheTransportRequest() {
        for (action in listOf("homework", "handwriting")) {
            val request = build(action)
            val key = requireNotNull(request.header("Idempotency-Key"))
            assertEquals(4, UUID.fromString(key).version())
            assertEquals(key, request.newBuilder().build().header("Idempotency-Key"))
            assertNotEquals(key, build(action).header("Idempotency-Key"))
        }
    }

    @Test fun reportsCarryNoReservationKey() {
        for (action in listOf("report", null, "")) {
            assertNull(build(action).header("Idempotency-Key"))
        }
    }
}
