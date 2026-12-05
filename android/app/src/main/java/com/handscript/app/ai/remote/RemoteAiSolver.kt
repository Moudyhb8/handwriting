package com.handscript.app.ai.remote

import com.handscript.app.BuildConfig
import com.handscript.app.ai.AiSolver
import com.handscript.app.ai.SolutionDocumentValidator
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.auth.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Calls the Supabase `ai-solve` Edge Function.
 * OpenAI keys never leave the backend.
 */
@Singleton
class RemoteAiSolver @Inject constructor(
    private val authRepository: AuthRepository,
    private val httpClient: OkHttpClient,
) : AiSolver {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    override suspend fun analyzeAndSolve(
        documentText: String,
        subjectHint: String?,
        languageHint: String?,
    ): SolutionDocument = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
        if (baseUrl.isBlank() || BuildConfig.SUPABASE_ANON_KEY.isBlank()) {
            throw AiRemoteException(
                code = "not_configured",
                message = "Supabase is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY.",
            )
        }
        val session = authRepository.currentSession()
            ?: throw AiRemoteException(
                code = "unauthenticated",
                message = "Sign in required for cloud AI solving.",
            )

        val payload = SolveRequest(
            documentText = documentText.take(20_000),
            subjectHint = subjectHint,
            languageHint = languageHint,
        )
        val body = json.encodeToString(payload)
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("$baseUrl/functions/v1/ai-solve")
            .addHeader("Authorization", "Bearer ${session.accessToken}")
            .addHeader("apikey", BuildConfig.SUPABASE_ANON_KEY)
            .addHeader("x-idempotency-key", UUID.randomUUID().toString())
            .post(body)
            .build()

        val response = try {
            httpClient.newCall(request).execute()
        } catch (io: IOException) {
            throw AiRemoteException(
                code = "network",
                message = "Network failure: ${io.message ?: "unreachable"}",
                cause = io,
            )
        }

        response.use { resp ->
            val raw = resp.body?.string().orEmpty()
            when (resp.code) {
                200 -> {
                    val parsed = runCatching {
                        json.decodeFromString<SolutionDocument>(raw)
                    }.getOrElse {
                        throw AiRemoteException(
                            code = "malformed",
                            message = "Malformed AI response JSON",
                            cause = it,
                        )
                    }
                    val validated = SolutionDocumentValidator.validate(parsed)
                    if (!validated.isValid || validated.document == null) {
                        throw AiRemoteException(
                            code = "invalid_schema",
                            message = validated.errors.joinToString("; "),
                        )
                    }
                    validated.document
                }
                401 -> throw AiRemoteException("unauthorized", "Session expired. Sign in again.")
                402 -> throw AiRemoteException("quota", "Page allowance exhausted.")
                408, 504 -> throw AiRemoteException("timeout", "AI request timed out.")
                429 -> throw AiRemoteException("rate_limit", "Rate limited. Try again shortly.")
                502, 503 -> throw AiRemoteException("upstream", parseError(raw) ?: "AI service unavailable")
                else -> throw AiRemoteException(
                    code = "http_${resp.code}",
                    message = parseError(raw) ?: "Unexpected server response (${resp.code})",
                )
            }
        }
    }

    private fun parseError(raw: String): String? =
        runCatching { json.decodeFromString<ErrorBody>(raw).error }.getOrNull()

    @Serializable
    private data class SolveRequest(
        val documentText: String,
        val subjectHint: String? = null,
        val languageHint: String? = null,
    )

    @Serializable
    private data class ErrorBody(val error: String? = null, val detail: String? = null)

    companion object {
        fun defaultHttpClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()
    }
}

class AiRemoteException(
    val code: String,
    override val message: String,
    override val cause: Throwable? = null,
) : Exception(message, cause)
