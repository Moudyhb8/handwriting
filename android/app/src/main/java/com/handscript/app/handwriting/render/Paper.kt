package com.handscript.app.handwriting.render

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import java.text.Normalizer


data class Letter(val value: String, val x: Float, val baseline: Float, val advance: Float, val glyph: Glyph?, val pose: Pose=Pose(), val anchor: Anchor?=null, val fitted: Float?=null, val widthFit: Float=1f)
data class PaperPage(val letters: List<Letter>,val formula: RenderedPage? = null, val source: TextPage?=null, val originalPage: Int=0, val fitNotes: List<FitNote> = emptyList())
data class Paper(val config: PageConfig, val size: Float, val pitch: Float, val numbered: Boolean,
                 val pages: List<PaperPage>, val missing: Set<String>, val profile: HandwritingProfile, val cards: Boolean = false, val layerId: String?=null,val inkArgb:Int=0xff1b2426.toInt(),val originalScale:Float?=null,val inkflow:Boolean=false,val seed:Long=0,
                 val originalBackground:PageBackground=PageBackground.BLANK) {
    fun dimensions(index: Int): PageConfig = pages[index].source?.let {
        config.copy(pageWidthPt=it.width,pageHeightPt=it.height)
    } ?: config
}

private fun positioned(doc: DocumentContent,profile: HandwritingProfile,layout: TextLayout): Paper {
    require(doc.body==layout.body)
    if (doc.layerId!=null) require(doc.pageKinds.size==layout.pages.size)
    val missing=linkedSetOf<String>()
    val modern=doc.renderVersion>=4
    val options=doc.writing
    val rotate=!modern || options.rotating
    val style=NaturalWriting(profile,doc.naturalness)
    val forms=if (doc.renderVersion>=2) WordForms(layout.body,profile.language) else null
    val repertoire=if(modern && (options.tilt || options.tracking!=0))
        profile.copy(words=emptyMap(),joins=emptyMap()) else profile
    val matcher=if(forms!=null && (repertoire.words.isNotEmpty() || repertoire.joins.isNotEmpty() ||
        repertoire.approximations.isNotEmpty())) SequenceMatcher(repertoire) else null
    var offset=0
    val pages=layout.pages.mapIndexed { index,page ->
        val pageStart=offset
        offset+=page.text.length+2 // TextLayout joins pages with a blank line.
        if (doc.layerId!=null && doc.pageKinds[index] !in listOf("text","mixed"))
            return@mapIndexed PaperPage(emptyList(),source=page,originalPage=index)
        style.startParagraph()
        val key=doc.seed xor (index.toLong() shl 32)
        var word=0
        var line=0
        var previous:Anchor?=null
        val groups=matcher?.groups(page,if(doc.renderVersion>=3) doc.originalScale else null) ?: page.anchors.map { it to String(Character.toChars(page.text.codePointAt(it.offset))) }
        val letters=groups.map { (a,value) ->
            val last=previous
            if(last==null || a.angle!=last.angle || (a.angle==0f && kotlin.math.abs(last.y-a.y)>.25f) ||
                page.text.getOrNull(a.offset-1)=='\n') {
                line=a.offset
                word=a.offset
            }
            previous=a
            when (forms?.context(pageStart+a.offset)) { "sentence","start" -> word=a.offset }
            val base=when {
                matcher==null -> if(value.length==1) profile.variantsFor(value[0]) else emptyList()
                doc.renderVersion>=3 -> matcher.fitting(page.text,a,value,doc.originalScale)
                else -> matcher.options(page.text,a.offset,value)
            }
            val choices=if(!rotate) base else if(doc.renderVersion>=3) forms!!.contextual(base,pageStart+a.offset)
                else forms?.variants(base,pageStart+a.offset) ?: base
            val glyph=when {
                choices.isEmpty() -> { missing+=value; null }
                !rotate || choices.size==1 || !profile.stylePreferences.enableVariantRotation -> choices.first()
                else -> style.select(choices,key,a.offset)
            }
            // Earlier revisions retain their saved placement rules.
            val pose=if(glyph==null) Pose() else if(modern) style.controlled(options,key,line,word,a.offset)
                else if(doc.renderVersion>=3) style.rhythm(key,line,word,a.offset) else {
                val sampled=style.pose(glyph.char,key,if(forms==null) index else word,a.offset)
                if (forms==null) Pose(width=sampled.width,shear=sampled.shear)
                else Pose(width=1f+(sampled.width-1f)*.55f,shear=sampled.shear*.35f)
            }
            Letter(value,a.x,a.y,a.advance,glyph,pose,a)
        }
        val placed=PaperPage(letters,source=page,originalPage=index)
        if(modern) typeset(placed,doc,profile,key) else if(forms==null) placed else fitRuns(placed,doc.originalScale,doc.renderVersion>=3)
    }
    val first=layout.pages.first()
    return Paper(PageConfig(first.width,first.height,0f,0f,0f,0f),16f,26f,false,pages,missing,profile,layerId=doc.layerId,inkArgb=doc.inkArgb,
        originalBackground=PageBackground.entries.find { it.name==doc.originalBackground } ?: PageBackground.BLANK,
        inkflow=modern && options.inkflow,seed=doc.seed,originalScale=if(forms==null) null else doc.originalScale.coerceIn(.45f,1f))
}

/** Points throughout. Glyph coordinates use the engine's 100-unit em. */
fun HandwritingEngine.layout(doc: DocumentContent, profile: HandwritingProfile,
                             measure: (String, Float)->Float = { _,size -> size*.65f }): Paper {
    doc.originalLayout?.let {
        val source=TextLayout.fromSaved(it)
        if(!doc.newPaper) return positioned(doc,profile,source)
        require(doc.body==source.body)
        val text=source.readingText(doc.pageKinds)
        require(text.isNotBlank())
        return layout(doc.copy(body=text,originalLayout=null,layerId=null,pageKinds=emptyList()),profile,measure)
    }
    val size = doc.sizePt.coerceIn(10f,32f)
    val margin = doc.marginMm.coerceIn(8f,35f)*72f/25.4f
    val config = (if (doc.pageSize=="LETTER") PageConfig.letter(margin) else PageConfig.a4(margin))
        .copy(background=PageBackground.entries.find { it.name==doc.pageBackground } ?: PageBackground.BLANK)
    val pitch = size*1.65f
    val cards=doc.studyCards
    var slot=0
    fun left() = if (slot%2==1) config.pageWidthPt/2+margin/2 else margin
    fun right() = if (cards && slot%2==0) config.pageWidthPt/2-margin/2 else config.pageWidthPt-margin
    fun top() = if (slot>=2) config.pageHeightPt/2+margin/2 else margin
    fun bottom() = (if (cards && slot<2) config.pageHeightPt/2-margin/2 else config.pageHeightPt-margin)-size*.36f
    val missing = linkedSetOf<String>()
    val pages = mutableListOf<PaperPage>()
    var line = mutableListOf<Letter>()
    val mathGlyphs=mutableListOf<PlacedGlyph>()
    val bars=mutableListOf<Stroke>()
    var x = margin
    var y = margin+size
    fun page() {
        val math=if(mathGlyphs.isEmpty()) null else RenderedPage(
            pages.size,config.pageWidthPt,config.pageHeightPt,mathGlyphs.toList(),bars.toList())
        pages.add(PaperPage(line,math))
        mathGlyphs.clear()
        bars.clear()
        require(pages.size <= 150)
        line = mutableListOf()
        y = margin+size
    }
    fun nextArea() {
        if (!cards || slot==3) {
            page()
            slot=0
        } else slot++
        x=left()
        y=top()+size
    }
    fun nextLine() {
        x = left()
        y += pitch
        if (y > bottom()) nextArea()
    }
    val modern=doc.renderVersion>=4
    val options=doc.writing
    val rotate=!modern || options.rotating
    val style=NaturalWriting(profile,doc.naturalness)
    val occurrences=mutableMapOf<String,Int>()
    val widths = mutableMapOf<String,Float>()
    val text = Normalizer.normalize(doc.body.replace("\r\n","\n").replace('\r','\n'),Normalizer.Form.NFC)
    require(text.length <= 50000)
    val forms=if(doc.renderVersion>=2) WordForms(text,profile.language) else null
    val repertoire=if(modern && (options.tilt || options.tracking!=0))
        profile.copy(words=emptyMap(),joins=emptyMap()) else profile
    val matcher=if(forms!=null && (repertoire.words.isNotEmpty() || repertoire.joins.isNotEmpty() ||
        repertoire.approximations.isNotEmpty())) SequenceMatcher(repertoire) else null
    var lineStart=0
    val tokens = Regex("\\s+|\\S+")
    text.split('\n').forEachIndexed { index, paragraph ->
        val paragraphStart=lineStart
        lineStart+=paragraph.length+1
        if (cards && paragraph.isBlank()) {
            if (line.isNotEmpty() && line.last().baseline==y && x>left()) nextArea()
            return@forEachIndexed
        }
        if (index>0 && (!cards || x>left())) nextLine()
        style.startParagraph()
        if(doc.newPaper && paragraph.trimStart().startsWith("\\[")) {
            val formula=displayFormula(paragraph,profile,size,doc.seed xor index.toLong())
            if(formula!=null) {
                val boxes=formula.glyphs.map { it.bounds }+formula.structuralStrokes.map { it.bounds() }
                val box=boxes.reduce { a,b -> a.union(b) }
                if(box.width<=right()-left()-4f && box.height<bottom()-top()-size) {
                    if(y-size+box.height>bottom()) nextArea()
                    val dx=left()+2f-box.minX
                    val dy=y-size-box.minY
                    mathGlyphs+=formula.glyphs.map { g ->
                        g.copy(x=g.x+dx,y=g.y+dy,bounds=g.bounds.translated(dx,dy),
                            strokes=g.strokes.map { it.transformed(1f,1f,dx,dy) })
                    }
                    bars+=formula.structuralStrokes.map { it.transformed(1f,1f,dx,dy) }
                    y+=maxOf(0f,box.height-size)
                    return@forEachIndexed
                }
            }
        }
        val occurrence=occurrences[paragraph] ?: 0
        occurrences[paragraph]=occurrence+1
        val key = doc.seed xor (paragraph.hashCode().toLong() shl 16) xor
            (if (doc.naturalness>0 || forms!=null) occurrence.toLong()*0x482c01bL else 0L)
        for (token in tokens.findAll(paragraph)) {
            if (token.value.first().isWhitespace()) {
                for (space in token.value) x += if (space=='\t') size*1.6f else size*(if(modern && options.moving)
                        .43f+style.rhythm(key,0,token.range.first,token.range.first).shift else .43f)
                continue
            }
            var width = 0f
            val word = mutableListOf<Letter>()
            var pos = 0
            while (pos < token.value.length) {
                val cp = token.value.codePointAt(pos)
                val value = matcher?.match(token.value,pos) { n ->
                    // Keep enough room for a complete form even in a narrow study card.
                    val label=token.value.substring(pos,pos+n)
                    matcher.options(token.value,pos,label).all { (it.advanceWidth*1.07f+7f)*size/100f<=right()-left() }
                } ?: String(Character.toChars(cp))
                val base = matcher?.options(token.value,pos,value) ?: if (value.length==1) profile.variantsFor(value[0]) else emptyList()
                val choices=if(!rotate) base else if(doc.renderVersion>=3) forms!!.contextual(base,paragraphStart+token.range.first+pos)
                    else forms?.variants(base,paragraphStart+token.range.first+pos) ?: base
                val glyph = when {
                    choices.isEmpty() -> null
                    !rotate || choices.size==1 || !profile.stylePreferences.enableVariantRotation -> choices.first()
                    else -> style.select(choices,key,token.range.first+pos)
                }
                if (glyph==null) missing += value
                val pose=if (glyph==null) Pose() else if(modern) style.controlled(options,key,0,token.range.first,token.range.first+pos) else if(doc.renderVersion>=3)
                    style.rhythm(key,0,token.range.first,token.range.first+pos) else style.pose(glyph.char,key,token.range.first,token.range.first+pos)
                val advance = if (glyph==null) widths.getOrPut(value) { measure(value,size) } + .03f*size
                    else (glyph.advanceWidth+glyph.width*(pose.width-1f))*size/100f + (.035f+pose.spacing+if(modern) options.tracking/100f else 0f)*size
                word += Letter(value,0f,0f,advance,glyph,pose)
                pos += value.length
                width += advance
            }
            if (x>left() && x+width>right()) nextLine()
            for (letter in word) {
                if (x>left() && x+letter.advance>right()) nextLine()
                line += letter.copy(x=x,baseline=y)
                x += letter.advance
            }
        }
    }
    if (line.isNotEmpty() || mathGlyphs.isNotEmpty() || pages.isEmpty() && doc.mathLatex.isBlank()) page()
    if (doc.mathLatex.isNotBlank()) {
        require(doc.mathLatex.length <= 500)
        val expr = LatexMathParser().parse(doc.mathLatex)
        val render = RenderConfig(characterSizePx=size,seed=doc.seed,enableBaselineJitter=false,enablePositionJitter=false)
        MathLayoutEngine(this).renderToPages(listOf(expr),profile,config,render).forEach { math ->
            math.glyphs.filter { it.isFallback }.forEach { missing += it.character }
            pages += PaperPage(emptyList(),math)
        }
    }
    return Paper(config,size,pitch,doc.pageNumbers,pages,missing,profile,cards,inkArgb=doc.inkArgb,inkflow=modern && options.inkflow,seed=doc.seed)
}
