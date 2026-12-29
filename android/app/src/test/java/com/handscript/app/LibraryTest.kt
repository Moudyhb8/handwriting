package com.handscript.app

import com.handscript.app.ai.local.LocalWorksheetSolver
import com.handscript.app.ai.local.sheet
import com.handscript.app.data.local.dao.DocumentSummary
import com.handscript.app.presentation.studio.*
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LibraryTest {
    @Test fun caseInsensitiveSearchAndChronologicalSort() {
        val rows=listOf(DocumentSummary("b","Zahlen",5),DocumentSummary("a","Äpfel",4),DocumentSummary("c","Zahlen",3))
        fun ids(order:DocumentOrder,query:String="")=libraryRows(rows,query,order,Locale.GERMAN).map { it.id }
        assertEquals(listOf("b","a","c"),ids(DocumentOrder.RECENT))
        assertEquals(listOf("a","b","c"),ids(DocumentOrder.TITLE))
        assertEquals(listOf("c","b"),ids(DocumentOrder.OLDEST," zAHL "))
        assertEquals(listOf("a"),ids(DocumentOrder.TITLE,"äpfel"))
        assertTrue(ids(DocumentOrder.RECENT,"xyz").isEmpty())
    }

    @Test fun titlesDoNotBecomePathsOrMultilineText() {
        assertEquals("Kapitel 2",validTitle("  Kapitel 2  "))
        for (invalid in listOf(" ", "a\tb", "a\nb", "a".repeat(101))) assertTrue(runCatching { validTitle(invalid) }.isFailure)
    }

    @Test fun copiesKeepSeedAndRevisionWithoutNewAiCall() = runBlocking {
        val doc=LocalWorksheetSolver().analyzeAndSolve("1) 3 + 5").copy(cloudRunId="prior-run")
            .sheet(782L).copy(selectedProfileId="personal",profileRevision=4)
        val copy=copiedContent(doc,"copy","Mathe")
        assertEquals(doc.solution!!.copy(documentId="copy"),copy.solution)
        assertEquals(doc.copy(title="Mathe",solution=copy.solution),copy)
        assertNotEquals(doc.solution.documentId,copy.solution!!.documentId)
    }
}
