package com.handscript.app

import com.handscript.app.presentation.studio.AccountIndex
import com.handscript.app.presentation.studio.DocumentConflict
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.handwriting.model.*
import java.io.File
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class FlowContractTest {
    private val sample=Json.parseToJsonElement(File("../../ios/HandwritingTests/Fixtures/Flow-v1.json").readText()).jsonObject
    private val owner="00000000-0000-0000-0000-000000000001"
    private fun read(key:String)=AccountIndex.decode(sample.getValue(key).jsonObject,owner)

    @Test fun ownerAndUniqueness() {
        assertEquals(3L, read("state").cursor)
        assertThrows(IllegalArgumentException::class.java) { read("wrongOwner") }
        assertThrows(IllegalArgumentException::class.java) { read("duplicate") }
        assertEquals(listOf(409,410),sample.getValue("errors").jsonArray.map { it.jsonObject.getValue("code").jsonPrimitive.int })
    }

    @Test fun conflictSurvivesProcessRestartWithIndependentExerciseIds() {
        val id="00000000-0000-0000-0000-000000000002"
        val copy="00000000-0000-0000-0000-000000000003"
        val note=DocumentContent(newPaper=true,marginMm=19f,selectedProfileId=owner,profileRevision=42,
            seed=Long.MIN_VALUE,body="Änderung",solution=SolutionDocument(documentId=id))
        val original=DocumentConflict(id,note,copy,"Kopie von Weg")
        val json=DocumentContent.defaultJson
        val encoded=json.encodeToString(DocumentConflict.serializer(),original)
        val restored=json.decodeFromString<DocumentConflict>(encoded)
        assertEquals(original,restored)
        assertEquals(original.asCopy(),restored.asCopy())
        assertEquals(note.copy(title="Kopie von Weg",solution=SolutionDocument(documentId=copy)),restored.asCopy())
        assertEquals(id,note.solution?.documentId)
    }

    @Test fun conflictCannotOverwriteOriginalOrDuplicateAFileReference() {
        val id="00000000-0000-0000-0000-000000000002"
        val note=DocumentContent(newPaper=true)
        assertThrows(IllegalArgumentException::class.java) { DocumentConflict(id,note,id,"Kopie") }
        assertThrows(IllegalArgumentException::class.java) { DocumentConflict(id,note,"../other","Kopie") }
        assertThrows(IllegalArgumentException::class.java) { DocumentConflict(id,note.copy(layerId=id),owner,"Kopie") }
        assertThrows(IllegalArgumentException::class.java) { DocumentConflict(id,note,owner," ") }
    }

    @Test fun everyTemplateLabelSurvivesAccountTransfer() {
        val ink=AccountInk.decode(sample.getValue("ink").jsonPrimitive.content)
        val alphabet=com.handscript.app.document.sample.CompactSheet.alphabet
        val example=ink.forms.values.first().take(1)
        val all=ink.copy(forms=alphabet.associate { it.toString() to example })
        assertEquals(all,AccountInk.decode(all.encode()))
        assertTrue(";" in all.forms)
        assertThrows(IllegalArgumentException::class.java) { ink.copy(forms=mapOf(" " to example)).encode() }
    }

    @Test fun sharedMeasurementsAndEstimates() {
        val ink=AccountInk.decode(sample.getValue("ink").jsonPrimitive.content)
        assertEquals(ink,AccountInk.decode(ink.encode()))
        val p=ink.profile(requireNotNull(read("state").active),"Vorlage",1)
        assertTrue(p.usable())
        assertEquals(8,p.coverage().letters)
        assertFalse('z' in p.coverage().real)
        assertEquals(70f,p.variantsFor('ä').first().baseline,0.001f)
        assertThrows(IllegalArgumentException::class.java) { ink.copy(space=0f).encode() }
        val note=sample.getValue("note").jsonObject.getValue("content").jsonObject
        assertEquals(p.id,note.getValue("profile").jsonPrimitive.content)
        assertEquals(-9223372036854775807L,note.getValue("seed").jsonPrimitive.long)
    }
}
