package com.handscript.app.ai.remote

import com.handscript.app.BuildConfig
import com.handscript.app.ai.AiSolver
import com.handscript.app.ai.SolutionDocumentValidator
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.auth.AuthRepository
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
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

enum class AnswerMode(val wire:String) { RESULT("result"), WORKING("working"), DETAILED("detailed") }

@Serializable data class CloudPage(val number:Int,val text:String,val image:String?=null)
@Serializable data class CloudCrop(val id:Int,val image:String)
@Serializable data class Reading(val id:Int,val label:String,val uncertain:Boolean,val usable:Boolean)
@Serializable data class Readings(val runId:String,val labels:List<Reading>)

@Singleton
class RemoteAiSolver @Inject constructor(
    private val authRepository: AuthRepository,
    httpClient: OkHttpClient
) : AiSolver {
    private val http=httpClient.newBuilder().retryOnConnectionFailure(false)
        .followRedirects(false).followSslRedirects(false).callTimeout(95,TimeUnit.SECONDS).build()

    // Old callers have no disclosure UI. Never silently send their text.
    override suspend fun analyzeAndSolve(documentText:String,subjectHint:String?,languageHint:String?):SolutionDocument =
        throw AiRemoteException("consent_required")

    fun account():String {
        if(!authRepository.isConfigured()) throw AiRemoteException("not_configured")
        return authRepository.currentSession()?.userId ?: throw AiRemoteException("unauthorized")
    }

    suspend fun homework(owner:String,pages:List<CloudPage>,language:String,mode:AnswerMode=AnswerMode.WORKING):SolutionDocument = withContext(Dispatchers.IO) {
        val raw=post(owner,buildJsonObject {
            put("action","homework");put("language",language);put("pages",Json.encodeToJsonElement(pages))
            if (mode != AnswerMode.WORKING) put("answerMode",mode.wire)
        })
        decode {
            val doc=Json.decodeFromString<SolutionDocument>(raw)
            require(doc.exercises.size in 1..60 && doc.detectedLanguage in listOf("de","en"))
            require(UUID.fromString(doc.cloudRunId).toString()==doc.documentId)
            require(doc.exercises.all { it.sourcePage in pages.map { page -> page.number } && it.steps.size in 1..12 &&
                it.table.size<=20 && it.table.all { row->row.size in 1..10 } &&
                (it.finalResult.isNotBlank() || !it.uncertainty.isNullOrBlank()) })
            requireNotNull(SolutionDocumentValidator.validate(doc).document).copy(answerMode = mode.wire)
        }
    }

    suspend fun handwriting(owner:String,crops:List<CloudCrop>,language:String):Readings = withContext(Dispatchers.IO) {
        val raw=post(owner,buildJsonObject {
            put("action","handwriting");put("language",language);put("crops",Json.encodeToJsonElement(crops))
        })
        decode {
            Json.decodeFromString<Readings>(raw).also { result ->
                UUID.fromString(result.runId)
                require(result.labels.map { it.id }.sorted()==crops.map { it.id }.sorted())
                require(result.labels.all { it.label.length<=24 })
            }
        }
    }

    suspend fun review(owner:String,documentId:String,revision:Int,taskId:String,instruction:String,
                       revise:Boolean,language:String):ExerciseReply = withContext(Dispatchers.IO) {
        val raw=post(owner,buildJsonObject {
            put("action",if (revise) "revise" else "ask")
            put("language",language); put("consent",true); put("documentId",documentId)
            put("baseRevision",revision); put("taskId",taskId); put("instruction",instruction)
        })
        decode {
            Json.decodeFromString<ExerciseReply>(raw).also {
                require(it.taskId==taskId && it.documentId==documentId && it.baseRevision==revision)
                require(it.kind=="clarify" || it.kind==(if (revise) "proposal" else "explanation"))
                it.validate()
            }
        }
    }

    suspend fun report(run:String,category:String)=withContext(Dispatchers.IO) {
        val raw=post(account(),buildJsonObject {
            put("action","report");put("runId",run);put("category",category)
        })
        decode { require(Json.parseToJsonElement(raw).jsonObject["reported"]?.jsonPrimitive?.boolean==true) }
    }

    private inline fun <T> decode(block:()->T):T = try { block() }
        catch(e:CancellationException){throw e}
        catch(_:Exception){throw AiRemoteException("invalid_output")}

    private suspend fun post(owner:String,body:JsonObject):String {
        val session = try { authRepository.forRequest(owner) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { throw AiRemoteException("network") }
            ?: throw AiRemoteException("unauthorized")
        val bytes=body.toString().encodeToByteArray()
        if(bytes.size>4_500_000) throw AiRemoteException("limit_size")
        val request=Request.Builder().url(BuildConfig.SUPABASE_URL.trimEnd('/')+"/functions/v1/ai-solve")
            .header("apikey",BuildConfig.SUPABASE_ANON_KEY)
            .header("Authorization","Bearer "+session.accessToken)
            .modelRequestKey(body["action"]?.jsonPrimitive?.content)
            .post(bytes.toRequestBody("application/json".toMediaType())).build()
        return try { suspendCancellableCoroutine<String> { continuation ->
            val call=http.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object: Callback {
                override fun onFailure(call:Call,e:IOException) {
                    continuation.resumeWithException(AiRemoteException(if(e is java.io.InterruptedIOException) "timeout" else "network"))
                }
                override fun onResponse(call:Call,response:Response) {
                    val value=try {
                        response.use { r ->
                            val src=r.body?.source() ?: throw AiRemoteException("service_unavailable")
                            if(src.request(250001)) throw AiRemoteException("invalid_output")
                            val raw=src.readUtf8()
                            if(!r.isSuccessful) {
                                val code=runCatching { Json.parseToJsonElement(raw).jsonObject["error"]?.jsonPrimitive?.content }.getOrNull()
                                throw AiRemoteException(when(r.code) {
                                    401->"unauthorized"
                                    403->if(code=="wrong_account") "unknown_run" else "unauthorized"
                                    404->"not_ready"
                                    413->"limit_size"
                                    429->"limit"
                                    408,504->"timeout"
                                    else->code ?: "service_unavailable"
                                })
                            }
                            if(authRepository.currentSession()?.userId!=owner) throw AiRemoteException("unauthorized")
                            raw
                        }
                    } catch(e:Exception) {
                        continuation.resumeWithException(e as? AiRemoteException ?: AiRemoteException("network"))
                        return
                    }
                    continuation.resume(value)
                }
            })
        } } catch (e: AiRemoteException) {
            if (e.code == "unauthorized") authRepository.rejectSession(session)
            throw e
        }
    }

    companion object {
        fun defaultHttpClient():OkHttpClient=OkHttpClient.Builder().connectTimeout(20,TimeUnit.SECONDS)
            .readTimeout(90,TimeUnit.SECONDS).writeTimeout(30,TimeUnit.SECONDS).build()
    }
}
class AiRemoteException(val code:String,override val message:String=code,override val cause:Throwable?=null):Exception(message,cause)

// One ID per confirmed submission. The immutable request retains it on transport replay.
internal fun Request.Builder.modelRequestKey(action: String?): Request.Builder = apply {
    if (action in setOf("homework","handwriting","ask","revise")) {
        header("Idempotency-Key", UUID.randomUUID().toString())
    }
}
