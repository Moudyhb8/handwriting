package com.handscript.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.auth.*
import com.handscript.app.document.sample.*
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.KeyStore
import java.util.UUID

/** Synthetic files, disposable keystore alias and an interceptor that never opens a socket. */
class PrivacyStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val item = Uri.parse("content://picker.invalid/test")

    @Test fun shareBoundaryRejectsPrivateAndPartialSelections() {
        val own = context.packageName + ".fileprovider"
        for (invalid in listOf("file:///example.pdf", "https://example.invalid/sheet",
            "content:///x", "content://$own/exports/a.pdf", "content://10@$own/worksheets/a.pdf")) {
            val uri = Uri.parse(invalid)
            assertFalse(context.isExternalDocument(uri))
            val intent = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM,uri)
            assertTrue(context.sharedDocuments(intent,1).isEmpty())
        }
        val mixed = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            clipData = ClipData.newRawUri("test",item).apply { addItem(ClipData.Item("unrelated")) }
        }
        assertTrue(context.sharedDocuments(mixed,6).isEmpty())
        val valid = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            clipData = ClipData.newRawUri("test",item).apply { addItem(ClipData.Item(item)) }
        }
        assertTrue(context.sharedDocuments(valid,1).isEmpty())
        assertEquals(listOf(item,item),context.sharedDocuments(valid,2))
        val single = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM,item)
        assertEquals(listOf(item),context.sharedDocuments(single,1))
    }

    @Test fun providerCannotSharePersistedFilesOrArbitraryCache() {
        val authority = context.packageName + ".fileprovider"
        for (directory in listOf(context.filesDir,context.cacheDir,context.noBackupFilesDir)) {
            val file = File.createTempFile("privacy_",".pdf",directory)
            try {
                assertTrue(runCatching { FileProvider.getUriForFile(context,authority,file) }
                    .exceptionOrNull() is IllegalArgumentException)
            } finally { file.delete() }
        }
        val camera = WorksheetImages(context)
        val photo = camera.newFile()
        try {
            camera.finishCamera(photo)
            assertFalse(context.isExternalDocument(camera.uri(photo)))
            assertTrue(photo.isFile)
        } finally { photo.delete() }
    }

    @Test fun abandonedCacheSweepPreservesRecentAndUnrelatedFiles() {
        val root = Files.createTempDirectory(context.cacheDir.toPath(),"v9-").toFile()
        val now = 1_800_000_000_000L
        fun sample(path: String, hours: Int): File = File(root,path).apply {
            parentFile!!.mkdirs()
            writeText("synthetic")
            check(setLastModified(now - hours * 3_600_000L))
        }
        try {
            val discard = listOf(sample("hw_in_012.pdf",0),sample("exports/paper_17.part",1),
                sample("exports/paper_18.pdf",25),sample("worksheets/sheet_15.pdf",25),
                sample("worksheets/sheet_16.image",26),sample("worksheets/sheet_17.jpg",27))
            val retain = listOf(sample("worksheets/sheet_99.pdf",24),sample("exports/sheet_18.pdf",1),
                sample("exports/user.pdf",30),sample("hw_in_other.pdf",30),
                sample("worksheets/sheet_10.txt",30),sample("worksheets/other/sheet_16.jpg",30))
            clearAbandonedFiles(root,now)
            assertTrue(discard.none { it.exists() })
            assertTrue(retain.all { it.isFile })
        } finally { root.deleteRecursively() }
    }

    @Test fun cancelledHandoffAndFailedPickerCleanUpOnlyUnclaimedCopies() = runBlocking {
        val copies = mutableListOf<File>()
        fun create() = File.createTempFile("transfer_",".pdf",context.cacheDir).also { copies.add(it) }
        try {
            val job = launch {
                deliverTemporary({ create().also { currentCoroutineContext().cancel() } },
                    { it.delete() }, { fail("Unexpected handoff") })
            }
            job.join()
            assertTrue(job.isCancelled)
            assertFalse(copies.single().exists())
            val failed = runCatching {
                deliverTemporary({ create() }, { it.delete() }, { error("Unavailable") })
            }
            assertTrue(failed.isFailure)
            assertFalse(copies[1].exists())
            deliverTemporary({ create() }, { it.delete() }, { assertTrue(it.exists()) })
            assertTrue(copies[2].isFile)
        } finally { copies.forEach { it.delete() } }
        Unit
    }

    private val origin = "https://example.invalid"
    private val alias = "v9-test-" + UUID.randomUUID()
    private val prefs = context.getSharedPreferences(alias,Context.MODE_PRIVATE)
    private val vault = SessionVault(context,origin,alias)
    private fun removeTestRecord() {
        context.deleteSharedPreferences(alias)
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)
    }

    @Test fun vaultSeparatesOriginsAndRemovesSession() {
        try {
            val session = AuthSession("sample-access","sample-refresh","v9","demo@example.invalid",1000L)
            vault.write(StoredAuth(session))
            val record = requireNotNull(prefs.getString("record",null))
            val decoded = android.util.Base64.decode(record,android.util.Base64.NO_WRAP).decodeToString()
            assertFalse(decoded.contains(session.accessToken))
            assertFalse(decoded.contains(session.refreshToken))
            assertFalse(decoded.contains(session.email))
            assertTrue(runCatching { SessionVault(context,"https://other.invalid",alias).read() }.isFailure)
            assertEquals(session.userId,vault.read().session?.userId)
            vault.write(StoredAuth())
            assertFalse(prefs.contains("record"))
        } finally { removeTestRecord() }
    }

    @Test fun expiredVerifierRemovedBeforeNetwork() = runBlocking {
        val client = OkHttpClient.Builder().addInterceptor { throw AssertionError("Unexpected call") }.build()
        val auth = AuthRepository(context,client,origin,"synthetic",alias) { 3701L }
        try {
            vault.write(StoredAuth(pending = PendingLink("reset","synthetic",100L)))
            val callback = Uri.parse(context.packageName + ".auth://callback/reset?code=unused")
            assertTrue(auth.complete(callback) is AuthResult.Error)
            assertFalse(prefs.contains("record"))
        } finally { removeTestRecord() }
    }

    @Test fun authResponseBoundedWithoutEchoingProviderData() = runBlocking {
        val response = """{"access_token":"sample","refresh_token":"sample","expires_in":120,
            "user":{"id":"synthetic","email":"fake@example.invalid"}}""" + " ".repeat(262144)
        val client = OkHttpClient.Builder().addInterceptor {
            Response.Builder().request(it.request()).protocol(Protocol.HTTP_1_1).code(200)
                .message("test").body(response.toResponseBody()).build()
        }.build()
        val auth = AuthRepository(context,client,origin,"synthetic",alias) { 1234L }
        try {
            val result = auth.signIn("demo@example.invalid","sample")
            assertTrue(result is AuthResult.Error)
            assertFalse((result as AuthResult.Error).message.contains("example.invalid"))
            assertNull(auth.currentSession())
            assertFalse(prefs.contains("record"))
        } finally { removeTestRecord() }
    }
}
