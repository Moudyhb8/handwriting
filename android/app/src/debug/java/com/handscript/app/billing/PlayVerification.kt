package com.handscript.app.billing

import com.android.billingclient.api.Purchase
import com.handscript.app.BuildConfig
import com.handscript.app.auth.AuthRepository
import com.handscript.app.auth.AuthSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// These are checks on a receipt, never an entitlement or a local grant.
enum class ReceiptStatus {
    IDLE, CHECKING, SIGN_IN, UNAVAILABLE, LIMITED, NOT_ELIGIBLE, EMPTY, PENDING, ACK_PENDING, RECORDED
}

// A short-lived input. Do not retain Purchase objects, their JSON or tokens in UI state.
internal class PlayReceipt(
    val packageName: String,
    val products: List<String>,
    val state: Int,
    val account: String?,
    val token: String,
)

// A transient view of server limits. Never store this in UsageTracker or authorize a cloud call with it.
internal class PlayRights(
    val plan: String,
    val remaining: Int,
    val profiles: Int,
    val monthlyPdfs: Int?,
    val papers: Int?,
    val inks: Int?,
) {
    val advanced: Boolean get() = plan == "pro"
    fun canCreateProfile(existing: Int) = existing in 0 until profiles
    fun canConvert(usedThisMonth: Int) = usedThisMonth >= 0 && (monthlyPdfs == null || usedThisMonth < monthlyPdfs)
}

@Singleton
class PlayVerification internal constructor(
    client: OkHttpClient,
    origin: String,
    private val publicKey: String,
    private val current: () -> AuthSession?,
) {
    @Inject constructor(auth: AuthRepository, client: OkHttpClient) :
        this(client, BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY, auth::currentSession)

    private val endpoint = origin.trimEnd('/').takeIf {
        it.matches(Regex("https://[a-z0-9]{20}[.]supabase[.]co")) && publicKey.isNotBlank()
    }?.plus("/functions/v1/play-verify")
    private val http = client.newBuilder().callTimeout(22, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()

    private class Rejected(val status: ReceiptStatus) : Exception()

    private fun session(): AuthSession {
        if (endpoint == null) throw Rejected(ReceiptStatus.UNAVAILABLE)
        return current()?.takeIf {
            !it.recovery && it.expiresAtEpochSec > System.currentTimeMillis() / 1000 &&
                it.accessToken.isNotBlank() && it.userId.isNotBlank()
        } ?: throw Rejected(ReceiptStatus.SIGN_IN)
    }

    private fun checkSession(expected: AuthSession) {
        if (session() !== expected) throw Rejected(ReceiptStatus.SIGN_IN)
    }

    private suspend fun post(owner: AuthSession, token: String? = null, rights: Boolean = false): JsonObject {
        checkSession(owner)
        val body = buildJsonObject {
            put("action", if (rights) "entitlement" else if (token == null) "account" else "verify")
            if (token != null) put("purchaseToken", token)
        }
        val request = Request.Builder().url(requireNotNull(endpoint))
            .header("apikey", publicKey)
            .header("Authorization", "Bearer " + owner.accessToken)
            .header("Cache-Control", "no-store")
            .post(body.toString().toRequestBody("application/json".toMediaType())).build()
        val result = suspendCancellableCoroutine<JsonObject> { task ->
            val call = http.newCall(request)
            task.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    task.resumeWithException(Rejected(ReceiptStatus.UNAVAILABLE))
                }

                override fun onResponse(call: Call, response: Response) {
                    val json = try {
                        response.use {
                            when (it.code) {
                                200 -> Unit
                                401, 403 -> throw Rejected(ReceiptStatus.SIGN_IN)
                                400, 409 -> throw Rejected(ReceiptStatus.NOT_ELIGIBLE)
                                429 -> throw Rejected(ReceiptStatus.LIMITED)
                                else -> throw Rejected(ReceiptStatus.UNAVAILABLE)
                            }
                            val data = requireNotNull(it.body)
                            require(data.contentType()?.let { type ->
                                type.type == "application" && type.subtype == "json"
                            } == true)
                            val source = data.source()
                            require(!source.request(4097))
                            Json.parseToJsonElement(source.readUtf8()).jsonObject
                        }
                    } catch (e: Exception) {
                        task.resumeWithException(e as? Rejected ?: Rejected(ReceiptStatus.UNAVAILABLE))
                        return
                    }
                    task.resume(json)
                }
            })
        }
        checkSession(owner)
        return result
    }

    private suspend fun account(owner: AuthSession): String {
        val json = post(owner)
        require(json.keys == setOf("accountId"))
        val id = json.getValue("accountId").jsonPrimitive
        require(id.isString && id.content != owner.userId)
        val uuid = UUID.fromString(id.content)
        require(uuid.toString() == id.content && uuid.variant() == 2 && uuid.version() == 4)
        return id.content
    }

    // Independent lookup for a signed-in account. An empty Play response cannot revoke a remote grant.
    internal suspend fun entitlement(): PlayRights? = try {
        val owner = session()
        val json = post(owner, rights = true)
        require(json.keys == setOf("plan", "pages", "remaining", "profiles", "localPdfs", "paper", "ink", "advanced", "export", "ads"))
        val plan = json.getValue("plan").jsonPrimitive
        require(plan.isString && plan.content in setOf("free", "pro"))
        val paid = plan.content == "pro"
        require(json["advanced"] == JsonPrimitive(paid) && json["export"] == JsonPrimitive(true) && json["ads"] == JsonPrimitive(false))
        fun number(key: String, range: IntRange): Int {
            val v = json.getValue(key).jsonPrimitive
            require(!v.isString && v.int in range)
            return v.int
        }
        fun cap(key: String, minimum: Int): Int? {
            if (!paid) return number(key, minimum..Int.MAX_VALUE)
            require(json[key] == JsonNull)
            return null
        }
        val pages = number("pages", 0..(if (paid) 150 else 5))
        val result = PlayRights(plan.content, number("remaining", 0..pages), number("profiles", 1..5),
            cap("localPdfs", 0), cap("paper", 1), cap("ink", 1))
        checkSession(owner)
        result
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    // Only the server-generated, per-account opaque UUID can reach the Play builder.
    internal suspend fun <T> forCheckout(build: (String) -> T): T? = try {
        val owner = session()
        val result = build(account(owner))
        checkSession(owner)
        result
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    internal suspend fun restore(load: suspend () -> List<PlayReceipt>?): ReceiptStatus {
        return try {
            val owner = session()
            val receipts = load() ?: return ReceiptStatus.UNAVAILABLE
            checkSession(owner)
            if (receipts.isEmpty()) return ReceiptStatus.EMPTY
            val recognized = receipts.filter {
                it.packageName == PACKAGE && it.products.singleOrNull() in SubscriptionManager.DEFAULT_PRODUCTS
            }
            if (recognized.isEmpty()) return ReceiptStatus.NOT_ELIGIBLE
            val purchased = recognized.filter { it.state == Purchase.PurchaseState.PURCHASED }
            val pending = recognized.any { it.state == Purchase.PurchaseState.PENDING }
            if (purchased.isEmpty()) return if (pending) ReceiptStatus.PENDING else ReceiptStatus.NOT_ELIGIBLE

            val expected = account(owner)
            val matching = purchased.filter {
                it.account == expected && it.token.matches(VALID_TOKEN) && it.token != "." && it.token != ".."
            }
            val tokens = matching.map { it.token }.distinct()
            if (tokens.size > 12) return ReceiptStatus.LIMITED
            var rejected = matching.size != purchased.size
            var needsAck = false
            // One ticket per account in play_begin. Never overlap receipt checks or trust Play flags.
            for (token in tokens) {
                val result = try {
                    post(owner, token)
                } catch (e: Rejected) {
                    if (e.status != ReceiptStatus.NOT_ELIGIBLE) throw e
                    rejected = true
                    continue
                }
                require(result.keys == setOf("recorded", "acknowledgementPending"))
                require(result["recorded"] == JsonPrimitive(true))
                val ack = result.getValue("acknowledgementPending").jsonPrimitive
                require(!ack.isString)
                if (ack.boolean) needsAck = true
            }
            when {
                rejected -> ReceiptStatus.NOT_ELIGIBLE
                pending -> ReceiptStatus.PENDING
                needsAck -> ReceiptStatus.ACK_PENDING
                else -> ReceiptStatus.RECORDED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Rejected) {
            e.status
        } catch (_: Exception) {
            ReceiptStatus.UNAVAILABLE
        }
    }

    internal companion object {
        const val PACKAGE = "com.handscript.app"
        private val VALID_TOKEN = Regex("[!-~]{1,4096}")
    }
}
