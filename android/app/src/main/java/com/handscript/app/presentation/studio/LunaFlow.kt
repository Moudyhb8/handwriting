package com.handscript.app.presentation.studio

import android.content.Context
import android.net.Uri
import com.handscript.app.ai.local.*
import com.handscript.app.ai.remote.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.i18n.AppLanguage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

data class Selection(val images:Set<Int>,val pages:Set<Int>,val format:String = "")

internal fun conciseFormat(english:Boolean):String = if (english)
    "Short working in plain text. Put simple calculations and units directly in the explanation, without LaTeX. " +
    "One complete sentence for a written answer. Preserve tables as rectangular cells, including headers and units."
else
    "Kurzer Rechenweg in Klartext. Einfache Rechnungen und Einheiten direkt in der Erklärung, ohne LaTeX. " +
    "Bei Textantworten ein vollständiger Antwortsatz. Tabellen mit gleich vielen Zellen je Zeile, einschließlich Überschriften und Einheiten."

class Disclosure(val worksheet: WorksheetUpload?=null, val crops:List<CropUpload> = emptyList()) {
    val accepted=CompletableDeferred<Selection>()
}
data class Candidate(val tile:NoteLine,val reading:Reading)
data class SampleReview(val run:String,val base:HandwritingProfile,val candidates:List<Candidate>)
data class Approved(val candidate:Candidate,val label:String,val letters:Boolean)

class LunaFlow(private val client:RemoteAiSolver) {
    val disclosure=MutableStateFlow<Disclosure?>(null)
    val review=MutableStateFlow<SampleReview?>(null)
    val preview=MutableStateFlow<HandwritingProfile?>(null)
    val failure=MutableStateFlow<String?>(null)
    val reported=MutableStateFlow(false)

    fun discard() {
        review.value=null
        preview.value=null
    }

    private suspend fun consent(plan:Disclosure):Selection {
        disclosure.value=plan
        return try { plan.accepted.await() } finally { disclosure.value=null }
    }

    suspend fun solve(input:PdfInput,uri:Uri,progress:(Int,Int)->Unit,sending:()->Unit):com.handscript.app.ai.model.SolutionDocument {
        val owner=client.account()
        val data=input.lunaInput(uri,progress)
        val choice=consent(Disclosure(worksheet=data))
        val selected=data.pages.filter { it.number in choice.pages }.map { p ->
            if(p.number in choice.images) p else p.copy(image=null)
        }
        val payload = selected.mapIndexed { i, page ->
            if (i != selected.lastIndex || choice.format.isEmpty()) page
            else page.copy(text = page.text + "\n\n" + choice.format)
        }
        if(payload.isEmpty() || payload.any { it.text.length>16000 || (it.text.isBlank() && it.image==null) } ||
            payload.sumOf { it.text.length }>32000) throw AiRemoteException("limit_size")
        sending()
        val visible=data.local.mapIndexed { i,page -> if(i+1 in choice.pages) page else WorksheetPage("") }
        val language=WorksheetLanguage.detect(visible,AppLanguage.current)
        val solution=client.homework(owner,payload,language)
        return withContext(Dispatchers.Default) {
            HybridWorksheetSolver().check(visible,solution,choice.pages)
        }
    }

    suspend fun identify(lines:List<NoteLine>,start:Int,base:HandwritingProfile,sending:()->Unit) {
        val owner=client.account()
        val available=withContext(Dispatchers.Default) { noteCrops(lines,start) }
        if(available.isEmpty()) throw AiRemoteException("no_samples")
        val ids=consent(Disclosure(crops=available)).images
        val selected=available.filter { it.crop.id in ids }
        if(selected.isEmpty()) throw AiRemoteException("no_samples")
        sending()
        val result=client.handwriting(owner,selected.map { it.crop },AppLanguage.current)
        val readings=result.labels.associateBy { it.id }
        review.value=SampleReview(result.runId,base,selected.map { Candidate(it.part,readings.getValue(it.crop.id)) })
    }

    suspend fun prepare(app:Context,items:List<Approved>) {
        val source=review.value ?: return
        val profile=withContext(Dispatchers.Default) {
            var next=source.base
            for((candidate,label,letters) in items) {
                ensureActive()
                if(candidate !in source.candidates || !validLabel(label)) throw AiRemoteException("no_samples")
                val tile=candidate.tile
                if (!tile.plausibleFor(label)) throw AiRemoteException("no_samples")
                next=next.learn(label,tile.sample(label))
                if(letters && label.length>1) {
                    tile.isolated(label).forEachIndexed { index,(letter,piece) ->
                        if(piece.plausibleLetter()) next=next.learn(letter,piece.sample(letter).inWord(label,index))
                    }
                }
            }
            if(next==source.base) throw AiRemoteException("no_samples")
            LetterDrafts.complete(app,next).copy(cloudRunId=source.run)
        }
        if(review.value===source) preview.value=profile
    }

    suspend fun report(id:String,category:String) {
        client.report(id,category)
        reported.value=true
    }
}
