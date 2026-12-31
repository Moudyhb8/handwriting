package com.handscript.app.billing

import com.android.billingclient.api.Purchase
import com.handscript.app.auth.AuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

// The interceptor terminates every call in memory. No accounts, Play services or sockets.
class PlayVerificationTest {
    private val origin = "https://abcdefghijklmnopqrst.supabase.co"
    private val account = "00000000-0000-4000-8000-000000000002"
    private val product = "handscript_premium_monthly"
    private fun session(recovery: Boolean = false, expiry: Long = Long.MAX_VALUE) =
        AuthSession("fixture", "unused", "00000000-0000-4000-8000-000000000001",
            "fixture@example.invalid", expiry, recovery)

    private var active: AuthSession? = session()
    private var accountReply = """{"accountId":"$account"}"""
    private var verifiedReply = """{"recorded":true,"acknowledgementPending":false}"""
    private val free = """{"plan":"free","pages":5,"remaining":4,"profiles":1,"localPdfs":5,"paper":2,"ink":2,"advanced":false,"export":true,"ads":false}"""
    private val pro = """{"plan":"pro","pages":150,"remaining":149,"profiles":5,"localPdfs":null,"paper":null,"ink":null,"advanced":true,"export":true,"ads":false}"""
    private var rights = free
    private var status = 200
    private var onVerify: () -> Unit = {}
    private val calls = mutableListOf<JsonObject>()
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val body = Buffer().apply { requireNotNull(request.body).writeTo(this) }.readUtf8()
        val data = Json.parseToJsonElement(body).jsonObject
        calls.add(data)
        if (request.url.toString() != "$origin/functions/v1/play-verify" ||
            request.method != "POST" || request.header("apikey") != "public-test" ||
            request.header("Authorization") != "Bearer fixture" ||
            request.header("Cache-Control") != "no-store") throw IOException()
        val verify = data["action"] == JsonPrimitive("verify")
        val entitlement = data["action"] == JsonPrimitive("entitlement")
        if (verify || entitlement) onVerify()
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(if (verify || entitlement) status else 200).message("fixture")
            .header("Location", "https://redirect.invalid/")
            .body((if (entitlement) rights else if (verify) verifiedReply else accountReply).toResponseBody("application/json".toMediaType()))
            .build()
    }.build()
    private val api = PlayVerification(client, origin, "public-test") { active }
    private fun receipt(
        token: String = "test/receipt", owner: String? = account, app: String = "com.handscript.app",
        products: List<String> = listOf(product), state: Int = Purchase.PurchaseState.PURCHASED,
    ) = PlayReceipt(app, products, state, owner, token)

    @Test fun serverReturnsMonthlyAndLocalLimitsWithoutAReceiptOrClientPlanFlag() = runBlocking {
        val basic = requireNotNull(api.entitlement())
        assertEquals(4, basic.remaining)
        assertTrue(basic.canCreateProfile(0))
        assertFalse(basic.canCreateProfile(1))
        assertTrue(basic.canConvert(4))
        assertFalse(basic.canConvert(5))
        assertEquals(2, basic.papers)
        assertEquals(2, basic.inks)
        assertFalse(basic.advanced)
        rights = pro
        val paid = requireNotNull(api.entitlement())
        assertTrue(paid.canCreateProfile(4))
        assertFalse(paid.canCreateProfile(5))
        assertTrue(paid.canConvert(Int.MAX_VALUE))
        assertNull(paid.papers)
        assertNull(paid.inks)
        assertTrue(paid.advanced)
        assertEquals(149, paid.remaining)
        assertEquals(List(2) { buildJsonObject { put("action", "entitlement") } }, calls)
    }

    @Test fun privilegeMismatchNetworkFailureAndSessionChangeReturnNoRights() = runBlocking {
        for (invalid in listOf(
            pro.replace("149", "151"), pro.replace("149", "\"149\""), pro.replace("true", "false"),
            free.replace("\"paper\":2", "\"paper\":null"), free.replace("free", "pro"), verifiedReply,
        )) {
            rights = invalid
            assertNull(api.entitlement())
        }
        rights = pro
        status = 503
        assertNull(api.entitlement())
        status = 200
        onVerify = { active = session() }
        assertNull(api.entitlement())
    }

    @Test fun checkoutUsesOnlyTheServerOpaqueAccountId() = runBlocking {
        assertEquals(account, api.forCheckout { it })
        assertEquals(listOf(buildJsonObject { put("action", "account") }), calls)
        for (response in listOf(
            """{"accountId":"bad"}""",
            """{"accountId":"${active!!.userId}"}""",
            """{"accountId":"$account","premium":true}""",
        )) {
            accountReply = response
            assertNull(api.forCheckout { it })
        }
    }

    @Test fun restoreChecksUniqueReceiptsInOrderAndTransmitsNoOtherFields() = runBlocking {
        val records = listOf(receipt(), receipt(), receipt("second"))
        assertEquals(ReceiptStatus.RECORDED, api.restore { records })
        assertEquals(listOf(
            buildJsonObject { put("action", "account") },
            buildJsonObject { put("action", "verify"); put("purchaseToken", "test/receipt") },
            buildJsonObject { put("action", "verify"); put("purchaseToken", "second") },
        ), calls)
        verifiedReply = """{"recorded":true,"acknowledgementPending":true}"""
        assertEquals(ReceiptStatus.ACK_PENDING, api.restore { records })
        assertEquals(6, calls.size)
    }

    @Test fun invalidSessionsAndUnconfiguredClientsNeverQueryGoogle() = runBlocking {
        for (s in listOf(null, session(recovery = true), session(expiry = 1))) {
            active = s
            assertNull(api.forCheckout { it })
            assertEquals(ReceiptStatus.SIGN_IN, api.restore { error("unexpected query") })
        }
        active = session()
        for (url in listOf("", "http://local.invalid", "$origin/path", "https://wrong.invalid")) {
            val offline = PlayVerification(client, url, "public-test") { active }
            assertEquals(ReceiptStatus.UNAVAILABLE, offline.restore { error("unexpected query") })
            assertNull(offline.forCheckout { it })
        }
        assertTrue(calls.isEmpty())
    }

    @Test fun pendingForeignOrAmbiguousPurchasesNeverSubmitTokens() = runBlocking {
        assertEquals(ReceiptStatus.EMPTY, api.restore { emptyList() })
        assertEquals(ReceiptStatus.PENDING, api.restore { listOf(receipt(state = Purchase.PurchaseState.PENDING)) })
        for (other in listOf(
            receipt(app = "com.handscript.app.debug"), receipt(products = listOf("other")),
            receipt(products = listOf(product, "other")),
        )) assertEquals(ReceiptStatus.NOT_ELIGIBLE, api.restore { listOf(other) })
        assertTrue(calls.isEmpty())
        for (other in listOf(receipt(owner = null), receipt(owner = "other"), receipt(".."),
            receipt("x".repeat(4097)), receipt("bad token"))) {
            assertEquals(ReceiptStatus.NOT_ELIGIBLE, api.restore { listOf(other) })
        }
        assertEquals(ReceiptStatus.LIMITED, api.restore { (0..12).map { receipt("order$it") } })
        assertTrue(calls.all { it.keys == setOf("action") && it["action"] == JsonPrimitive("account") })
    }

    @Test fun sessionChangeInvalidatesTheResponseAndStopsTheBatch() = runBlocking {
        assertEquals(ReceiptStatus.SIGN_IN, api.restore { active = session(); listOf(receipt()) })
        assertTrue(calls.isEmpty())
        onVerify = { active = null }
        assertEquals(ReceiptStatus.SIGN_IN, api.restore { listOf(receipt(), receipt("other")) })
        assertEquals(2, calls.size)
    }

    @Test fun rejectedRedirectedOrAmbiguousResponsesFailClosed() = runBlocking {
        for ((code, expected) in mapOf(401 to ReceiptStatus.SIGN_IN, 409 to ReceiptStatus.NOT_ELIGIBLE,
            429 to ReceiptStatus.LIMITED, 307 to ReceiptStatus.UNAVAILABLE, 503 to ReceiptStatus.UNAVAILABLE)) {
            status = code
            assertEquals(expected, api.restore { listOf(receipt()) })
        }
        assertEquals(10, calls.size)
        status = 200
        for (invalid in listOf(
            """{"recorded":false,"acknowledgementPending":false}""",
            """{"recorded":true,"acknowledgementPending":"false"}""",
            """{"recorded":true,"acknowledgementPending":false,"premium":true}""",
            """{"recorded":true}""", verifiedReply + " ".repeat(4097), "{",
        )) {
            verifiedReply = invalid
            assertEquals(ReceiptStatus.UNAVAILABLE, api.restore { listOf(receipt()) })
        }
    }

    @Test fun cancellationPropagatesWithoutTryingToRestore() = runBlocking {
        try {
            api.restore { throw CancellationException() }
            fail("Cancellation must propagate")
        } catch (_: CancellationException) {
            assertTrue(calls.isEmpty())
        }
    }
}
