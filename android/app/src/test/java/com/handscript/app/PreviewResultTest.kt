package com.handscript.app

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.HandwritingEngine
import com.handscript.app.handwriting.render.layout
import com.handscript.app.presentation.studio.Draft
import com.handscript.app.presentation.studio.renderPreview
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test

class PreviewResultTest {
    private val draft = Draft("preview",DocumentContent(body="1 + 1"),HandwritingProfile.create("Test"),false)

    @Test fun failedOrEmptyPreviewTerminatesAndCanBeRetriedLocally() {
        val failure = renderPreview(draft,0) { error("sample") }
        assertSame(draft,failure.key)
        assertNull(failure.paper)
        val valid = HandwritingEngine().layout(draft.doc,draft.profile)
        assertNull(renderPreview(draft,1) { valid.copy(pages=emptyList()) }.paper)
        val retry = renderPreview(draft,2) { valid }
        assertNotEquals(failure.attempt,retry.attempt)
        assertSame(valid,retry.paper)
    }

    @Test(expected = CancellationException::class)
    fun changingStyleCancelsOldLayoutWithoutReportingAnError() {
        renderPreview(draft,0) { throw CancellationException() }
    }
}
