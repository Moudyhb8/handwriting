package com.handscript.app.handwriting.render

import com.handscript.app.handwriting.model.Glyph
import java.text.BreakIterator
import java.util.Locale

/** Style annotations only. Offsets always refer to the unmodified UTF-16 input. */
class WordForms(private val text: String, language: String) {
    private val slots=ByteArray(text.length)
    private val locale=if(language.startsWith("en")) Locale.ENGLISH else Locale.GERMAN
    private val abbreviations=Regex("""(?i)(?:^|[^\p{L}])(?:z|z\.\s*b|bzw|usw|ca|nr|dr|prof|hr|fr|mr|mrs|ms|e|e\.\s*g|i|i\.\s*e|d|d\.\s*h)\.$""")

    init {
        val words=BreakIterator.getWordInstance(locale)
        words.setText(text)
        var a=words.first()
        var b=words.next()
        while (b!=BreakIterator.DONE) {
            var first=-1
            var last=-1
            for(i in a until b) if (Character.isLetterOrDigit(text.codePointAt(i))) {
                if(first<0) first=i
                last=i
                slots[i]=2
            }
            if(first>=0) { slots[last]=3; slots[first]=1 }
            a=b
            b=words.next()
        }

        // A visual line break is whitespace. Terminal punctuation may be followed by quotes.
        val sentences=BreakIterator.getSentenceInstance(locale)
        sentences.setText(text.replace('\n',' ').replace('\r',' '))
        var initial=true
        for(i in text.indices) {
            val ch=text[i]
            if(ch=='.') {
                val decimal=i>0 && text[i-1].isDigit() && text.getOrNull(i+1)?.isDigit()==true
                val short=abbreviations.containsMatchIn(text.substring((i-18).coerceAtLeast(0),i+1))
                if (!decimal && !short && (text.getOrNull(i+1)?.isLetterOrDigit()!=true || sentences.isBoundary(i+1)))
                    initial=true
            } else if(ch in "!?。！？…") initial=true
            else if(slots[i].toInt()!=0 && initial) {
                slots[i]=4
                initial=false
            }
        }
    }

    fun context(index:Int): String = when(slots.getOrNull(index)?.toInt()) {
        1 -> "start"
        2 -> "middle"
        3 -> "end"
        4 -> "sentence"
        else -> ""
    }

    fun contextual(all:List<Glyph>,pos:Int):List<Glyph> {
        if(all.size<2) return all
        val slot=context(pos)
        val before=text.getOrNull(pos-1)?.toString()
        val after=text.getOrNull(pos+1)?.toString()
        // Isolated letters have no word neighbours. A single word-initial
        // specimen should not suppress every other confirmed form.
        if (text.getOrNull(pos-1)?.isLetterOrDigit()!=true &&
            text.getOrNull(pos+1)?.isLetterOrDigit()!=true &&
            all.none { it.wordForm=="sentence" || it.wordForm=="isolated" }) return all
        fun score(g:Glyph):Int {
            val position=when {
                g.wordForm==slot -> 5
                slot=="sentence" && g.wordForm=="start" -> 4
                g.wordForm.isEmpty() -> 1
                else -> 0
            }
            return position+(if(before==g.previousLetter) 2 else 0)+(if(after==g.nextLetter) 2 else 0)
        }
        val best=all.maxOf(::score)
        return all.filter { score(it)==best }
    }

    fun variants(all: List<Glyph>,pos: Int): List<Glyph> {
        if(all.none { it.wordForm.isNotEmpty() }) return all
        val form=context(pos)
        val matching=all.filter { it.wordForm==form }
        if(matching.isNotEmpty()) return matching
        val normal=all.filter { it.wordForm.isEmpty() }
        return normal.ifEmpty { all }
    }
}
