package com.handscript.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.data.local.HandScriptDatabase
import com.handscript.app.data.local.entity.*
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.sample.layerFile
import com.handscript.app.presentation.studio.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class LibraryDeviceTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun copyKeepsPageDataAndOwnsItsLayer() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,HandScriptDatabase::class.java).build()
        val dao=db.documentDao()
        val id=UUID.randomUUID().toString()
        val original=layerFile(context,id)
        var copy:java.io.File?=null
        try {
            val doc=DocumentContent(title="One",body="Example",layerId=id,seed=43,profileRevision=2)
            val row=DocumentEntity(id,"One","test","edited",doc.toJson(),"profile",123L,456L)
            dao.upsert(row)
            dao.upsertPages(listOf(DocumentPageEntity("demo",id,0,43,"payload")))
            assertTrue(runCatching { duplicateDocument(context,dao,row,"Two") }.isFailure)
            assertEquals(1,dao.contents().size)
            original.writeText("test-layer")
            val other=duplicateDocument(context,dao,row,"Two")
            copy=layerFile(context,other)
            assertNotEquals(id,other)
            dao.delete(id)
            assertTrue(original.delete())
            assertEquals("test-layer",copy.readText())
            val stored=dao.getById(other)!!
            assertEquals(doc.copy(layerId=other,title="Two"),DocumentContent.fromJson(stored.contentJson))
            assertEquals("payload",dao.pagesFor(other).single().payloadJson)
            assertTrue(dao.pagesFor(id).isEmpty())
        } finally {
            original.delete()
            copy?.delete()
            db.close()
        }
        Unit
    }

    @Test fun exampleIsOfflineAndHasNoProfileDependency() {
        for(text in listOf("Am See ist es still.\nDer Mond geht auf.","The lake is still.\nThe moon is rising.")) {
            val page=exampleSheet(text)
            assertTrue(page.missing.isEmpty())
            assertEquals(1,page.pages.size)
            assertTrue(page.pages.single().letters.isNotEmpty())
            assertTrue(page.pages.single().fitNotes.none { it.overflow })
        }
    }
}
