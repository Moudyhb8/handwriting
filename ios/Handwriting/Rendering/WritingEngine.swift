import PDFKit
import UIKit

/// A render owns all its layout state. Invoked from a background task by both
/// the editor and export, without changing the saved handwriting profile.
enum WritingEngine {
    static func render(access: StudioAccess, pdf: Data?, text: String, profile: InkProfile, style: PageStyle) throws -> WrittenPDF {
        try access.check()
        try Task.checkCancellation()
        let source = style.original || text.isEmpty ? pdf : nil
        let input = try source.map { try PDFSource(data: $0, original: style.original) }
        let body = input?.text ?? text
        guard body.utf16.count <= 50_000 else { throw PDFSource.limit }
        guard !body.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            throw StudioError.message(tr("Gib zuerst Text ein.", "Enter some text first."))
        }
        let paper = InkPaper(style: style)
        var composer = try InkComposer(profile: profile, style: style)
        var count = 0, overflow = false
        var unchanged: [Int] = []
        let data = try makePDF(access, paper.rect) { renderer in
            if let input, style.original {
                // PDF renderers may retain every referenced image until the
                // document closes. Bound the total raster area across pages.
                let pixelLimit = min(2_000_000, 36_000_000 / CGFloat(input.pages.count))
                for page in input.pages {
                    try access.check()
                    try Task.checkCancellation()
                    count += 1
                    try autoreleasepool {
                        let sheet = InkPaper(style: style, originalSize: page.size)
                        sheet.begin(renderer, number: count, keepBlank: page.unchanged)
                        try page.paintBackground(on: renderer.cgContext, pixelLimit: pixelLimit)
                        if page.unchanged { unchanged.append(count) }
                        else { try writeOriginal(access, page, sheet, &composer, renderer.cgContext, &overflow) }
                    }
                }
            } else {
                try writeReflow(access, body, paper, &composer, renderer, &count, &overflow)
            }
        }
        return WrittenPDF(data: data, text: body, pageCount: count, missing: composer.missing.sorted(),
                          overflow: overflow, unchanged: unchanged, omitted: input?.omitted ?? [],
                          needsLetters: input?.needsLetters ?? WritingCoverage.requiresLetters(body),
                          coverage: composer.coverage)
    }

    private static let compact = CGRect(x: 0, y: 0, width: 380, height: 118)
    private static var caption: String {
        tr("Am See ist es still.\nDer Mond geht auf.", "The lake is still.\nThe moon is rising.")
    }

    static func example(access: StudioAccess) throws -> Data {
        try makePDF(access, compact) { renderer in
            renderer.beginPage()
            let attributes: [NSAttributedString.Key: Any] = [.font: UIFont.systemFont(ofSize: 28),
                                                              .foregroundColor: UIColor.black]
            for (index, line) in caption.components(separatedBy: "\n").enumerated() {
                let origin = CGPoint(x: 24, y: 19 + CGFloat(index) * 41)
                (line as NSString).draw(at: origin, withAttributes: attributes)
            }
        }
    }

    static func sample(access: StudioAccess, profile: InkProfile, style: PageStyle = PageStyle()) throws -> Data {
        try access.check()
        // Draw the preview directly. No OCR or PDF text extraction is needed for known text.
        var composer = try InkComposer(profile: profile, style: style)
        let paper = InkPaper(style: style, originalSize: compact.size)
        let mathOnly = profile.mathReady && !profile.textReady
        let lines = mathOnly ? ["12 + 8 = 20", "√(9) + 2² = 7"] : caption.components(separatedBy: "\n")
        let unit = style.original ? 0.235 * style.scale : min(0.31, style.size * 0.014)
        return try makePDF(access, compact) { renderer in
            paper.begin(renderer, number: 1)
            for (index, line) in lines.enumerated() {
                let marks = try composer.compose(line, ruled: paper.ruled)
                let available = compact.width - 48
                let layout = InkLine(marks[...], available: available / unit)
                let fit = min(1, available / max(0.01, layout.length * unit))
                let origin = CGPoint(x: 24, y: 45 + CGFloat(index) * 42)
                paper.draw(layout, at: origin, unit: unit, fit: fit, on: renderer.cgContext)
            }
        }
    }

    private static func makePDF(_ access: StudioAccess, _ bounds: CGRect, _ draw: (UIGraphicsPDFRendererContext) throws -> Void) throws -> Data {
        try access.check()
        var failure: Error?
        let data = UIGraphicsPDFRenderer(bounds: bounds).pdfData { renderer in
            do { try draw(renderer) } catch { failure = error }
        }
        if let failure { throw failure }
        try access.check()
        guard data.count <= 80 * 1024 * 1024 else { throw PDFSource.limit }
        return data
    }

    private static func writeOriginal(_ access: StudioAccess, _ page: PDFSource.Page, _ paper: InkPaper, _ composer: inout InkComposer,
                                      _ cg: CGContext, _ overflow: inout Bool) throws {
        let scale = min(1, max(0.45, paper.style.scale))
        // Work in visual rows, so a table cell cannot consume the next cell's
        // text area. Baselines move as a unit when writing on ruled paper.
        let rows = Dictionary(grouping: page.runs) { run in Int((run.baseline * 2).rounded()) }
        var previousBottom: CGFloat = 0
        for key in rows.keys.sorted() {
            try access.check()
            try Task.checkCancellation()
            guard let runs = rows[key]?.sorted(by: { $0.box.minX < $1.box.minX }) else { continue }
            let originalY = CGFloat(key) / 2
            let cap = runs.map(\.cap).max() ?? 0
            let magnification = paper.ruled ? 1.42 - min(0.19, max(0, (cap / 0.72 - 12) * 0.015)) : 1
            var y = originalY
            if paper.ruled {
                let earliest = previousBottom + cap * scale * magnification + 1.5
                let low = ceil((earliest - paper.firstRule) / paper.step)
                let nearest = ((originalY - paper.firstRule) / paper.step).rounded()
                let snapped = paper.firstRule + max(low, nearest) * paper.step
                if snapped + cap * 0.35 <= page.size.height && abs(snapped - y) <= paper.step * 1.5 {
                    y = snapped
                } else {
                    overflow = true
                }
            }
            for (i, run) in runs.enumerated() {
                let marks = try composer.compose(run.text, ruled: paper.ruled)
                guard !marks.isEmpty else { continue }
                let unit = max(0.001, run.cap * scale * magnification / 100)
                let vertical = run.angle != 0
                let single = runs.count == 1 && !vertical
                let anchor = run.box
                let centered = single && abs(anchor.midX - page.size.width / 2) < run.cap * 0.4
                let rightAligned = single && !centered && page.size.width - anchor.maxX < run.cap * 1.8
                let slack = single ? min(run.cap * 1.5, run.width * 0.075) : 0
                let right = i + 1 < runs.count ? min(page.size.width, runs[i + 1].box.minX) : page.size.width
                let room = rightAligned ? anchor.maxX : (centered ? page.size.width : right - anchor.minX)
                let available = vertical ? run.width : max(0.1, min(room, run.width * magnification + slack))
                let line = InkLine(marks[...], available: available / unit)
                let length = min(available, line.length * unit)
                let fit = min(1, available / max(0.001, line.length * unit))
                if line.overflow { overflow = true }
                cg.saveGState()
                let origin: CGPoint
                if vertical {
                    cg.translateBy(x: run.angle > 0 ? anchor.maxX : anchor.minX,
                                   y: run.angle > 0 ? anchor.minY : anchor.maxY)
                    cg.rotate(by: run.angle)
                    origin = CGPoint(x: 0, y: run.ascent)
                } else {
                    let x = centered ? (page.size.width - length) / 2 :
                        (rightAligned ? anchor.maxX - length : anchor.minX)
                    let top = (marks.map(\.top).min() ?? 0) * unit
                    let bottom = (marks.map(\.bottom).max() ?? 0) * unit
                    let baseline = max(-top, min(y, page.size.height - bottom))
                    if abs(baseline - y) > 0.5 { overflow = true }
                    if paper.ruled { previousBottom = max(previousBottom, baseline + bottom) }
                    origin = CGPoint(x: max(0, min(page.size.width - length, x)), y: baseline)
                }
                paper.draw(line, at: origin, unit: unit, fit: fit, on: cg)
                cg.restoreGState()
            }
        }
    }

    private static func writeReflow(_ access: StudioAccess, _ text: String, _ paper: InkPaper, _ composer: inout InkComposer,
                                    _ renderer: UIGraphicsPDFRendererContext,
                                    _ count: inout Int, _ overflow: inout Bool) throws {
        let start = paper.margin + paper.size
        let bottom = paper.rect.height - paper.margin - paper.size * 0.36
        let unit = paper.size / 100
        var y = start
        func newPage() throws {
            guard count < 150 else { throw PDFSource.limit }
            count += 1
            paper.begin(renderer, number: count)
            y = start
        }
        func ensureRoom(_ lines: Int = 1) throws {
            if y + CGFloat(lines - 1) * paper.pitch > bottom { try newPage() }
        }
        try newPage()
        let paragraphs = text.replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n").components(separatedBy: "\n")
        var i = 0
        while i < paragraphs.count {
            try access.check()
            try Task.checkCancellation()
            let paragraph = paragraphs[i]
            i += 1
            if paragraph.contains("\t") && !paragraph.hasPrefix("\t") {
                let first = paragraph.components(separatedBy: "\t")
                if (2...12).contains(first.count) {
                    var table = [first]
                    while i < paragraphs.count && paragraphs[i].contains("\t") {
                        let row = paragraphs[i].components(separatedBy: "\t")
                        if row.count != first.count { break }
                        table.append(row)
                        i += 1
                    }
                    if table.count > 1 {
                        let perRow = min(6, max(2, Int(paper.available / (paper.size * 4))))
                        var column = 1
                        while column < first.count {
                            let end = min(first.count, column + perRow - 1)
                            let selected = [0] + Array(column..<end)
                            let span = paper.available / CGFloat(selected.count)
                            let cellUnit = unit * 0.84
                            let width = (span - paper.size * 0.5) / cellUnit
                            var header: [[InkMark]] = []
                            var row = 0
                            while row < table.count {
                                let cells = try selected.map { try composer.compose(table[row][$0], ruled: paper.ruled) }
                                if row == 0 { header = cells }
                                let lines = cells.map { InkLine.wrap($0, available: width) }
                                let height = max(1, lines.map(\.count).max() ?? 1)
                                if y > start && y + CGFloat(height - 1) * paper.pitch > bottom {
                                    try newPage()
                                    if row > 0 {
                                        let headings = header.map { InkLine($0[...], available: width) }
                                        drawRow(headings, paper, renderer.cgContext, cellUnit, y, &overflow)
                                        y += paper.pitch
                                    }
                                }
                                for n in 0..<height {
                                    try ensureRoom()
                                    let current = lines.map { n < $0.count ? $0[n] : InkLine([], available: width) }
                                    drawRow(current, paper, renderer.cgContext, cellUnit, y, &overflow)
                                    y += paper.pitch
                                }
                                row += 1
                            }
                            column = end
                        }
                        continue
                    }
                }
            }
            if let formula = try InkFormula.make(paragraph, composer: &composer) {
                let ratio = min(1, paper.available / max(1, formula.width * unit))
                let lines = max(1, Int(ceil(formula.height * unit * ratio / paper.pitch)))
                try ensureRoom(lines)
                formula.draw(on: renderer.cgContext, paper: paper, unit: unit * ratio,
                             at: CGPoint(x: paper.margin, y: y - paper.size))
                if ratio < 0.8 { overflow = true }
                y += paper.pitch * CGFloat(lines)
                continue
            }
            let indent = paragraph.prefix(while: { $0 == " " || $0 == "\t" }).reduce(CGFloat.zero) {
                $0 + paper.size * ($1 == "\t" ? 1.6 : 0.43)
            }
            let left = min(paper.available * 0.5, indent)
            let available = paper.available - left
            let marks = try composer.compose(paragraph, ruled: paper.ruled)
            let lines = InkLine.wrap(marks, available: available / unit)
            if lines.isEmpty { y += paper.pitch }
            for line in lines {
                try ensureRoom()
                let fit = min(1, available / max(0.001, line.length * unit))
                paper.draw(line, at: CGPoint(x: paper.margin + left, y: y), unit: unit,
                           fit: fit, on: renderer.cgContext)
                if line.overflow { overflow = true }
                y += paper.pitch
            }
        }
    }

    private static func drawRow(_ cells: [InkLine], _ paper: InkPaper, _ cg: CGContext,
                                _ unit: CGFloat, _ y: CGFloat, _ overflow: inout Bool) {
        let span = paper.available / CGFloat(cells.count)
        let available = span - paper.size * 0.5
        cg.saveGState()
        cg.setLineWidth(0.52)
        for (i, line) in cells.enumerated() {
            let left = paper.margin + CGFloat(i) * span
            let rect = CGRect(x: left, y: y - paper.size * 1.05, width: span, height: paper.pitch)
            cg.stroke(rect)
            let fit = min(1, available / max(0.001, line.length * unit))
            let x = left + (span - line.length * unit * fit) / 2
            paper.draw(line, at: CGPoint(x: x, y: y), unit: unit, fit: fit, on: cg)
            if line.overflow { overflow = true }
        }
        cg.restoreGState()
    }
}
