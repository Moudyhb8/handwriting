package com.handscript.app.ai.local

/** Store diagnostics alongside the worksheet, display them in the current UI language.
 * Recognize messages from existing saved solutions as well. Never translate document text.
 */
internal enum class WorksheetMessage(private val de: String, private val en: String) {
    NO_TEXT("Keine lesbare Textebene. Bitte eine Text-PDF wählen.",
        "No readable text. Choose a searchable PDF."),
    SCAN("Scan. Bitte Vorzeichen, Hochzahlen und Einheiten prüfen.",
        "Scan. Check signs, exponents and units."),
    COMPARISON("Bildabgleich nicht möglich.",
        "Image check unavailable."),
    MISSING("Angaben fehlen. Bitte die Seite neu scannen.",
        "Missing information. Scan this page again."),
    TABLE("Tabellenwerte unklar. Bitte die Spalten im Original prüfen.",
        "Unclear table values. Check the columns in the original."),
    CONFLICT("Text und Seitenbild weichen ab. Bitte das Original prüfen.",
        "Text and image differ. Check the original."),
    PRICE("Der Einzelpreis fehlt. Bitte die Angabe im Original prüfen.",
        "Missing unit price. Check the original."),
    DIAGRAM("Die Abbildung muss geprüft werden.",
        "Check the diagram."),
    CHECK_SCAN("Scandaten prüfen.",
        "Check scanned values."),
    SCAN_UNKNOWN("Scan unklar oder Aufgabe nicht unterstützt. Bitte die Stelle im Original prüfen.",
        "Unclear scan or unsupported exercise. Check this part of the original."),
    UNKNOWN("Angaben unklar oder Aufgabentyp nicht unterstützt. Bitte prüfen.",
        "Unclear data or unsupported exercise. Please review.");

    fun text(english: Boolean) = if (english) en else de
    fun onPage(page: Int, english: Boolean) =
        (if (english) "Page " else "Seite ") + page + " · " + text(english)

    companion object {
        private val pageLabel = Regex("""(?:Seite|Page) (\d+) · (.+)""")
        fun scanPages(warnings:List<String>):Set<Int> = warnings.mapNotNull { warning ->
            val groups=pageLabel.matchEntire(warning)?.groupValues ?: return@mapNotNull null
            groups[1].toIntOrNull()?.takeIf { groups[2]==SCAN.de || groups[2]==SCAN.en }
        }.toSortedSet()

        fun scanLabel(pages:Set<Int>,english:Boolean):String {
            val label=if(english) (if(pages.size==1) "Page " else "Pages ") else
                (if(pages.size==1) "Seite " else "Seiten ")
            return label+pages.sorted().joinToString(", ")+" · "+SCAN.text(english)
        }

        fun display(stored: String, english: Boolean): String {
            val match = pageLabel.matchEntire(stored)
            val message = match?.groupValues?.get(2) ?: stored
            val known = entries.find { it.de == message || it.en == message } ?: return stored
            val page = match?.groupValues?.get(1)?.toIntOrNull()
            return if (page == null) known.text(english) else known.onPage(page, english)
        }
    }
}
