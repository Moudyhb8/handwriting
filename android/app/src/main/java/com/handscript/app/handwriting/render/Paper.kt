package com.handscript.app.handwriting.render

import com.handscript.app.data.model.DocumentContent
import com.handscript.app.document.pdf.*
import com.handscript.app.handwriting.model.*
import com.handscript.app.math.layout.MathLayoutEngine
import com.handscript.app.math.parser.LatexMathParser
import java.text.Normalizer


data class Letter(val value: String, val x: Float, val baseline: Float, val advance: Float, val glyph: Glyph?, val pose: Pose=Pose(), val anchor: Anchor?=null, val fitted: Float?=null, val widthFit: Float=1f)
data class PaperPage(val letters: List<Letter>,val formula: RenderedPage? = null, val source: TextPage?=null, val originalPage: Int=0, val fitNotes: List<FitNote> = emptyList(), val tables: List<Grid> = emptyList())
data class Paper(val config: PageConfig, val size: Float, val pitch: Float, val numbered: Boolean,
                 val pages: List<PaperPage>, val missing: Set<String>, val profile: HandwritingProfile, val cards: Boolean = false, val layerId: String?=null,val inkArgb:Int=0xff1b2426.toInt(),val originalScale:Float?=null,val inkflow:Boolean=false,val seed:Long=0,
                 val originalBackground:PageBackground=PageBackground.BLANK,
                 val expressionWarnings:List<String> = emptyList(), val solutionSheet:Boolean=false) {
    fun dimensions(index: Int): PageConfig = pages[index].source?.let {
        config.copy(pageWidthPt=it.width,pageHeightPt=it.height)
    } ?: config
}

/** Join only lower-zone terminals facing the next letter, within a short pen movement. */
private fun joinEndpoints(word: MutableList<Letter>, size:Float) {
    for(i in 0 until word.lastIndex) {
        val l=word[i]; val r=word[i+1]
        val a=l.glyph ?: continue
        val b=r.glyph ?: continue
        // An estimated form has no observed entry/exit direction. Extending an
        // arbitrary endpoint can draw a false crossbar through its neighbour.
        if (!a.usableSample || !b.usableSample) continue
        if(!a.centreLine || !b.centreLine || l.value.singleOrNull()?.isLowerCase()!=true ||
            r.value.singleOrNull()?.isLowerCase()!=true || a.char in "osvx" || b.char in "xz") continue
        fun ends(g:Glyph)=g.strokes.filter { it.points.size>=2 && kotlin.math.hypot(it.points.first().x-it.points.last().x,it.points.first().y-it.points.last().y)>2f }
            .flatMap { listOf(it.points.first(),it.points.last()) }
            .filter { it.y in g.baseline-g.height*.32f..g.baseline+2f }
        val start=ends(a).maxByOrNull { it.x } ?: continue
        val end=ends(b).minByOrNull { it.x } ?: continue
        if(start.x<a.width*.70f || end.x>b.width*.38f) continue
        val dx=l.advance*100f/size+b.leftBearing-a.leftBearing+end.x-start.x
        val dy=end.y-b.baseline+a.baseline-start.y
        if(dx !in 0f..20f || kotlin.math.abs(dy)>14f) continue
        val points=(0..4).map { j ->
            val t=j/4f
            start.copy(x=start.x+t*dx,y=start.y+t*dy+3*t*(1-t))
        }
        word[i]=l.copy(glyph=a.copy(strokes=a.strokes+Stroke(points,a.strokes.size),
            variantId=a.variantId+"~"+b.variantId))
    }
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
            val drawn=if(modern && rotate && profile.stylePreferences.enableVariantRotation && glyph!=null && value.length==1) style.contour(glyph,doc.seed,pageStart+a.offset) else glyph
            Letter(value,a.x,a.y,a.advance,drawn,pose,a)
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
    val profile = profile.readyForRender()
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
    val tables=mutableListOf<Grid>()
    val expressionWarnings=mutableListOf<String>()
    val solution=doc.solution!=null && doc.newPaper
    var x = margin
    var y = margin+size
    fun page() {
        val math=if(mathGlyphs.isEmpty()) null else RenderedPage(
            pages.size,config.pageWidthPt,config.pageHeightPt,mathGlyphs.toList(),bars.toList())
        pages.add(PaperPage(line,math,tables=tables.toList()))
        tables.clear()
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
    val wordSpace = if (modern && profile.glyphs.values.any { group -> group.any { it.traced } })
        profile.readableWordGap / 100f else .43f
    val occurrences=mutableMapOf<String,Int>()
    val widths = mutableMapOf<String,Float>()
    val text = Normalizer.normalize(doc.body.replace("\r\n","\n").replace('\r','\n'),Normalizer.Form.NFC)
    require(text.length <= 50000)
    val forms=if(doc.renderVersion>=2) WordForms(text,profile.language) else null
    val repertoire=if(modern && (options.tilt || options.tracking!=0))
        profile.copy(words=emptyMap(),joins=emptyMap()) else profile
    val matcher=if(forms!=null && (repertoire.words.isNotEmpty() || repertoire.joins.isNotEmpty() ||
        repertoire.approximations.isNotEmpty())) SequenceMatcher(repertoire) else null
    fun shapeWord(valueText:String, key:Long, offset:Int, wordIndex:Int):List<Letter> {
        val word = mutableListOf<Letter>()
        var pos = 0
        while (pos < valueText.length) {
            val cp = valueText.codePointAt(pos)
            val value = matcher?.match(valueText,pos) { n ->
                // Keep enough room for a complete form even in a narrow study card.
                val label=valueText.substring(pos,pos+n)
                matcher.options(valueText,pos,label).all { (it.advanceWidth*1.07f+7f)*size/100f<=right()-left() }
            } ?: String(Character.toChars(cp))
            val base = matcher?.options(valueText,pos,value) ?: if (value.length==1) profile.variantsFor(value[0]) else emptyList()
            val choices=if(!rotate) base else if(doc.renderVersion>=3) forms!!.contextual(base,offset+pos)
                else forms?.variants(base,offset+pos) ?: base
            val glyph = when {
                choices.isEmpty() -> null
                !rotate || choices.size==1 || !profile.stylePreferences.enableVariantRotation -> choices.first()
                else -> style.select(choices,key,wordIndex+pos)
            }
            if (glyph==null) missing += value
            val pose=if (glyph==null) Pose() else if(modern) style.controlled(options,key,0,wordIndex,wordIndex+pos) else if(doc.renderVersion>=3)
                style.rhythm(key,0,wordIndex,wordIndex+pos) else style.pose(glyph.char,key,wordIndex,wordIndex+pos)
            val advance = if (glyph==null) widths.getOrPut(value) { measure(value,size) } + .03f*size
                else (glyph.advanceWidth+glyph.width*(pose.width-1f))*size/100f + (.035f+pose.spacing+if(modern) options.tracking/100f else 0f)*size
            // Absolute offsets shift when an earlier exercise grows or shrinks.
            // Keep the text offset for linguistic context and the local one for pen movement.
            val drawn=if(modern && rotate && profile.stylePreferences.enableVariantRotation && value.length==1 && glyph!=null)
                if (solution) style.contour(glyph,key,wordIndex+pos) else style.contour(glyph,doc.seed,offset+pos)
            else glyph
            // The same visible margins as the anchored PDF, including transformed scans.
            // A fixed subtraction used to let neighbouring lowercase stems overlap.
            if (modern && drawn != null && value.length == 1 && drawn.char.isLetter() &&
                drawn.centreLine && drawn.maskPng == null && drawn.strokes.isNotEmpty()) {
                val edges = drawn.inkEdges(pose)
                val following = valueText.getOrNull(pos + 1)
                val gap = when {
                    drawn.traced -> profile.letterSpacing
                    following != null && following in ".,;:!?" -> 5f
                    drawn.char in "TVWFrf" -> 7.5f
                    else -> 9f
                } + options.tracking + pose.spacing * 60f
                val ink = drawn.copy(leftBearing = -edges.left, rightBearing = edges.right - drawn.width + gap)
                word += Letter(value, 0f, 0f, (edges.width + gap) * size / 100f, ink, pose)
                pos += value.length
                continue
            }
            // Local contour deformation can push a numeral beyond the old mask advance.
            // Reserve room for the visible nib on both sides, particularly next to a colon.
            val digit=drawn?.takeIf { it.char.isDigit() && it.centreLine && it.strokes.isNotEmpty() }
            val bounds=digit?.let { BoundingBox.fromStrokes(it.strokes) }
            val ink=if(digit!=null && bounds!=null && bounds.minX<digit.strokeThickness*.5f) {
                val dx=digit.strokeThickness*.5f-bounds.minX
                digit.copy(strokes=digit.strokes.map { it.transformed(1f,1f,dx,0f) })
            } else drawn
            val stride=when {
                digit!=null && bounds!=null -> maxOf(advance,(bounds.width+digit.strokeThickness+4f)*size*pose.width/100f)
                else -> advance
            }
            word += Letter(value,0f,0f,stride,ink,pose)
            pos += value.length
        }
        if (modern && options.moving && !options.tilt) joinEndpoints(word,size)
        return word
    }
    var lineStart=0
    val tokens = Regex("""\s+|\d+(?:[:,.]\d+)*\s+(?i:Uhr|Minuten?|minutes?|Stunden?|hours?|min|km/h|km|cm|kg|m|h)\b[.,;!?]?|\S+""")
    val verbatimRows=doc.solution?.exercises.orEmpty().flatMap { ex -> ex.steps.flatMap { it.explanation.lines() } }.filter { '\t' in it }.map { it.trimStart() }.toSet()
    val paragraphs=text.split('\n')
    val labels=doc.solution?.exercises.orEmpty().map { it.exerciseId.trimEnd('.',')') }.toSet()
    var exerciseSeed=0L
    var skipRows=0
    paragraphs.forEachIndexed { index, paragraph ->
        val paragraphStart=lineStart
        lineStart+=paragraph.length+1
        if (skipRows>0) { skipRows--; return@forEachIndexed }
        if (cards && paragraph.isBlank()) {
            if (line.isNotEmpty() && line.last().baseline==y && x>left()) nextArea()
            return@forEachIndexed
        }
        if (index>0 && (!cards || x>left())) nextLine()
        style.startParagraph()
        if (solution && modern) {
            val label=paragraph.substringBefore(")  ","")
            if (label in labels) {
                exerciseSeed=label.hashCode().toLong()*0x482c01bL
                occurrences.clear()
                style.startExercise()
            }
        }
        if (solution && Regex("""^(?:\d+[A-Za-z]?|\?)\.  """).containsMatchIn(paragraph) &&
            y+2*pitch>bottom() && (line.isNotEmpty() || mathGlyphs.isNotEmpty())) nextArea()
        if (solution && '\t' in paragraph && paragraph.trimStart() !in verbatimRows) {
            val rows=paragraphs.asSequence().drop(index).takeWhile { '\t' in it && it.trimStart() !in verbatimRows }.map { it.split('\t') }.toList()
            val rectangular = rows.size in 1..20 && rows.all { row ->
                row.size == rows.first().size && row.all { it.length in 1..32 }
            }
            if (rectangular && (modern || rows.any { row -> row.any { it.length > 8 || it.any(Char::isWhitespace) } })) {
                val blocks = wrapTable(rows, paragraphStart, size, right()-left(), pitch, bottom()-top()-size) { word, offset ->
                    val relative=if (modern) offset-paragraphStart else offset
                    shapeWord(word, doc.seed xor exerciseSeed xor relative.toLong(), offset, relative)
                }
                for ((part,block) in blocks.withIndex()) {
                    if (part > 0) nextLine()
                    if (y - size * 1.18f + block.height > bottom()) nextArea()
                    val dx = left()
                    val dy = y - size * .82f
                    tables += Grid(block.grid.xs.map { dx + it }, block.grid.ys.map { dy + it })
                    line += block.letters.map { it.copy(x = dx + it.x, baseline = dy + it.baseline) }
                    y = top()+size+kotlin.math.floor((dy+block.height+size*.6f-top()-size)/pitch)*pitch
                }
                skipRows = rows.size - 1
                return@forEachIndexed
            }
            if (rectangular) {
                // Pack whole columns only. Repeat the row labels when the table wraps.
                val cells=rows.map { row -> row.map { value -> value.map { c ->
                    val g=profile.variantsFor(c).firstOrNull()
                    if(g==null) missing+=c.toString()
                    Letter(c.toString(),0f,0f,g?.let { it.advanceWidth*size/100f } ?: measure(c.toString(),size),g)
                } } }
                val widths=rows.first().indices.map { col ->
                    maxOf(size*2.7f, cells.maxOf { row -> row[col].sumOf { it.advance.toDouble() }.toFloat() } + size)
                }
                val maxRows=maxOf(2,((bottom()-top()-size*1.22f)/pitch).toInt()+1)
                var col=1
                while(col<widths.size) {
                    val labelWidth=minOf(widths[0],(right()-left())*.5f)
                    val xs=mutableListOf(left(),left()+labelWidth)
                    val selected=mutableListOf(0)
                    while(col<widths.size && (selected.size==1 || xs.last()+widths[col]<=right())) {
                        xs+=minOf(right(),xs.last()+widths[col])
                        selected+=col++
                    }
                    val chunks=rows.indices.drop(1).chunked(maxRows-1).ifEmpty { listOf(emptyList()) }
                    chunks.forEachIndexed { part, body ->
                        val block=listOf(0)+body
                        if(part>0 || y+(block.size-1)*pitch+size*.22f>bottom()) nextArea()
                        val topEdge=y-size*1.17f
                        tables+=Grid(xs, List(block.size+1) { topEdge+pitch*it })
                        for((i,cell) in selected.withIndex()) for((row,source) in block.withIndex()) {
                            val letters=cells[source][cell]
                            val width=letters.sumOf { it.advance.toDouble() }.toFloat()
                            val span=xs[i+1]-xs[i]
                            val scale=((span-size*.3f)/width.coerceAtLeast(.1f)).coerceIn(.01f,1f)
                            var start=xs[i]+(span-width*scale)/2
                            for(l in letters) {
                                line+=l.copy(x=start,baseline=y+row*pitch,pose=Pose(width=scale))
                                start+=l.advance*scale
                            }
                        }
                        y+=(block.size-1)*pitch
                    }
                    if(col<widths.size) nextLine()
                }
                skipRows=rows.size-1
                return@forEachIndexed
            }
        }
        if(doc.newPaper && paragraph.trimStart().startsWith("\\[")) {
            val formulaKey=if (solution && modern) exerciseSeed xor paragraph.hashCode().toLong() else index.toLong()
            val formula=displayFormula(paragraph,profile,size,doc.seed xor formulaKey)
            if(formula!=null) {
                val boxes=formula.glyphs.map { it.bounds }+formula.structuralStrokes.map { it.bounds() }
                val box=boxes.reduce { a,b -> a.union(b) }
                val indent=if(solution) size*2.15f else 2f
                if(box.width<=right()-left()-indent-2f && box.height<bottom()-top()-size) {
                    if(y-size+box.height>bottom()) nextArea()
                    val dx=left()+indent-box.minX
                    val dy=if(solution && box.height<=size) y-box.maxY else y-size-box.minY
                    mathGlyphs+=formula.glyphs.map { g ->
                        g.copy(x=g.x+dx,y=g.y+dy,bounds=g.bounds.translated(dx,dy),
                            strokes=g.strokes.map { it.transformed(1f,1f,dx,dy) })
                    }
                    bars+=formula.structuralStrokes.map { it.transformed(1f,1f,dx,dy) }
                    val extra=maxOf(0f,box.height-size)
                    y+=if(solution) kotlin.math.ceil((extra-size*.42f).coerceAtLeast(0f)/pitch)*pitch else extra
                    return@forEachIndexed
                }
            }
            if(solution) expressionWarnings+=paragraph
        }
        val occurrence=occurrences[paragraph] ?: 0
        occurrences[paragraph]=occurrence+1
        val key = doc.seed xor exerciseSeed xor (paragraph.hashCode().toLong() shl 16) xor
            (if (doc.naturalness>0 || forms!=null) occurrence.toLong()*0x482c01bL else 0L)
        for (token in tokens.findAll(paragraph)) {
            if (token.value.first().isWhitespace()) {
                for (space in token.value) x += if (space=='\t') size*1.6f else size*(if(modern && options.moving)
                        wordSpace+style.rhythm(key,0,token.range.first,token.range.first).shift else wordSpace)
                continue
            }
            val word = if (token.value.any(Char::isWhitespace)) {
                val parts=token.value.split(Regex("\\s+"),limit=2)
                val first=shapeWord(parts.first(),key,paragraphStart+token.range.first,token.range.first).toMutableList()
                if(first.isNotEmpty()) first[first.lastIndex]=first.last().copy(advance=first.last().advance+size*wordSpace)
                val next=token.range.last+1-parts.last().length
                first+shapeWord(parts.last(),key,paragraphStart+next,next)
            } else shapeWord(token.value, key, paragraphStart + token.range.first, token.range.first)
            val width = word.sumOf { it.advance.toDouble() }.toFloat()
            if (x>left() && x+width>right()) {
                nextLine()
                if(solution && paragraph.startsWith("     ") && width<=right()-left()-size*2.15f)
                    x+=size*2.15f
            }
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
    return Paper(config,size,pitch,doc.pageNumbers,pages,missing,profile,cards,inkArgb=doc.inkArgb,inkflow=modern && options.inkflow,seed=doc.seed,expressionWarnings=expressionWarnings,solutionSheet=solution)
}
