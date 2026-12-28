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
import kotlinx.serialization.json.Json
import org.junit.*

/** Only explicit instrumentation on the isolated sample device may start the live run. */
class LiveAnswerTest {
    @Test fun worksheet() = runBlocking {
        val mode=InstrumentationRegistry.getArguments().getString("v3")
        Assume.assumeTrue(mode in listOf("preflight","preview","production"))
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val dir=File(ctx.cacheDir,"v3-answer").also { it.mkdirs() }
        val http=RemoteAiSolver.defaultHttpClient().newBuilder().addInterceptor { chain ->
            val req=chain.request()
            if(mode=="preview" && req.url.encodedPath=="/functions/v1/ai-solve")
                chain.proceed(req.newBuilder().url(req.url.newBuilder().encodedPath("/functions/v1/ai-solve-v3-test").build()).build())
            else chain.proceed(req)
        }.build()
        val auth=AuthRepository(ctx,http)
        auth.restoreSession()
        val client=RemoteAiSolver(auth,http)
        val owner=client.account()
        File(dir,"owner.sha").writeText(MessageDigest.getInstance("SHA-256").digest(owner.toByteArray()).joinToString("") { "%02x".format(it) })
        val input=File(ctx.cacheDir,"exports/v3-worksheet.pdf")
        check(MessageDigest.getInstance("SHA-256").digest(input.readBytes()).joinToString("") { "%02x".format(it) } ==
            "a954716552caccf1695611ec1ad76b37cd574ae322304a147a9a5075f9ef5f18")
        val data=PdfInput(ctx).lunaInput(FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",input)) { _,_-> }
        check(data.pages.size==1 && data.pages.single().text.length in 100..4000)
        val json=Json { ignoreUnknownKeys=true }
        val baseline=DocumentContent.fromJson(File(ctx.cacheDir,"sample-replay/doc.json").readText())
        val profile=json.decodeFromString<HandwritingProfile>(File(ctx.cacheDir,"sample-replay/profile.json").readText())
        check(profile.id==baseline.selectedProfileId && profile.revision==baseline.profileRevision)
        if(mode=="preflight") return@runBlocking
        val resultFile=File(dir,"fresh.json")
        val solution=if(resultFile.exists()) json.decodeFromString<SolutionDocument>(resultFile.readText()) else {
            check(File(dir,"requested").createNewFile()) { "Live request already attempted" }
            val fresh=client.homework(owner,data.pages,"de")
            resultFile.writeText(json.encodeToString(fresh))
            fresh
        }
        check(solution.cloudRunId.isNotBlank() && solution.cloudRunId!=baseline.solution?.cloudRunId)
        val checked=HybridWorksheetSolver().check(data.local,solution,setOf(1))
        val body=checked.sheet(baseline.seed).body
        val doc=baseline.copy(body=body,solution=checked)
        File(dir,"body.txt").writeText(body)
        PaperPainter(preparePaper(doc,profile),ctx).export(dir) { _,_-> }.copyTo(File(dir,"v3.pdf"),true)
        Unit
    }
}
