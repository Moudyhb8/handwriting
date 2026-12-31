package com.handscript.app.document.sample

import com.handscript.app.handwriting.model.validLabel

/** The offset always refers to the source word, including skipped ligatures. */
internal data class WordPiece(val label:String, val tile:NoteLine, val offset:Int)

/**
 * Use actual gaps only. For a partially connected word, enumerate possible
 * spans in a bounded DAG and offer only singleton spans on every valid path.
 * An existing clear match anchors a span. Ambiguity never creates a cut.
 */
internal fun NoteLine.reviewedLetters(word:String, match:NoteMatch):List<WordPiece> {
    if (word.length !in 2..24 || !validLabel(word) || possibleSketch) return emptyList()
    val runs=wordRuns()
    if(runs.size !in 2..word.length) return emptyList()
    if(runs.size==word.length) return isolated(word).mapIndexedNotNull { i,(letter,tile) ->
        if(tile.plausibleLetter()) WordPiece(letter,tile,i) else null
    }
    if(!word.all { it.isLetter() } || runs.any { it.height < height*.4f }) return emptyList()
    val anchors=runs.map { match.direct(it)?.takeIf { text -> text in word } }
    if(anchors.all { it==null }) return emptyList()
    val n=word.length
    val paths=Array(runs.size+1) { BooleanArray(n+1) }
    paths[0][0]=true
    fun ends(i:Int,start:Int):IntRange {
        val fixed=anchors[i]
        if(fixed!=null) return if(word.startsWith(fixed,start)) (start+fixed.length)..(start+fixed.length) else IntRange.EMPTY
        val minimum=if(runs[i].plausibleLetter()) 1 else 2
        return (start+minimum)..minOf(n,start+4)
    }
    for(i in runs.indices) for(a in 0 until n) if(paths[i][a])
        for(b in ends(i,a)) paths[i+1][b]=true
    if(!paths.last()[n]) return emptyList()
    val valid=BooleanArray(n+1).apply { this[n]=true }
    val result=mutableListOf<WordPiece>()
    for(i in runs.indices.reversed()) {
        val spans=mutableListOf<Pair<Int,Int>>()
        for(a in 0 until n) if(paths[i][a])
            for(b in ends(i,a)) if(valid[b]) spans+=a to b
        valid.fill(false)
        for((a,_) in spans) valid[a]=true
        val (a,b)=spans.singleOrNull() ?: continue
        if(b==a+1 && runs[i].plausibleLetter()) result+=WordPiece(word[a].toString(),runs[i],a)
    }
    return result.asReversed()
}
