package com.handscript.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.handscript.app.ai.local.*
import com.handscript.app.ai.SolutionDocumentValidator
import com.handscript.app.ai.model.ExerciseSolution
import com.handscript.app.ai.model.SolutionDocument
import com.handscript.app.ai.model.SolutionStep
import com.handscript.app.ai.remote.AnswerMode
import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.document.sample.*
import com.handscript.app.handwriting.model.HandwritingProfile
import com.handscript.app.handwriting.render.estimate
import com.handscript.app.handwriting.render.withHandEstimates
import com.handscript.app.presentation.studio.standard
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Isolated opt-in test. No network client and no changes to the saved answers or profile. */
class ContinuationWorksheetTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dir get() = File(context.cacheDir, "v35-review").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true }
    private fun cache(path: String) = File(context.cacheDir, path)
    private fun uri(file: File) =
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)

    private fun original() = DocumentContent.fromJson(cache("sample-replay/doc.json").readText())
    private fun profile(original: DocumentContent) =
        json.decodeFromString<HandwritingProfile>(cache("sample-replay/profile.json").readText()).also {
            check(it.id == original.selectedProfileId && it.revision == original.profileRevision)
        }

    private suspend fun write(name: String, document: DocumentContent, pen: HandwritingProfile) {
        val paper = preparePaper(document, pen)
        assertTrue(paper.pages.isNotEmpty())
        assertTrue(paper.expressionWarnings.toString(), paper.expressionWarnings.isEmpty())
        File(dir,"$name.txt").writeText(document.body)
        val painter = PaperPainter(paper, context)
        val pdf = painter.export(dir) { _, _ -> }
        try {
            ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                PdfRenderer(fd).use { assertEquals(paper.pages.size, it.pageCount) }
            }
            pdf.copyTo(File(dir, "$name.pdf"), overwrite = true)
        } finally { pdf.delete() }
        val size = paper.dimensions(0)
        val preview = Bitmap.createBitmap((size.pageWidthPt*2).toInt(), (size.pageHeightPt*2).toInt(), Bitmap.Config.ARGB_8888)
        try {
            preview.eraseColor(Color.WHITE)
            painter.draw(Canvas(preview).apply { scale(2f,2f) }, 0)
            File(dir,"$name.png").outputStream().use { check(preview.compress(Bitmap.CompressFormat.PNG,100,it)) }
        } finally { preview.recycle() }
    }

    @Test fun renderSaved() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("v35") == "replay")
        val baseline = original()
        val saved = json.decodeFromString<SolutionDocument>(cache("v3-answer/fresh.json").readText())
        check(saved.cloudRunId.isNotBlank() && saved.cloudRunId != baseline.solution?.cloudRunId)
        val input = PdfInput(context).lunaInput(uri(cache("exports/v3-worksheet.pdf"))) { _, _ -> }
        val checked = HybridWorksheetSolver().check(input.local, saved, setOf(1))
        val body = checked.sheet(baseline.seed).body
        assertEquals(saved.exercises.map { it.finalResult }, checked.exercises.map { it.finalResult })
        assertTrue(body.indexOf("v = s/t") in 0 until body.indexOf("v = 12 km"))
        assertTrue(listOf("08:28", "50 min", "30 km/h", "08:37", "2 Minuten", "KI-Lernhilfe").all { it in body })
        assertEquals(5, body.lines().count { '\t' in it })
        assertFalse("wird in Stunden umgerechnet" in body)
        write("compact", baseline.copy(body=body, solution=checked), profile(baseline))
    }

    @Test fun renderExtendedSubjects() = runBlocking {
        assumeTrue(context.packageName == "com.handscript.app.authpreview")
        val pen = standard.withGlyph(standard.estimate('a')).withHandEstimates()
        for (en in listOf(false,true)) {
            val lang = if (en) "en" else "de"
            val questions = if (en) listOf(
                "Count the oxygen atoms in 9 molecules of CO₂.",
                "Find the sum of the infinite geometric series with first term 8 and ratio 1/5. Explain convergence.",
                "Prove that the sum of n and n + 4 is even for every integer n.",
                "Find the sum of the infinite geometric series with first term 8 and ratio 5/5. Explain convergence.",
                "Calculate 42 + 19",
                "Find the number of birds in a survey of 6 ducks, 8 cats and 11 owls. Only owls and ducks count as birds here.",
                "Compare these fictional records, “school built 1950” and “park opened 1938”. What is the difference between the year numbers?",
                "Identify the finite German verb in “Der große Hund läuft.”",
                "Identify the adjective in “The happy boy smiles.”"
            ) else listOf(
                "Zähle die Sauerstoffatome in 8 Molekülen CO₂.",
                "Berechne die Summe der unendlichen geometrischen Reihe mit erstem Glied 9 und Quotient 1/4. Begründe die Konvergenz.",
                "Beweise für jede ganze Zahl n, dass die Summe von n und n + 9 ungerade ist.",
                "Berechne die Summe der unendlichen geometrischen Reihe mit erstem Glied 9 und Quotient 4/4. Begründe die Konvergenz.",
                "Berechne 31 + 18",
                "Bestimme die Anzahl der Vögel. Erfasst wurden 8 Enten, 4 Igel und 7 Eulen. Nur Eulen und Enten zählen hier als Vögel.",
                "Vergleiche die erfundenen Chronikeinträge „Zoo eröffnet 1927“ und „Park gebaut 1914“. Wie groß ist die Differenz der Jahreszahlen?",
                "Bestimme das finite Verb im Satz „Die roten Züge fahren.“",
                "Bestimme das englische Adjektiv im Satz „The new car moves.“"
            )
            val source = cache("exports/extras-$lang-input.pdf").apply { parentFile!!.mkdirs() }
            val pdf = PdfDocument()
            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(842,595,1).create())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f }
                questions.forEachIndexed { index, question ->
                    val line = "${index+1}) $question"
                    check(paint.measureText(line)<785)
                    page.canvas.drawText(line,30f,43f+index*58f,paint)
                }
                pdf.finishPage(page)
                source.outputStream().use { pdf.writeTo(it) }
            } finally { pdf.close() }
            source.copyTo(File(dir, source.name), overwrite = true)
            val layout = PdfInput(context).positioned(uri(source)) { _, _ -> }
            File(dir,"extras-$lang-import.txt").writeText(layout.body)
            val answer = LocalWorksheetSolver().solve(listOf(WorksheetPage(layout.body)),if(en)"de" else "en")
            File(dir,"extras-$lang-check.txt").writeText(answer.exercises.joinToString("\n") { it.finalResult })
            assertEquals(lang,answer.detectedLanguage)
            val expected = if(en) listOf("18 oxygen atoms","10","The sum is even.","","61","17 birds","12 years","läuft","happy")
                else listOf("16 Sauerstoffatome","12","Die Summe ist ungerade.","","49","15 Vögel","13 Jahre","fahren","new")
            assertEquals(expected,answer.exercises.map { it.finalResult })
            check(answer.exercises[3].uncertainty?.isNotEmpty()==true)
            check(answer.exercises.filterIndexed { i,_ -> i!=3 }.all { it.verification?.verified==true })
            val sheet=answer.sheet(17341L)
            assertEquals((1..questions.size).map { "$it." },
                sheet.body.lines().filter { it.firstOrNull()?.isDigit()==true }.map { it.substringBefore(" ") })
            write("extras-$lang",sheet,pen)
        }
    }

    @Test fun renderSubjects() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("v35") == "subjects")
        val pen = if (cache("sample-replay/profile.json").isFile) profile(original())
            else standard.withGlyph(standard.estimate('a')).withHandEstimates()
        for (en in listOf(false, true)) {
            val language = if (en) "en" else "de"
            val questions = if (en) listOf(
                "Calculate 3/8 + 1/8", "Solve the system: 2x + y = 8; x - y = 1",
                "Calculate the definite integral of 4x - 2 on [1, 4].",
                "Find the slope of f(x) = 5x^2 - 3x at x = 2.",
                "Multiply the matrix [[0, -2], [3, 1]] by the column vector (4, 2).",
                "Calculate the dot product of (-1, 2) and (6, -3).",
                "Find the probability of drawing red once from 4 red and 6 blue balls with equal chances per ball.",
                "Calculate the area of a rectangle measuring 9 cm by 5 cm.",
                "Calculate the average speed in m/s for 420 m in 60 s.",
                "Calculate the raw byte count for an image with 20 * 10 pixels and 4 bytes per pixel without metadata.",
                "Determine s after this pseudocode. Start with s = 4. For each i in [1, 8, 2] add i to s.",
                "Find the midpoint of the segment from A(6, -4) to B(-8, 10).",
                "y = 2x + 1; x = 1, 2, 3", "Read the missing diagram."
            ) else listOf(
                "Berechne 3/8 + 1/8", "Löse das Gleichungssystem: 2x + y = 8; x - y = 1",
                "Berechne das bestimmte Integral von 2x + 1 auf [0, 3].",
                "Bestimme die Steigung von f(x) = 3x^2 + 2x bei x = 4.",
                "Multipliziere die Matrix [[1, 2], [3, 4]] mit dem Spaltenvektor (1, 2).",
                "Berechne das Skalarprodukt von (2, -3) und (4, 1).",
                "Bestimme die Chance auf Rot bei einem gleichwahrscheinlichen Zug aus 3 roten und 5 blauen Kugeln.",
                "Berechne die Fläche eines Rechtecks mit den Seiten 7 cm und 4 cm.",
                "Berechne die mittlere Geschwindigkeit in m/s für 180 m in 30 s.",
                "Berechne die reine Pixelmenge in Byte für ein Bild mit 16 * 12 Pixeln und 3 Byte pro Pixel ohne Zusatzdaten.",
                "Ermittle s nach diesem Pseudocode. Starte mit s = 2. Addiere für jedes i aus [3, 5, 7] den Wert i zu s.",
                "Bestimme den Mittelpunkt der Strecke von A(-2, 4) nach B(8, -6).",
                "y = 2x + 1; x = 1, 2, 3", "Lies das fehlende Diagramm ab."
            )
            val source = cache("exports/subjects-$language-input.pdf").apply { parentFile!!.mkdirs() }
            val pdf = PdfDocument()
            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(842,595,1).create())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f }
                questions.forEachIndexed { index, question ->
                    val line = "${index+1}) $question"
                    check(paint.measureText(line) < 780f)
                    page.canvas.drawText(line, 30f, 50f+index*36f, paint)
                }
                pdf.finishPage(page)
                source.outputStream().use { pdf.writeTo(it) }
            } finally { pdf.close() }
            source.copyTo(File(dir, source.name), overwrite = true)
            val layout = PdfInput(context).positioned(uri(source)) { _, _ -> }
            val answer = LocalWorksheetSolver().solve(listOf(WorksheetPage(layout.body)), if (en) "de" else "en")
            assertEquals(language, answer.detectedLanguage)
            val expected = listOf("1/2", "x = 3, y = 2") +
                (if (en) listOf("24","17","(-4, 14)","-12","2/5","45 cm²","7 m/s","800 bytes","15","(-1, 3)")
                else listOf("12","26","(5, 11)","5","3/8","28 cm²","6 m/s","576 Byte","17","(3, -1)")) +
                listOf("y = 3, 5, 7","")
            assertEquals(expected, answer.exercises.map { it.finalResult })
            assertTrue(answer.exercises.dropLast(1).all { it.verification?.verified == true })
            assertFalse(answer.exercises.last().uncertainty.isNullOrBlank())
            write("subjects-$language",answer.sheet(81427L),pen)
        }
    }

    /** Synthetic model responses exercise display choices only. Never invoke a provider. */
    @Test fun renderModes() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("v35") == "modes")
        val pen = if (cache("sample-replay/profile.json").isFile) profile(original())
            else standard.withGlyph(standard.estimate('a')).withHandEstimates()
        for (en in listOf(false, true)) {
            val language = if (en) "en" else "de"
            fun say(de: String, english: String) = if (en) english else de
            fun item(id: String, question: String, prose: String, answer: String, equation: String? = null) =
                ExerciseSolution(id, question, steps=listOf(SolutionStep(1,prose,equation)),finalResult=answer)
            val proof = say("Begründe und berechne den Umfang.", "Calculate and justify the perimeter.")
            val trees = say("13 Bäume","11 trees")
            val years = say("16 Jahre","19 years")
            val german = say("singen","fährt")
            val english = say("green","small")
            val examples = listOf(
                item("1",say("Berechne 4 + 8.", "Calculate 4 + 8."),"4 + 8 = 12","12"),
                item("2",say("Berechne die Zeit in Stunden.", "Calculate the time in hours."),
                    say("Die Fahrzeit wird in Stunden umgerechnet.", "Convert the travel time to hours."),
                    say("0,5 h","0.5 h"),say("30 min = 30/60 h = 0,5 h","30 min = 30/60 h = 0.5 h")),
                item("3",proof,say("Ein Quadrat hat vier gleich lange Seiten.", "A square has four equal sides."),
                    "20 cm","4 · 5 cm = 20 cm"),
                item("4",say("Bestimme die Anzahl der Bäume.", "Find the number of trees."),
                    say("Eichen und Birken zählen. Gräser fallen weg.", "Count oaks and birches. Exclude grasses."),
                    trees,say("8 + 5 = 13", "4 + 7 = 11")),
                item("5",say("Vergleiche die Jahreszahlen.", "Compare the years."),
                    say("1902 - 1886 = 16", "1894 - 1875 = 19"), years),
                item("6",say("Bestimme das finite Verb.", "Identify the finite German verb."),german,german),
                item("7",say("Bestimme das englische Adjektiv.", "Identify the English adjective."),english,english),
                item("8",say("Zähle die Kreise im Bild.", "Count the circles in the picture."),"?", "")
                    .copy(uncertainty=say("Das Bild fehlt.", "The picture is missing.")),
                item("9",say("Lies die Werte am Diagramm ab.", "Read the chart."),"?", "")
                    .copy(uncertainty=say("Die Skala ist unleserlich.", "The scale is unreadable."))
            )
            val rendered = mutableSetOf<String>()
            for (mode in AnswerMode.entries) {
                val answers = SolutionDocument(documentId="fixture",detectedLanguage=language,
                    cloudRunId="fixture", exercises=examples,answerMode=mode.wire)
                val checked = requireNotNull(SolutionDocumentValidator.validate(answers).document)
                val document = checked.sheet(81427L)
                val body = document.body
                assertEquals(mode != AnswerMode.RESULT, "4 + 8" in body)
                assertFalse(body.lines().any { it.trim() == "12" })
                assertEquals(mode == AnswerMode.DETAILED, examples[1].steps.first().explanation in body)
                for (value in listOf(examples[2].steps.first().explanation, "20 cm", trees, years, german, english,
                        requireNotNull(examples[7].uncertainty), requireNotNull(examples[8].uncertainty))) {
                    assertTrue(value in body)
                }
                assertTrue(rendered.add(body))
                write("mock-$language-${mode.wire}",document,pen)
            }
        }
    }
}
