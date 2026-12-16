package com.handscript.app.presentation.studio

import android.content.*
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.*
import com.handscript.app.data.local.dao.DocumentDao
import com.handscript.app.data.local.entity.DocumentEntity
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.handwriting.render.Paper
import com.handscript.app.handwriting.storage.HandwritingProfileStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.*
import java.io.File
import java.util.UUID
import javax.inject.Inject

fun tr(de: String,en: String) = if (java.util.Locale.getDefault().language=="de") de else en
val standard = HandwritingProfile.create("Standard","standard")

enum class PdfMode { SAMPLE, FLOW, POSITIONED, SCAN, NOTES }
data class Work(val label: String,val done: Int=0,val total: Int=0)
data class Draft(val id: String,val doc: DocumentContent,val profile: HandwritingProfile)

@HiltViewModel
class StudioModel @Inject constructor(
    @ApplicationContext private val app: Context,
    val store: HandwritingProfileStore,
    private val dao: DocumentDao,
    private val saved: SavedStateHandle
): ViewModel() {
    val recent = dao.observeAll().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val busy = MutableStateFlow<Work?>(null)
    val notice = MutableStateFlow("")
    val draft = MutableStateFlow<Draft?>(null)
    val notes = MutableStateFlow<List<NoteLine>>(emptyList())
    val scans = MutableStateFlow<List<ScanPage>>(emptyList())
    val review = MutableStateFlow<List<Sample>>(emptyList())
    val incoming = MutableStateFlow<Uri?>(null)
    val undo = ArrayDeque<Draft>()
    val redo = ArrayDeque<Draft>()
    private val directory = File(app.cacheDir,"exports").apply { mkdirs() }
    private val input = PdfInput(app)
    private var running: Job? = null
    private var pending: Job? = null
    private val writing = Mutex()
    private var dirty = false
    // Changes to name or fallback approval do not change pagination.
    fun layoutKey(d: Draft) = d.copy(doc=d.doc.copy(title="",fallbackAllowed=false))
    @OptIn(ExperimentalCoroutinesApi::class)
    val preview = draft.map { it?.let(::layoutKey) }.distinctUntilChanged().mapLatest { d ->
        if (d==null) null else {
            delay(180)
            try {
                withContext(Dispatchers.Default) { d to preparePaper(d.doc,d.profile) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                notice.value=tr("Layout prüfen. Text oder Formel kürzen.","Check layout. Shorten text or formula.")
                null
            }
        }
    }.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val layers=File(app.filesDir,"layers").listFiles().orEmpty()
            for(file in layers) {
                if (file.extension=="part" || (file.extension=="pdf" && dao.getById(file.nameWithoutExtension)==null)) file.delete()
            }
            app.cacheDir.listFiles()?.filter { it.name.startsWith("hw_in_") }?.forEach { it.delete() }
            directory.listFiles()?.filter { System.currentTimeMillis()-it.lastModified()>86400000 }?.forEach { it.delete() }
        }
    }
    fun restore() {
        if (draft.value==null) saved.get<String>("draft")?.let { id -> open(id) {} }
    }

    private fun task(label: String, run: suspend ()->Unit) {
        if (busy.value!=null) return
        busy.value=Work(label)
        notice.value=""
        running=viewModelScope.launch {
            try { run() }
            catch (e: CancellationException) { notice.value=tr("Abgebrochen","Cancelled"); throw e }
            catch (e: ImagePage) {
                notice.value=tr("Seite ${e.number} hat keinen lesbaren Text. Text eingeben oder eine markierbare PDF wählen.",
                    "Page ${e.number} has no readable text. Type or choose a PDF with selectable text.")
            } catch (_: InsufficientSpace) {
                notice.value=tr("Mindestens 48 MB Speicher freigeben.","Free at least 48 MB of storage.")
            } catch (_: WrongSheet) {
                notice.value=tr("Vorlage mit allen vier Eckmarken verwenden.","Use a Handwriting sheet with all four corner marks.")
            } catch (_: SecurityException) {
                notice.value=tr("Passwortschutz oder fehlende Dateirechte.","Password protection or missing file access.")
            } catch (_: Exception) {
                notice.value=tr("Vorgang fehlgeschlagen. PDF, Speicher und Rechte prüfen. Max. 32 MB, 50 Seiten.",
                    "Failed. Check PDF, storage and permissions. Limit 32 MB, 50 pages.")
            } finally { busy.value=null }
        }
    }
    private fun progress(a: Int,b: Int) { busy.update { it?.copy(done=a,total=b) } }
    fun cancel() { running?.cancel() }

    fun read(uri: Uri, mode: PdfMode, done: ()->Unit) = task(tr("Einlesen","Reading")) {
        if (mode==PdfMode.NOTES) {
            notes.value=try { Notebook.read(app,input,uri,::progress) }
            catch(_:NoteLimit) {
                notice.value=tr("Für Mitschriften bis zu sechs Seiten wählen.","Choose up to six pages of notes.")
                return@task
            }
            if(notes.value.isEmpty()) {
                notice.value=tr("Keine Zeilen gefunden. Dunkle Schrift auf hellem Papier verwenden.",
                    "No lines found. Use dark ink on light paper.")
                return@task
            }
        } else if (mode==PdfMode.SCAN) {
            try {
                scans.value=ScanReader.read(input,uri,::progress)
            } catch (e: CancellationException) { throw e }
            catch (_: ScanLimit) {
                notice.value=tr("Für OCR höchstens sechs Seiten wählen.","Choose up to six pages for OCR.")
                return@task
            } catch (_: Exception) {
                notice.value=tr("Scan nicht lesbar. PDF, Dateirechte und Speicher prüfen.",
                    "Scan unreadable. Check PDF, permissions and storage.")
                return@task
            }
        } else if (mode==PdfMode.SAMPLE) {
            review.value=input.samples(uri,::progress)
        } else if (mode==PdfMode.POSITIONED) {
            val id=UUID.randomUUID().toString()
            var kept=false
            try {
                val (layout,kinds)=input.layered(uri,id,::progress)
                val packed=withContext(Dispatchers.Default) { java.util.Base64.getEncoder().encodeToString(layout.pack()) }
                val first=layout.pages.firstOrNull { it.anchors.isNotEmpty() }
                val start=first?.anchors?.maxByOrNull { it.pt }?.offset ?: 0
                val title=first?.text?.substring(start)?.substringBefore('\n')?.take(65)?.trim() ?: tr("Bildseiten","Image pages")
                val profile=store.activeProfile() ?: standard
                val doc=DocumentContent(body=layout.body,title=title,originalLayout=packed,layerId=id,
                    renderVersion=2,pageKinds=kinds,pageCount=kinds.size,selectedProfileId=profile.id,profileRevision=profile.revision,
                    seed=UUID.randomUUID().leastSignificantBits,naturalness=.8f)
                val imported=Draft(id,doc,profile)
                flush()
                withContext(NonCancellable) {
                    persist(imported)
                    kept=true
                }
                replace(imported)
            } catch (e: java.io.IOException) {
                notice.value=tr("PDF nicht sicher trennbar. Bitte erneut öffnen und Text neu umbrechen wählen.",
                    "PDF layers could not be separated. Reopen and choose Reflow text.")
                return@task
            } finally { if (!kept) layerFile(app,id).delete() }
        } else {
            val value=input.text(uri,::progress)
            new(value)
            notice.value=tr("Text und Reihenfolge vor dem Export prüfen.","Check text and reading order before export.")
        }
        done()
    }

    fun imported(): HandwritingProfile {
        return HandwritingProfile.create("Goodnotes").addSamples(review.value.mapNotNull { it.glyph })
    }

    fun saveProfile(profile: HandwritingProfile, done: ()->Unit) = task(tr("Speichern","Saving")) {
        val updated=store.save(profile)
        store.setActiveAsync(updated.id)
        review.value=emptyList()
        done()
    }

    fun updateWriting(profile: HandwritingProfile, editor:Boolean, done:()->Unit) =
        task(tr("Schrift speichern","Saving writing")) {
            val updated=store.save(profile)
            store.setActiveAsync(updated.id)
            if(editor) draft.value?.let { change(it.doc.copy(renderVersion=2),updated) }
            done()
        }

    fun approximate(d:Draft,missing:Set<String>) = task(tr("Ersatzformen","Letter estimates")) {
        val p=d.profile
        val drafts=withContext(Dispatchers.Default) { LetterDrafts.create(app,p,missing) }
        if(drafts.isEmpty()) {
            notice.value=tr("Keine passenden Ersatzformen.","No matching estimates.")
            return@task
        }
        val updated=store.save(p.copy(approximations=p.approximations+drafts))
        if(draft.value==d) change(d.doc,updated)
    }

    fun removeProfile(id: String) = task(tr("Löschen","Deleting")) {
        store.delete(id)
        draft.value?.let { d ->
            if (d.profile.id==id) {
                draft.value=d.copy(profile=standard,doc=d.doc.copy(selectedProfileId=standard.id,profileRevision=0,fallbackAllowed=false))
            }
        }
        undo.removeAll { it.profile.id==id }
        redo.removeAll { it.profile.id==id }
    }
    fun select(id: String) = task(tr("Schrift","Writing")) { store.setActiveAsync(id) }
    fun remove(id: String) = task(tr("Löschen","Deleting")) { writing.withLock {
        if (draft.value?.id==id) {
            pending?.cancel()
            draft.value=null
            dirty=false
            saved.remove<String>("draft")
        }
        dao.delete(id)
        if(runCatching { UUID.fromString(id).toString()==id }.getOrDefault(false)) layerFile(app,id).delete()
    } }

    fun new(body: String="",layout: String?=null,pages: Int=1,title: String="") {
        flush()
        val p=store.activeProfile() ?: standard
        val id=UUID.randomUUID().toString()
        val doc=DocumentContent(title=title,body=body,renderVersion=2,naturalness=.8f,originalLayout=layout,
            pageCount=pages,seed=UUID.randomUUID().leastSignificantBits,
            selectedProfileId=p.id,profileRevision=p.revision)
        replace(Draft(id,doc,p))
        if (body.isNotEmpty()) changed()
    }

    fun editableCopy(source: Draft) {
        flush()
        val doc=source.doc.copy(title=source.doc.title.take(90)+tr(" · Kopie"," · Copy"),
            originalLayout=null,layerId=null,pageKinds=emptyList(),pageCount=1)
        replace(source.copy(id=UUID.randomUUID().toString(),doc=doc))
        changed()
    }

    fun open(id: String,done: ()->Unit) = task(tr("Öffnen","Opening")) {
        val row=requireNotNull(dao.getById(id))
        val doc=DocumentContent.fromJson(row.contentJson)
        val pid=doc.selectedProfileId ?: row.handwritingProfileId
        val p=if (pid==null) store.activeProfile() ?: standard else store.get(pid,doc.profileRevision) ?: standard
        if (p==standard && pid!=null && pid!=standard.id)
            notice.value=tr("Schrift gelöscht. Bitte neu wählen.","Profile deleted. Choose a new one.")
        replace(Draft(id,doc.copy(selectedProfileId=p.id,profileRevision=p.revision,
            fallbackAllowed=doc.fallbackAllowed && pid==p.id),p))
        done()
    }

    private fun replace(d: Draft) {
        draft.value=d
        saved["draft"]=d.id
        undo.clear()
        redo.clear()
        dirty=false
    }

    fun change(doc: DocumentContent,profile: HandwritingProfile?=null) {
        val before=draft.value ?: return
        if(doc.originalLayout!=null && doc.body!=before.doc.body) return
        if (doc.body.length>50000) {
            notice.value=tr("Maximal 50.000 Zeichen","Maximum 50,000 characters")
            return
        }
        undo.addLast(before)
        if (undo.size>40) undo.removeFirst()
        redo.clear()
        val p=profile ?: before.profile
        draft.value=before.copy(doc=doc.copy(selectedProfileId=p.id,profileRevision=p.revision,
            fallbackAllowed=doc.fallbackAllowed && p==before.profile && doc.body==before.doc.body && doc.mathLatex==before.doc.mathLatex),profile=p)
        changed()
    }
    fun shuffle() {
        val d=draft.value ?: return
        change(d.doc.copy(seed=UUID.randomUUID().leastSignificantBits))
        flush()
    }
    fun history(back: Boolean) {
        val from=if(back) undo else redo
        if (from.isEmpty()) return
        (if(back) redo else undo).addLast(draft.value ?: return)
        draft.value=from.removeLast()
        changed()
    }
    private fun changed() {
        dirty=true
        pending?.cancel()
        pending=viewModelScope.launch { delay(550); flush() }
    }
    private suspend fun persist(d: Draft) = writing.withLock {
        val old=dao.getById(d.id)
        val now=System.currentTimeMillis()
        val label=d.doc.title.ifBlank { d.doc.body.lineSequence().first().take(55).ifBlank { "A4" } }
        val row=DocumentEntity(d.id,label,old?.sourceType ?: "local","edited",d.doc.toJson(),d.profile.id,old?.createdAtEpochMs ?: now,now)
        if (old==null) dao.upsert(row) else dao.update(row)
        if (draft.value==d) dirty=false
    }
    fun flush() {
        if (!dirty) return
        val d=draft.value ?: return
        viewModelScope.launch {
            try { persist(d) } catch (_: Exception) { notice.value=tr("Speichern fehlgeschlagen","Save failed") }
        }
    }
    fun save(done: ()->Unit) = task(tr("Speichern","Saving")) {
        persist(requireNotNull(draft.value))
        notice.value=tr("Lokal gespeichert","Saved locally")
        done()
    }

    fun publish(paper: Paper?,choose: (() -> Unit)?=null,share: ((Intent)->Unit)?=null,book: Workbook=Workbook.QUICK) = task("PDF") {
        if (paper!=null) {
            val d=requireNotNull(draft.value)
            require(preview.value?.first==layoutKey(d) && preview.value?.second===paper)
            require(paper.missing.isEmpty() || d.doc.fallbackAllowed)
            persist(d)
        }
        val result=withContext(Dispatchers.IO) {
            if (paper==null) {
                val temp=File.createTempFile("sheet_",".pdf",directory)
                try { temp.outputStream().use { CompactSheet.write(it,book) }; temp }
                catch (e: Exception) { temp.delete(); throw e }
            } else PaperPainter(paper,app).export(directory,::progress)
        }
        if (choose!=null) {
            saved["pendingPdf"]=result.name
            choose()
        } else {
            val content=FileProvider.getUriForFile(app,app.packageName+".fileprovider",result)
            requireNotNull(share).invoke(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type="application/pdf"
                putExtra(Intent.EXTRA_STREAM,content)
                clipData=ClipData.newRawUri("PDF",content)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },null))
        }
    }

    // CreateDocument is launched only after rendering and closing all pages.
    fun finishSave(uri: Uri?) {
        val name=saved.remove<String>("pendingPdf") ?: return
        val file=File(directory,name)
        if (uri==null) {
            file.delete()
            return
        }
        task(tr("Datei schreiben","Writing file")) {
            try {
                withContext(Dispatchers.IO+NonCancellable) {
                    file.inputStream().use { input ->
                        requireNotNull(app.contentResolver.openOutputStream(uri,"wt")).use { out -> input.copyTo(out) }
                    }
                }
                notice.value=tr("PDF gespeichert","PDF saved")
            } finally { file.delete() }
        }
    }
}
