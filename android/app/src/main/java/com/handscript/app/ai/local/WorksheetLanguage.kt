package com.handscript.app.ai.local

import com.handscript.app.i18n.uiLanguage

/** Look for words in the worksheet, never a locale in a filename, a unit or a formula. */
internal object WorksheetLanguage {
    private val words = Regex("""\p{L}+""")
    private val german = setOf(
        "übungsblatt", "arbeitsblatt", "übungen", "rechnen", "aufgabe", "aufgaben", "teilaufgabe",
        "hausaufgaben", "mathe", "mathematik", "berechne", "bestimme", "ermittle", "rechne", "löse",
        "löst", "zeichne", "beschreibe", "ergänze", "vereinfache", "addiere", "subtrahiere", "multipliziere",
        "dividiere", "gib", "setze", "kreuze", "vergleiche", "begründe", "runde", "erkläre", "wie", "viel",
        "viele", "was", "wer", "welche", "welcher", "welches", "ist", "sind", "für", "der",
        "die", "das", "den", "und", "eine", "ein", "einer", "eines", "jeweils", "insgesamt", "zusammen",
        "stück", "preis", "gesamtpreis", "einzelpreis", "kosten", "kostet", "teuer", "strecke", "weg",
        "geschwindigkeit", "fährt", "stunden", "stunde", "entfernung", "gleichung", "gleichungen", "tabelle",
        "gleichungssystem", "mittelwert", "durchschnitt", "wertetabelle", "wert", "werte", "wurzel", "quadratzahl", "brüche", "bruch", "diagramm", "seite",
        "abbildung", "ergebnis", "lösung", "lösungen", "beispiel", "zahlen", "zahl", "punkte", "gemischte"
    )
    private val english = setOf(
        "worksheet", "sheet", "practice", "exercise", "exercises", "task", "tasks", "question", "questions",
        "homework", "math", "maths", "mathematics", "calculate", "evaluate", "solve", "find", "complete",
        "determine", "identify", "adjective", "german", "describe", "draw", "simplify", "subtract", "add", "multiply", "divide", "compute",
        "work", "out", "compare", "explain", "round", "write", "fill", "how", "much", "many", "what",
        "which", "who", "are", "is", "does", "they", "there", "the", "and", "for", "each", "together",
        "altogether", "unit", "price", "total", "cost", "costs", "speed", "distance", "travel", "travels",
        "hours", "hour", "equation", "equations", "table", "value", "values", "square", "root", "fraction",
        "average", "mean", "simultaneous", "fractions", "diagram", "figure", "page", "result", "answer", "answers", "solution", "solutions",
        "example", "number", "numbers", "points", "mixed"
    )

    fun detect(pages: List<WorksheetPage>, fallback: String?): String {
        var de = 0
        var en = 0
        for (page in pages) {
            // A text page and its OCR are two readings of the same words, not two votes.
            for (source in listOfNotNull(page.text, page.imageText)) {
                val before = de + en
                for (word in words.findAll(source.lowercase())) {
                    val token = word.value
                    when (token) {
                        in german -> de++
                        in english -> en++
                    }
                }
                if (before != de + en) break
            }
        }
        return when {
            de > en * 1.5 -> "de"
            en > de * 1.5 -> "en"
            else -> uiLanguage(fallback, "en")
        }
    }
}
