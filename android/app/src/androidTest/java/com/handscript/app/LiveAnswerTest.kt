package com.handscript.app

import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.ai.local.*
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.remote.*
import com.handscript.app.auth.AuthRepository
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okio.Buffer
import org.junit.*

/** Only explicit instrumentation on the isolated sample device may start the live run. */
class LiveAnswerTest {
    private fun hash(bytes:ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

    @Test fun worksheet() = runBlocking {
        val mode=InstrumentationRegistry.getArguments().getString("v3")
        Assume.assumeTrue(mode in listOf("preflight","inspect","preview","replay"))
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val dir=File(ctx.cacheDir,"v3-answer").also { it.mkdirs() }
        val expectedBody=File(dir,"body.sha")
        val expectedOwner=File(dir,"owner.sha")
        val resultFile=File(dir,"fresh.json")
        val http=RemoteAiSolver.defaultHttpClient().newBuilder().addInterceptor { chain ->
            val req=chain.request()
            if(req.url.encodedPath.startsWith("/auth/v1/")) return@addInterceptor chain.proceed(req)
            if(mode !in listOf("inspect","preview") || req.url.encodedPath!="/functions/v1/ai-solve" ||
                req.url.host!="rxdujzuesgdrbpaaztwu.supabase.co" || !req.url.isHttps)
                throw java.io.IOException("Test endpoint only")
            val buffer=Buffer()
            requireNotNull(req.body).writeTo(buffer)
            if(hash(buffer.readByteArray())!=expectedBody.readText() ||
                (mode=="preview" && !File(dir,"requested").createNewFile()))
                throw java.io.IOException("Changed input or duplicate test")
            val start=android.os.SystemClock.elapsedRealtime()
            val response=chain.proceed(req.newBuilder().url(req.url.newBuilder()
                .encodedPath("/functions/v1/ai-solve-v3-test").build()).removeHeader("Idempotency-Key")
                .header("X-V3-Stage",if(mode=="inspect") "check" else "run").build())
            val elapsed=android.os.SystemClock.elapsedRealtime()-start
            if(mode=="inspect") return@addInterceptor response
            File(dir,"usage.json").writeText(buildJsonObject {
                put("elapsed_ms",elapsed)
                put("status",response.code)
                for(field in listOf("input","output","cached")) {
                    response.header("X-Test-"+field)?.toIntOrNull()?.let { put(field+"_tokens",it) }
                }
            }.toString())
            response
        }.build()
        val auth=AuthRepository(ctx,http)
        val client=RemoteAiSolver(auth,http)
        if(mode!="replay") auth.restoreSession()
        val owner=if(mode=="replay") "" else client.account()
        if(mode!="replay") check(hash(owner.toByteArray())==expectedOwner.readText())
        val input=File(ctx.cacheDir,"exports/v3-worksheet.pdf")
        check(MessageDigest.getInstance("SHA-256").digest(input.readBytes()).joinToString("") { "%02x".format(it) } ==
            "a954716552caccf1695611ec1ad76b37cd574ae322304a147a9a5075f9ef5f18")
        val data=PdfInput(ctx).lunaInput(FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",input)) { _,_-> }
        check(data.pages.size==1 && data.pages.single().text.length in 100..4000)
        val json=Json { ignoreUnknownKeys=true }
        val baseline=DocumentContent.fromJson(File(ctx.cacheDir,"sample-replay/doc.json").readText())
        val profile=json.decodeFromString<HandwritingProfile>(File(ctx.cacheDir,"sample-replay/profile.json").readText())
        check(profile.id==baseline.selectedProfileId && profile.revision==baseline.profileRevision)
        if(mode=="preflight") {
            check(!resultFile.exists() && !File(dir,"requested").exists())
            val body=buildJsonObject {
                put("action","homework");put("language","de");put("pages",Json.encodeToJsonElement(data.pages))
            }.toString()
            expectedBody.writeText(hash(body.encodeToByteArray()))
            File(dir,"input-size").writeText(body.encodeToByteArray().size.toString())
            return@runBlocking
        }
        if(mode=="inspect") {
            try {
                client.homework(owner,data.pages,"de")
                error("Unexpected model payload on preflight")
            } catch (e:AiRemoteException) {
                // A fixed server response confirms the preflight did not invoke the provider.
                check(e.code=="test_ready") { "Test endpoint preflight: "+e.code.take(32) }
            }
            return@runBlocking
        }
        val solution=if(resultFile.exists()) json.decodeFromString<SolutionDocument>(resultFile.readText()) else {
            check(mode=="preview" && expectedBody.exists())
            val fresh=client.homework(owner,data.pages,"de")
            resultFile.writeText(json.encodeToString(fresh))
            fresh
        }
        check(solution.cloudRunId.isNotBlank() && solution.cloudRunId!=baseline.solution?.cloudRunId)
        val checked=HybridWorksheetSolver().check(data.local,solution,setOf(1))
        val body=checked.sheet(baseline.seed).body
        val doc=baseline.copy(body=body,solution=checked)
        File(dir,"body.txt").writeText(body)
        val paper=preparePaper(doc,profile)
        check(paper.pages.isNotEmpty())
        val painter=PaperPainter(paper,ctx)
        val export=painter.export(dir) { _,_-> }
        try { export.copyTo(File(dir,"v3.pdf"),true) } finally { export.delete() }
        val size=paper.dimensions(0)
        val bitmap=android.graphics.Bitmap.createBitmap((size.pageWidthPt*2).toInt(),(size.pageHeightPt*2).toInt(),
            android.graphics.Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(android.graphics.Color.WHITE)
            painter.draw(android.graphics.Canvas(bitmap).apply { scale(2f,2f) },0)
            File(dir,"v3.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
        } finally { bitmap.recycle() }
        Unit
    }
}
