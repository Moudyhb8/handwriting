package com.handscript.app.presentation.studio

import android.content.*
import com.handscript.app.ai.remote.AiRemoteException
import com.handscript.app.ai.local.sheet
import com.handscript.app.ai.local.recalculateLocal
import com.handscript.app.ai.remote.RemoteAiSolver
import com.handscript.app.auth.AuthRepository
import okhttp3.OkHttpClient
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
import kotlinx.serialization.json.*
import com.handscript.app.auth.FlowFailure
import javax.inject.Inject

fun tr(de: String,en: String) = if (com.handscript.app.i18n.AppLanguage.german) de else en

// ViewModels survive a language change. Resolve messages only when a screen displays them.
data class UiMessage(val de: String, val en: String) {
    val text: String get() = tr(de, en)
}
val writingFile = UiMessage("Datei schreiben", "Writing file")
val standard = HandwritingProfile.create("Standard","standard")

enum class PdfMode { SAMPLE, POSITIONED, NOTES, HOMEWORK }
data class PreviewResult(val key: Draft, val attempt: Int, val paper: Paper?)

// Missing result means still rendering. A result without a page is a terminal error.
internal fun renderPreview(key: Draft, attempt: Int, render: () -> Paper): PreviewResult {
    val result = try {
        render().takeIf { it.pages.isNotEmpty() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
    return PreviewResult(key, attempt, result)
}

data class Work(val label: UiMessage,val done: Int=0,val total: Int=0)
// Only converted pages require handwriting. Keep this decision across style changes.
internal fun TextLayout.needsLetters(kinds:List<String>) = pages.withIndex().any { (index,page) ->
    (kinds.isEmpty() || kinds.getOrNull(index) in listOf("mixed","text")) && requiresLetters(page.text)
}

data class Draft(val id:String,val doc:DocumentContent,val profile:HandwritingProfile,
    val needsLetters:Boolean = if(doc.pageKinds.any { it !in listOf("mixed","text") } && doc.originalLayout!=null)
        runCatching { TextLayout.fromSaved(requireNotNull(doc.originalLayout)).needsLetters(doc.pageKinds) }
            .getOrElse { requiresLetters(doc.body) }
    else requiresLetters(doc.body))

@HiltViewModel
class StudioModel @Inject constructor(
    @ApplicationContext context: Context,
    preferences: com.handscript.app.data.prefs.AppPreferences,
    private val saved: SavedStateHandle,
    private val auth: AuthRepository,
    private val http: OkHttpClient,
): ViewModel() {
    // This model and every delayed picker result belong to exactly one verified login.
    private val grant = auth.currentAccess()
    // A previous installation's unbound database and its layer files remain untouched.
    internal val owner = UUID.fromString(requireNotNull(auth.currentSession()).userId).toString()
    internal val app = object : android.content.ContextWrapper(context) {
        override fun getFilesDir(): File = File(context.noBackupFilesDir,"accounts/$owner").apply { mkdirs() }
    }
    private val database = androidx.room.Room.databaseBuilder(context,
        com.handscript.app.data.local.HandScriptDatabase::class.java,"account-$owner.db").build()
    val store = HandwritingProfileStore(app, preferences, database, ".$owner")
    private val dao = database.documentDao()
    internal fun authorized() = grant != null && auth.currentAccess() === grant
    internal fun requireAccess() {
        if (!authorized()) throw CancellationException("Session ended")
    }

    private val remote=RemoteAiSolver(auth,http)
    val luna=LunaFlow(remote)
    val lunaAvailable get() = com.handscript.app.BuildConfig.HW_LUNA && auth.isConfigured()
    val retryCloud=MutableStateFlow<Uri?>(null)
    private val resume = app.getSharedPreferences("worksheet-login-$owner", Context.MODE_PRIVATE)
    val pendingSheet = MutableStateFlow(resume.getString("uri", null)?.let(Uri::parse))
    init {
        if (System.currentTimeMillis() - resume.getLong("created", 0) !in 0L..3600000L) forgetSheet()
    }

    // Only the user's current selection survives an email round trip. Approval is never saved.
    fun rememberSheet(uri: Uri) {
        if (!authorized()) return
        if (pendingSheet.value == uri) return
        forgetSheet()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        val resolver = app.contentResolver
        val granted = app.isExternalDocument(uri) && resolver.persistedUriPermissions.none { it.uri == uri && it.isReadPermission } &&
            runCatching { resolver.takePersistableUriPermission(uri, flags) }.isSuccess
        resume.edit().putString("uri",uri.toString()).putBoolean("grant", granted)
            .putLong("created",System.currentTimeMillis()).apply()
        pendingSheet.value = uri
    }

    fun forgetSheet() {
        val uri = pendingSheet.value ?: return
        if (resume.getBoolean("grant",false)) runCatching {
            app.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        resume.edit().clear().apply()
        pendingSheet.value = null
        discardWorksheet(uri)
    }
    val waitingRun get() = waitingDocument?.solution?.cloudRunId.orEmpty()

    fun analyzeNotes(lines:List<NoteLine>,start:Int,base:HandwritingProfile) =
        task(UiMessage("Ausschnitte vorbereiten","Preparing samples")) {
            luna.identify(lines,start,base) {
                busy.value=Work(UiMessage("Luna ordnet Schriftproben zu","Luna is reading your samples"))
            }
        }

    fun previewNotes(approved:List<Approved>) =
        task(UiMessage("Vorschau erstellen","Preparing preview")) {
            try { luna.prepare(app,approved) }
            catch(e:CancellationException) { throw e }
            catch(e:AiRemoteException) { throw e }
            catch(_:Exception) { throw AiRemoteException("profile_failed") }
        }

    fun reportAi(id:String,category:String) =
        task(UiMessage("Meldung senden","Sending report")) { luna.report(id,category) }

    val recent = dao.summaries().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val busy = MutableStateFlow<Work?>(null)
    val notice = MutableStateFlow<UiMessage?>(null)
    val draft = MutableStateFlow<Draft?>(null)
    val notes = MutableStateFlow<List<NoteLine>>(emptyList())
    val incoming=saved.getStateFlow<Uri?>("inputPdf",null)
    val needsText=saved.getStateFlow("needsText",false)
    fun readyProfile(text:Boolean=needsText.value)=store.activeProfile()?.takeIf { it.coverage().fits(text) }
        ?: store.profiles.value.firstOrNull { it.coverage().fits(text) }

    private val staged=android.util.AtomicFile(File(app.filesDir,"waiting.json"))
    private var waitingDocument:DocumentContent?=null
    var resumeSetup=false
    val retryHomework=MutableStateFlow<Uri?>(null)
    val waitingMode get() = if(waitingDocument?.solution!=null) PdfMode.HOMEWORK else PdfMode.POSITIONED

    fun queuePdf(uri:Uri?) {
        if (uri != null && !authorized()) return
        waitingDocument?.layerId?.let { layerFile(app,it).delete() }
        waitingDocument=null
        staged.delete()
        saved["inputPdf"]=uri
        saved["needsText"]=false
    }

    private suspend fun stage(doc:DocumentContent) = withContext(Dispatchers.IO) {
        requireAccess()
        val bytes=doc.toJson().toByteArray()
        require(bytes.size<=2*1024*1024)
        val out=staged.startWrite()
        try {
            out.write(bytes)
            staged.finishWrite(out)
        } catch(e:Exception) {
            staged.failWrite(out)
            throw e
        }
    }

    val rejected=MutableStateFlow<UiMessage?>(null)
    val review = MutableStateFlow<List<Sample>>(emptyList())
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
    private val attempts = MutableStateFlow(0)
    val previewAttempt = attempts.asStateFlow()
    fun retryPreview() { attempts.update { it + 1 } }

    @OptIn(ExperimentalCoroutinesApi::class)
    val preview = draft.map { it?.let(::layoutKey) }.distinctUntilChanged()
        .combine(previewAttempt) { d, attempt -> d to attempt }
        .mapLatest { (key, attempt) ->
            if (key == null || !authorized()) null else {
                delay(180)
                withContext(Dispatchers.Default) {
                    requireAccess()
                    renderPreview(key, attempt) { preparePaper(key.doc, key.profile) }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Finish cleanup before opening files. New imports must never race the orphan sweep.
    private val startup=viewModelScope.async(Dispatchers.IO, start=CoroutineStart.LAZY) {
        requireAccess()
        val waiting=runCatching {
            val file=staged.baseFile
            require(System.currentTimeMillis()-file.lastModified() in 0..86400000L)
            require(file.length() in 1..2097152)
            val doc=DocumentContent.fromJson(staged.readFully().decodeToString())
            if(doc.solution!=null && doc.newPaper) doc to true else {
                require(layerFile(app,requireNotNull(doc.layerId)).isFile)
                val layout=TextLayout.fromSaved(requireNotNull(doc.originalLayout))
                doc to layout.needsLetters(doc.pageKinds)
            }
        }.getOrNull()?.takeIf { dao.getById(requireNotNull(it.first.layerId ?: it.first.solution?.documentId))==null }
        if(waiting==null) staged.delete()
        for(file in File(app.filesDir,"layers").listFiles().orEmpty()) {
            if(file.extension=="part" || (file.extension=="pdf" && file.nameWithoutExtension!=waiting?.first?.layerId &&
                dao.getById(file.nameWithoutExtension)==null)) file.delete()
        }
        clearAbandonedFiles(app.cacheDir)
        waiting
    }
    private var initialized=false
    private val replica by lazy { AccountReplica(app,owner,auth,requireNotNull(grant),store,dao) }
    internal val conflict get()=replica.conflict
    internal val comparison=MutableStateFlow<Pair<String,DocumentContent?>?>(null)
    internal fun deferConflict(item:DocumentConflict):Boolean {
        if (!authorized() || !conflict.compareAndSet(item,null)) return false
        comparison.value=null
        if (draft.value?.id!=item.id) return false
        pending?.cancel()
        dirty=false
        saved.remove<String>("draft")
        draft.value=null
        undo.clear()
        redo.clear()
        proposal.value=null
        return true
    }

    internal fun compareConflict(item:DocumentConflict)=task(UiMessage("Vergleichen","Compare")) {
        val latest=replica.compare(item)
        requireAccess()
        comparison.value=item.copyId to latest
    }

    internal fun saveConflict(item:DocumentConflict)=task(UiMessage("Kopie speichern","Saving copy")) {
        writing.withLock {
            pending?.cancel()
            replica.keepCopy(item)
            requireAccess()
            comparison.value=null
            if (draft.value?.id==item.id) {
                val doc=item.asCopy()
                val profile=doc.selectedProfileId?.let { store.get(it,doc.profileRevision) } ?: standard
                replace(Draft(item.copyId,doc,profile))
            }
        }
        notice.value=UiMessage("Kopie im Konto gespeichert","Copy saved to your account")
    }

    internal suspend fun refresh(index:AccountIndex) {
        requireAccess()
        writing.withLock { replica.pull(index, draft.value?.id) }
        requireAccess()
    }
    suspend fun initialize() {
        requireAccess()
        store.loadAll()
        requireAccess()
        if(initialized) return
        val waiting=startup.await()
        if(initialized) return
        initialized=true
        waitingDocument=waiting?.first
        if(waiting!=null) {
            saved["inputPdf"]=Uri.parse("pending:"+(waiting.first.layerId ?: waiting.first.solution?.documentId))
            saved["needsText"]=waiting.second
            resumeSetup=true
        } else if(incoming.value?.scheme=="pending") accessLost()
    }

    fun restore() {
        if (draft.value==null) saved.get<String>("draft")?.let { id -> open(id) {} }
    }

    private fun task(label: UiMessage, run: suspend ()->Unit) {
        if (!authorized()) return
        if (!busy.compareAndSet(null, Work(label))) return
        notice.value=null
        running=viewModelScope.launch {
            try { requireAccess(); run() }
            catch (e: CancellationException) { notice.value=UiMessage("Abgebrochen","Cancelled"); throw e }
            catch (e: AiRemoteException) { luna.failure.value=e.code }
            catch (e: FlowFailure) {
                notice.value=if (conflict.value!=null && e.status in listOf(409,410))
                    UiMessage("Änderung noch nicht gespeichert.","Change not saved yet.")
                else if (e.status==413) UiMessage(
                    "PDF oder Kontospeicher zu groß. Verkleinere das Dokument oder schaffe Platz.",
                    "PDF or account storage limit reached. Reduce the file size or free up space.")
                else if (e.status==409 || e.status==410)
                    UiMessage("Auf dem anderen Gerät wurde eine neuere Fassung gespeichert.",
                        "A newer version was saved on the other device.")
                else UiMessage("Noch nicht im Konto gespeichert. Verbindung prüfen und erneut versuchen.",
                    "Not saved to your account yet. Check the connection and try again.")
            }
            catch (e: ImagePage) {
                notice.value=UiMessage("Eine getippte PDF mit auswählbarem Text wählen.",
                    "Choose a typed PDF with selectable text.")
            } catch (_: InsufficientSpace) {
                notice.value=UiMessage("Mindestens 48 MB Speicher freigeben.","Free at least 48 MB of storage.")
            } catch (_: WrongSheet) {
                notice.value=UiMessage("Vorlage mit allen vier Eckmarken verwenden.","Use a Handwriting sheet with all four corner marks.")
            } catch (_: SecurityException) {
                notice.value=UiMessage("Passwortschutz oder fehlende Dateirechte.","Password protection or missing file access.")
            } catch (_: Exception) {
                notice.value=UiMessage("Vorgang fehlgeschlagen. PDF, Speicher und Rechte prüfen. Max. 32 MB, 50 Seiten.",
                    "Failed. Check PDF, storage and permissions. Limit 32 MB, 50 pages.")
            } finally { busy.value=null }
        }
    }
    private fun progress(a: Int,b: Int) {
        requireAccess()
        busy.update { it?.copy(done=a,total=b) }
    }
    fun cancel() { running?.cancel() }

    fun discardWorksheet(uri:Uri?) {
        if (uri!=null) WorksheetImages(app).release(uri)
    }

    fun read(uri: Uri, mode: PdfMode, cloud:Boolean=false, done: ()->Unit) = task(UiMessage("Einlesen","Reading")) {
        if (mode==PdfMode.NOTES || mode==PdfMode.SAMPLE) {
            busy.value=Work(UiMessage("Handschrift analysieren", "Analyzing handwriting"))
        }
        if (mode==PdfMode.NOTES) {
            luna.discard()
            notes.value=try { Notebook.read(app,input,uri,::progress) }
            catch(_:NoteLimit) {
                notice.value=UiMessage("Für Mitschriften bis zu sechs Seiten wählen.","Choose up to six pages of notes.")
                return@task
            }
            if(notes.value.isEmpty()) {
                notice.value=UiMessage("Keine Zeilen gefunden. Importiere eine weitere Seite mit gut lesbaren Notizen.",
                    "No lines found. Use dark ink on light paper.")
                return@task
            }
        } else if (mode==PdfMode.SAMPLE) {
            review.value=input.samples(uri,::progress)
        } else {
            val homework=mode==PdfMode.HOMEWORK
            val prepared=waitingDocument?.takeIf { mode==waitingMode }
            waitingDocument=null
            val id=prepared?.layerId ?: prepared?.solution?.documentId ?: UUID.randomUUID().toString()
            var kept=false
            try {
                val inputDoc=prepared ?: if(homework) {
                    busy.value=Work(UiMessage("Aufgaben lesen","Reading worksheet"))
                    saved["needsText"]=true
                    val result=if(cloud) {
                        try {
                            luna.solve(input,uri,::progress) {
                                busy.value=Work(UiMessage("Luna löst die Aufgaben","Luna is solving the worksheet"))
                            }
                        } catch(e:AiRemoteException) {
                            retryCloud.value=uri
                            throw e
                        }
                    } else {
                        throw AiRemoteException("not_configured")
                    }
                    cooldown()
                    val sheet=result.copy(documentId=id).sheet(UUID.randomUUID().leastSignificantBits)
                    if(cloud && sheet.body.length>50000) throw AiRemoteException("limit_size")
                    sheet
                } else prepareInput(uri,id) ?: return@task
                val base=readyProfile(needsText.value)
                if(base==null) {
                    stage(inputDoc)
                    waitingDocument=inputDoc
                    kept=true
                    done()
                    return@task
                }
                val profile=completeProfile(base)
                store.setActiveAsync(profile.id)
                val doc=inputDoc.copy(selectedProfileId=profile.id,profileRevision=profile.revision)
                val imported=Draft(id,doc,profile,needsText.value)
                flush()
                withContext(NonCancellable) {
                    persist(imported)
                    kept=true
                }
                replace(imported)
                queuePdf(null)
            } catch (e: PdfAccessLost) {
                if(homework) notice.value=UiMessage("Kein Zugriff. Aufgabenblatt erneut wählen.","Access lost. Select the worksheet again.")
                else accessLost()
                return@task
            } catch (e: SecurityException) {
                queuePdf(null)
                notice.value=UiMessage("Entferne den Passwortschutz und importiere die PDF erneut.",
                    "Remove password protection and import the PDF again.")
                return@task
            } catch (e: IllegalArgumentException) {
                queuePdf(null)
                notice.value=UiMessage("Wähle eine gültige PDF mit bis zu 50 Seiten und 32 MB.",
                    "Choose a valid PDF of up to 50 pages and 32 MB.")
                return@task
            } catch (e: InsufficientSpace) {
                throw e
            } catch (e: java.io.IOException) {
                queuePdf(null)
                notice.value=UiMessage("PDF nicht sicher trennbar. Bitte als einfache Text-PDF exportieren.",
                    "PDF layers could not be separated. Export a simple text PDF.")
                return@task
            } finally {
                if(!kept) {
                    if(homework && !cloud && prepared==null && currentCoroutineContext().isActive) retryHomework.value=uri
                    layerFile(app,id).delete()
                    queuePdf(null)
                }
                if (homework && retryCloud.value!=uri && retryHomework.value!=uri) discardWorksheet(uri)
                if (pendingSheet.value == uri && retryCloud.value == null) forgetSheet()
            }
        }
        done()
    }

    private suspend fun prepareInput(uri:Uri,id:String):DocumentContent? {
        val (layout,kinds)=input.layered(uri,id,::progress)
        val convertible=layout.pages.filterIndexed { i,_ -> kinds[i] in listOf("mixed","text") }
        if(convertible.isEmpty()) {
            queuePdf(null)
            rejected.value=if(kinds.all { it=="image" }) UiMessage(
                "Wähle eine getippte PDF mit markierbarem Text. Eigene Notizen gehören zur Schrifteinrichtung.",
                "Choose a typed PDF with selectable text. Import handwritten notes in handwriting setup.")
            else UiMessage("Exportiere die Quelle als einfache Text-PDF und versuche es erneut.",
                "Export the source as a simple text PDF and try again.")
            return null
        }
        saved["needsText"]=layout.needsLetters(kinds)
        val packed=withContext(Dispatchers.Default) { java.util.Base64.getEncoder().encodeToString(layout.pack()) }
        val first=convertible.first()
        val start=first.anchors.maxByOrNull { it.pt }?.offset ?: 0
        val title=first.text.substring(start).substringBefore('\n').take(65).trim()
        return DocumentContent(body=layout.body,title=title,originalLayout=packed,layerId=id,
            renderVersion=4,pageKinds=kinds,pageCount=kinds.size,
            seed=UUID.randomUUID().leastSignificantBits,naturalness=.8f)
    }

    private fun accessLost() {
        queuePdf(null)
        rejected.value=UiMessage("Kein Zugriff mehr auf diese PDF. Bitte die Datei erneut auswählen.",
            "Access to this PDF was lost. Select the file again.")
    }

    fun imported(): HandwritingProfile {
        val fields=review.value
        val uncertain=fields.filter { it.quality==Quality.EDGE || it.quality==Quality.UNCLEAR }
        return HandwritingProfile.create("Goodnotes").addSamples(fields.mapNotNull { it.glyph })
            .flagUncertain(uncertain.joinToString("") { it.char.toString() })
    }

    private suspend fun completeProfile(p:HandwritingProfile,save:Boolean=false):HandwritingProfile {
        val enriched=withContext(Dispatchers.Default) { LetterDrafts.complete(app,p) }
        // An enrichment during rendering never creates an unconfirmed profile revision.
        if (!save) return enriched
        replica.publish(enriched)
        requireAccess()
        return store.save(enriched)
    }

    fun importProfile(uri:Uri,done:()->Unit) = task(UiMessage("Schriftprofil","Writing profile")) {
        val p=try {
            withContext(Dispatchers.IO) {
                require(app.isExternalDocument(uri))
                requireNotNull(app.contentResolver.openInputStream(uri)).use(TraceProfile::read)
            }
        } catch(e:CancellationException) { throw e }
        catch(_:Exception) {
            notice.value=UiMessage("Ungültiges Profil. Wähle eine Handwriting-JSON-Datei bis 1 MB.",
                "Invalid profile. Choose a Handwriting JSON file up to 1 MB.")
            return@task
        }
        val updated=completeProfile(p,true)
        store.setActiveAsync(updated.id)
        done()
    }

    fun saveProfile(profile:HandwritingProfile,done:()->Unit) = task(UiMessage("Speichern","Saving")) {
        val updated=try { completeProfile(profile,true) }
            catch(e:CancellationException) { throw e }
            catch(e:FlowFailure) { throw e }
            catch(e:Exception) {
                if(luna.preview.value!=null) throw AiRemoteException("profile_failed")
                throw e
            }
        store.setActiveAsync(updated.id)
        review.value=emptyList()
        done()
    }

    fun removeProfile(id: String) = task(UiMessage("Löschen","Deleting")) {
        replica.remove(id)
        store.delete(id)
        draft.value?.let { d ->
            if (d.profile.id==id) {
                draft.value=d.copy(profile=standard,doc=d.doc.copy(selectedProfileId=standard.id,profileRevision=0,fallbackAllowed=false))
            }
        }
        undo.removeAll { it.profile.id==id }
        redo.removeAll { it.profile.id==id }
    }
    fun select(id: String) = task(UiMessage("Schrift","Writing")) { replica.activate(id); store.setActiveAsync(id) }
    fun rename(id:String,title:String) = task(UiMessage("Umbenennen","Renaming")) {
        writing.withLock {
            val label=validTitle(title)
            val row=requireNotNull(dao.getById(id))
            val current=draft.value?.takeIf { it.id==id }
            val content=current?.doc ?: DocumentContent.fromJson(row.contentJson)
            val updated=content.copy(title=label)
            val renamed=row.copy(title=label,contentJson=updated.toJson(),updatedAtEpochMs=System.currentTimeMillis())
            if (updated.newPaper && updated.layerId==null && updated.originalLayout==null) replica.publish(renamed,updated)
            dao.update(renamed)
            if(current!=null) {
                pending?.cancel()
                replace(current.copy(doc=updated))
            }
        }
        notice.value=UiMessage("Name gespeichert","Name saved")
    }

    fun duplicate(id:String) = task(UiMessage("Kopie erstellen","Making a copy")) {
        writing.withLock {
            val row=requireNotNull(dao.getById(id))
            val name=tr("Kopie von ","Copy of ")+row.title
            if (replica.showIfUnresolved(id)) return@task
            val copyId=withContext(Dispatchers.IO) { duplicateDocument(app,dao,row,name.take(100)) }
            val copy=requireNotNull(dao.getById(copyId))
            val content=DocumentContent.fromJson(copy.contentJson)
            if (content.newPaper && content.originalLayout==null && content.layerId==null)
                replica.publish(copy,content)
        }
        notice.value=UiMessage("Kopie gespeichert","Copy saved")
    }

    fun remove(id: String) = task(UiMessage("Löschen","Deleting")) { writing.withLock {
        replica.remove(id)
        if (draft.value?.id==id) {
            pending?.cancel()
            draft.value=null
            dirty=false
            saved.remove<String>("draft")
        }
        dao.delete(id)
        if(runCatching { UUID.fromString(id).toString()==id }.getOrDefault(false)) layerFile(app,id).delete()
    } }

    fun open(id: String,done: ()->Unit) = task(UiMessage("Öffnen","Opening")) {
        // Preserve unsaved changes before replacing the editor. A different device may
        // have advanced this exact document since the last background refresh.
        if (replica.showIfUnresolved(id)) return@task
        if (dirty) persist(requireNotNull(draft.value))
        val row=writing.withLock {
            val current=AccountIndex.decode(auth.flowRequest(requireNotNull(grant),"state"),owner)
            requireAccess()
            replica.pull(current,null)
            requireAccess()
            requireNotNull(dao.getById(id))
        }
        val stored=DocumentContent.fromJson(row.contentJson)
        val cloudSolution=stored.solution?.takeIf { it.cloudRunId.isNotBlank() && stored.newPaper }
        val doc=cloudSolution?.let { stored.copy(body=it.sheet(stored.seed).body) } ?: stored
        val pid=doc.selectedProfileId ?: row.handwritingProfileId
        val p=if (pid==null) store.activeProfile() ?: standard else store.get(pid,doc.profileRevision) ?: standard
        if (p==standard && pid!=null && pid!=standard.id)
            notice.value=UiMessage("Schrift gelöscht. Bitte neu wählen.","Profile deleted. Choose a new one.")
        replace(Draft(id,doc.copy(selectedProfileId=p.id,profileRevision=p.revision,
            fallbackAllowed=doc.fallbackAllowed && pid==p.id),p))
        done()
    }

    private fun replace(d: Draft) {
        proposal.value=null
        draft.value=d
        saved["draft"]=d.id
        undo.clear()
        redo.clear()
        dirty=false
    }

    fun change(doc: DocumentContent,profile: HandwritingProfile?=null) {
        if (!authorized()) return
        val before=draft.value ?: return
        if(doc.body!=before.doc.body || doc.originalLayout!=before.doc.originalLayout || doc.mathLatex!=before.doc.mathLatex) return
        if (doc.body.length>50000) {
            notice.value=UiMessage("Maximal 50.000 Zeichen","Maximum 50,000 characters")
            return
        }
        undo.addLast(before)
        if (undo.size>40) undo.removeFirst()
        redo.clear()
        val p=profile ?: before.profile
        draft.value=before.copy(doc=doc.copy(selectedProfileId=p.id,profileRevision=p.revision,
            fallbackAllowed=doc.fallbackAllowed && p==before.profile && doc.newPaper==before.doc.newPaper && doc.body==before.doc.body && doc.mathLatex==before.doc.mathLatex),profile=p)
        changed()
    }
    fun correctLocal(source: Draft, position: Int, question: String) =
        task(UiMessage("Aufgabe prüfen", "Checking exercise")) {
            if (draft.value !== source) return@task
            val copyTitle = tr("Korrektur · ", "Correction · ") + source.doc.title
            val revised = withContext(Dispatchers.Default) {
                source.doc.recalculateLocal(position, question, copyTitle)
            }
            if (revised == null) {
                notice.value = UiMessage(
                    "Keine sichere Lösung. Prüfe Zahlen und Rechenzeichen in der Aufgabe.",
                    "No verified result. Check the numbers and operators in the exercise."
                )
                return@task
            }
            if (draft.value !== source) return@task
            val next = Draft(requireNotNull(revised.solution).documentId, revised, source.profile)
            // Flush unsaved style edits before switching to a new, independent document.
            withContext(NonCancellable) {
                if (dirty) persist(source, auto = true)
                if (draft.value === source) {
                    persist(next)
                    if (draft.value === source) replace(next)
                }
            }
            if (draft.value === next) notice.value = UiMessage(
                "Korrektur als Kopie gespeichert", "Correction saved as a copy"
            )
        }

    internal val proposal=MutableStateFlow<com.handscript.app.ai.remote.ExerciseReply?>(null)
    internal val nextReviewAt = MutableStateFlow(0L)
    private fun cooldown() { nextReviewAt.value=android.os.SystemClock.elapsedRealtime()+5_100L }
    internal fun revision(id:String)=replica.base(id)
    internal fun review(source:Draft,key:String,question:String,revise:Boolean) =
        task(UiMessage("Aufgabe prüfen","Checking exercise")) {
            if (draft.value !== source || !lunaAvailable || android.os.SystemClock.elapsedRealtime()<nextReviewAt.value) return@task
            if (dirty) persist(source,auto=true)
            val basis=revision(source.id)
            if (basis<=0 || draft.value !== source) return@task
            val result=remote.review(owner,source.id,basis,key,question,revise,
                com.handscript.app.i18n.AppLanguage.current)
            requireAccess()
            cooldown()
            if (draft.value === source && basis==revision(source.id)) proposal.value=result
        }

    internal fun accept(source:Draft,answer:com.handscript.app.ai.remote.ExerciseReply,done:()->Unit) =
        task(UiMessage("Im Konto speichern","Saving to account")) {
            if (draft.value !== source || proposal.value !== answer) return@task
            val next=source.copy(doc=answer.preview(source.doc,revision(source.id)))
            pending?.cancel()
            persist(next,proposalOnly=true)
            requireAccess()
            if (draft.value !== source) return@task
            undo.addLast(source)
            redo.clear()
            draft.value=next
            dirty=false
            proposal.value=null
            done()
            notice.value=UiMessage("Im Konto gespeichert","Saved to your account")
        }

    fun shuffle() {
        val d=draft.value ?: return
        change(d.doc.copy(seed=UUID.randomUUID().leastSignificantBits))
        flush()
    }
    fun history(back: Boolean) {
        if (!authorized()) return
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
    private suspend fun persist(d: Draft,auto:Boolean=false,proposalOnly:Boolean=false) = writing.withLock {
        requireAccess()
        if(auto && (draft.value!=d || !dirty)) return@withLock
        val old=dao.getById(d.id)
        val now=System.currentTimeMillis()
        val label=d.doc.title.ifBlank { d.doc.body.lineSequence().first().take(55).ifBlank { "A4" } }
        val row=DocumentEntity(d.id,label,old?.sourceType ?: "local","edited",d.doc.toJson(),d.profile.id,old?.createdAtEpochMs ?: now,now)
        val portable=d.doc.layerId == null && d.doc.originalLayout == null && d.doc.newPaper
        if (proposalOnly) {
            require(portable)
            replica.publish(row,d.doc)
            requireAccess()
        }
        if (old==null) dao.upsert(row) else dao.update(row)
        if (portable && !proposalOnly) replica.publish(row,d.doc)
        if (draft.value==d) dirty=false
    }
    fun flush() {
        if (!dirty || !authorized()) return
        val d=draft.value ?: return
        viewModelScope.launch {
            try { persist(d,auto=true) }
            catch(e:CancellationException) { throw e }
            catch (_: Exception) {
                if (conflict.value?.id!=d.id) notice.value=UiMessage("Speichern fehlgeschlagen","Save failed")
            }
        }
    }
    fun save(done: ()->Unit) = task(UiMessage("Speichern","Saving")) {
        persist(requireNotNull(draft.value))
        notice.value=if (draft.value?.doc?.let { it.newPaper && it.layerId==null && it.originalLayout==null }==true)
            UiMessage("Im Konto gespeichert","Saved to your account") else UiMessage("Lokal gespeichert","Saved locally")
        done()
    }

    // A previous process or signed-out user cannot authorize a persisted filename.
    private var pendingPdf: File? = null
    private val shared = mutableMapOf<Uri, File>()

    override fun onCleared() {
        running?.cancel()
        pending?.cancel()
        luna.discard()
        pendingPdf?.delete()
        pendingPdf = null
        shared.forEach { (uri, file) ->
            runCatching { app.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            file.delete()
        }
        shared.clear()
        forgetSheet()
        database.close()
    }

    internal fun hasSavedPdf(id:String)=authorized() && replica.hasPdf(id)
    internal suspend fun attachExport(d:Draft,file:File,basis:Int) = writing.withLock {
        requireAccess()
        if (d!==draft.value || dirty) throw FlowFailure(409)
        replica.attach(d.id,basis,file)
    }
    internal suspend fun downloadExport(d:Draft,target:File) {
        requireAccess()
        check(d===draft.value)
        replica.download(d.id,target)
        requireAccess()
    }
    internal fun saveExistingPdf(d:Draft,choose:()->Unit) =
        task(UiMessage("PDF laden","Loading PDF")) {
            if (pendingPdf!=null || d!==draft.value) return@task
            val target=File.createTempFile("paper_",".pdf",directory)
            try {
                downloadExport(d,target)
                pendingPdf=target
                choose()
            } catch (e:Exception) {
                pendingPdf=null
                target.delete()
                throw e
            }
        }

    fun publish(paper: Paper?,choose: (() -> Unit)?=null,share: ((Intent)->Unit)?=null,book: Workbook=Workbook.QUICK,included:Set<Char>?=null) =
        prepareExport(paper, choose, share, book, included, false)

    fun publishExample(paper: Paper, choose: () -> Unit) =
        prepareExport(paper, choose, null, Workbook.QUICK, null, true)

    private fun prepareExport(paper: Paper?, choose: (() -> Unit)?, share: ((Intent)->Unit)?,
                              book: Workbook, included: Set<Char>?, example: Boolean) = task(UiMessage("PDF vorbereiten","Preparing PDF")) {
        if (pendingPdf != null) return@task
        val selected=draft.value?.takeIf { paper!=null && !example && it.doc.newPaper &&
            it.doc.layerId==null && it.doc.originalLayout==null }
        if (paper!=null && !example) {
            val d=requireNotNull(draft.value)
            val visible = preview.value
            require(visible != null && visible.key == layoutKey(d) &&
                visible.attempt == previewAttempt.value && visible.paper === paper)
            require(paper.missing.isEmpty())
            persist(d)
        }
        val basis=selected?.let { revision(it.id) }
        deliverTemporary(create = {
            requireAccess()
            if (paper==null) {
                val temp=File.createTempFile("sheet_",".pdf",directory)
                try { temp.outputStream().use { CompactSheet.write(it,book,included) }; requireAccess(); temp }
                catch (e: Exception) { temp.delete(); throw e }
            } else {
                val result=PaperPainter(paper,app).export(directory,::progress)
                try {
                    if (selected!=null) attachExport(selected,result,requireNotNull(basis))
                    result
                } catch (e:Exception) {
                    result.delete()
                    throw e
                }
            }
        }, discard = {
            pendingPdf=null
            it.delete()
        }) { result ->
            requireAccess()
            if (choose!=null) {
                pendingPdf=result
                choose()
            } else {
                val content=FileProvider.getUriForFile(app,app.packageName+".fileprovider",result)
                requireAccess()
                shared[content] = result
                requireNotNull(share).invoke(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type="application/pdf"
                    putExtra(Intent.EXTRA_STREAM,content)
                    clipData=ClipData.newRawUri("PDF",content)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },null))
            }
        }
    }

    // CreateDocument is launched only after rendering and closing all pages.
    fun finishSave(uri: Uri?) = finishSave(uri) {}

    fun finishSave(uri: Uri?, onSaved: () -> Unit) {
        val file=pendingPdf ?: return
        pendingPdf=null
        if (uri==null || !authorized() || busy.value != null) {
            file.delete()
            return
        }
        task(writingFile) {
            try {
                withContext(Dispatchers.IO) {
                    requireAccess()
                    require(app.isExternalDocument(uri))
                    val job = currentCoroutineContext()
                    writeExport(file, { job.ensureActive(); requireAccess() }) { app.contentResolver.openOutputStream(uri,"wt") }
                }
                requireAccess()
                notice.value=UiMessage("PDF gespeichert","PDF saved")
                onSaved()
            } catch(e: CancellationException) { throw e }
            catch(_:Exception) {
                notice.value=UiMessage("Speichern fehlgeschlagen. Wähle einen anderen Speicherort und versuche es erneut.",
                    "Could not save. Choose a different location and try again.")
            } finally { file.delete() }
        }
    }
}

internal fun writeExport(file:File,checkAccess:()->Unit = {},open:()->java.io.OutputStream?) {
    checkAccess()
    file.inputStream().use { source ->
        checkAccess()
        requireNotNull(open()).use { dest ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var written = 0L
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                checkAccess()
                dest.write(buffer,0,count)
                written += count
            }
            checkAccess()
            check(written==file.length())
            dest.flush()
        }
    }
}
