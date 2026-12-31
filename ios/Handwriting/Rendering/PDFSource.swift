import PDFKit
import UIKit

/// PDFKit character bounds use points from the lower left of the original
/// page. Convert them using the same crop and rotation as the background.
struct PDFSource {
    struct Run {
        let text: String
        let box: CGRect
        let angle: CGFloat
        let cap: CGFloat
        let ascent: CGFloat
        var width: CGFloat { angle == 0 ? box.width : box.height }
        var baseline: CGFloat { box.minY + ascent }
    }

    struct Page {
        let size: CGSize
        let content: CGPDFPage
        let transform: CGAffineTransform
        let runs: [Run]
        let masks: [CGRect]
        let incomplete: Bool
        var unchanged: Bool { incomplete || runs.isEmpty }

        init(_ content: CGPDFPage, _ page: PDFPage, _ text: String) throws {
            let crop = content.getBoxRect(.cropBox).standardized.intersection(content.getBoxRect(.mediaBox))
            guard (1...2400).contains(crop.width), (1...2400).contains(crop.height),
                  abs(crop.minX) < 1_000_000, abs(crop.minY) < 1_000_000 else { throw PDFSource.limit }
            let rotated = content.rotationAngle % 180 != 0
            let size = rotated ? CGSize(width: crop.height, height: crop.width) : crop.size
            let bounds = CGRect(origin: .zero, size: size)
            let transform = content.getDrawingTransform(.cropBox, rect: bounds, rotate: 0, preserveAspectRatio: true)
            self.size = size
            self.content = content
            self.transform = transform

            let attributes = page.attributedString
            let count = page.numberOfCharacters
            var runs: [Run] = [], masks: [CGRect] = []
            var buffer = "", box = CGRect.null, last = CGRect.null
            var spaces = 0, index = 0, runLength = 0, angle: CGFloat = 0
            var font: UIFont?
            var incomplete = false
            func finish() {
                guard !buffer.isEmpty else { return }
                let height = angle == 0 ? box.height : box.width
                let full = max(1, (font?.ascender ?? 0) - (font?.descender ?? 0))
                let cap = font.map { min(0.85, max(0.5, $0.capHeight / full)) } ?? 0.63
                let ascent = font.map { min(0.94, max(0.65, $0.ascender / full)) } ?? 0.79
                runs.append(Run(text: buffer, box: box, angle: angle, cap: height * cap, ascent: height * ascent))
                buffer = ""
                box = .null
                last = .null
                spaces = 0
                runLength = 0
                angle = 0
            }

            // PDFKit offsets are UTF-16. Keep composed umlauts and surrogate
            // pairs together even when their PDF text uses separate codes.
            for ch in text {
                let start = index
                index += ch.utf16.count
                if ch.isNewline || ch == "\t" {
                    finish()
                    continue
                }
                if ch.isWhitespace {
                    spaces += 1
                    continue
                }
                guard start < count else { incomplete = true; continue }
                let raw = page.characterBounds(at: start).applying(transform)
                let rect = CGRect(x: raw.minX, y: size.height - raw.maxY,
                                  width: raw.width, height: raw.height).intersection(bounds)
                guard !rect.isNull, rect.width > 0, rect.height > 0 else {
                    incomplete = true
                    continue
                }
                masks.append(rect)
                if !last.isNull {
                    let dx = rect.midX - last.midX
                    let dy = rect.midY - last.midY
                    if runLength == 1 && abs(dy) > abs(dx) * 2 && abs(dx) < last.width * 0.25 {
                        angle = dy > 0 ? .pi / 2 : -.pi / 2
                    }
                    let vertical = angle != 0
                    let across = vertical ? dx : dy
                    let oldHeight = vertical ? last.width : last.height
                    let newHeight = vertical ? rect.width : rect.height
                    let separation: CGFloat
                    if !vertical { separation = rect.minX - last.maxX }
                    else if angle > 0 { separation = rect.minY - last.maxY }
                    else { separation = last.minY - rect.maxY }
                    let limit = max(oldHeight, newHeight)
                    if abs(across) > limit * 0.32 || abs(oldHeight - newHeight) > limit * 0.28 ||
                        separation > limit * 1.15 || separation < -limit * 0.4 {
                        finish()
                    } else if spaces == 0 && separation > limit * 0.21 {
                        spaces = 1
                    }
                }
                if buffer.isEmpty {
                    font = nil
                    if let attributes, start < attributes.length {
                        font = attributes.attribute(.font, at: start, effectiveRange: nil) as? UIFont
                    }
                } else if spaces > 0 {
                    buffer += String(repeating: " ", count: min(3, spaces))
                }
                spaces = 0
                runLength += 1
                buffer.append(ch)
                box = box.union(rect)
                last = rect
            }
            finish()
            self.runs = runs
            self.masks = incomplete ? [] : masks
            self.incomplete = incomplete
        }

        /// Flatten the source first to avoid carrying hidden source text,
        /// actions, links or attachments into the resulting PDF. Only glyph
        /// rectangles are covered, leaving e.g. table rules between cells.
        func paintBackground(on context: CGContext, pixelLimit: CGFloat) throws {
            let scale = min(2, sqrt(pixelLimit / (size.width * size.height)))
            let width = Int(ceil(size.width * scale)), height = Int(ceil(size.height * scale))
            let bytes = width * 4
            guard let bitmap = CGContext(data: nil, width: width, height: height, bitsPerComponent: 8,
                                         bytesPerRow: bytes, space: CGColorSpaceCreateDeviceRGB(),
                                         bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue |
                                            CGBitmapInfo.byteOrder32Big.rawValue),
                  let data = bitmap.data?.assumingMemoryBound(to: UInt8.self) else { throw PDFSource.limit }
            bitmap.setFillColor(UIColor.white.cgColor)
            bitmap.fill(CGRect(x: 0, y: 0, width: width, height: height))
            let sx = CGFloat(width) / size.width, sy = CGFloat(height) / size.height
            bitmap.saveGState()
            bitmap.scaleBy(x: sx, y: sy)
            bitmap.concatenate(transform)
            bitmap.drawPDFPage(content)
            bitmap.restoreGState()
            bitmap.flush()

            var budget = width * height * 8
            for box in masks {
                let l = max(0, Int(floor((box.minX - 0.5) * sx)))
                let t = max(0, Int(floor((box.minY - 0.3) * sy)))
                let r = min(width, Int(ceil((box.maxX + 0.5) * sx)))
                let b = min(height, Int(ceil((box.maxY + 0.3) * sy)))
                guard l < r, t < b else { continue }
                budget -= (r - l) * (b - t)
                guard budget >= 0 else { throw PDFSource.limit }
                // Sample the nearby paper. Choosing the median keeps an isolated
                // black rule or an adjacent character from tinting a whole box.
                let xs = [l, (l + r) / 2, r - 1]
                let ys = [max(0, t - 1), min(height - 1, b)]
                var rgb: [UInt8] = []
                for channel in 0..<3 {
                    var values: [UInt8] = []
                    for y in ys {
                        for x in xs { values.append(data[y * bytes + x * 4 + channel]) }
                    }
                    rgb.append(values.sorted()[3])
                }
                for y in t..<b {
                    for x in l..<r {
                        let i = y * bytes + x * 4
                        data[i] = rgb[0]
                        data[i + 1] = rgb[1]
                        data[i + 2] = rgb[2]
                    }
                }
            }

            // Plain text pages do not need a large empty bitmap.
            var visible = false
            for i in stride(from: 0, to: height * bytes, by: 4) {
                if data[i] < 250 || data[i+1] < 250 || data[i+2] < 250 { visible = true; break }
            }
            guard visible else { return }
            guard let image = bitmap.makeImage() else { throw PDFSource.limit }
            let rect = CGRect(origin: .zero, size: size)
            context.saveGState()
            context.setBlendMode(.multiply)
            context.translateBy(x: 0, y: size.height)
            context.scaleBy(x: 1, y: -1)
            context.draw(image, in: rect)
            context.restoreGState()
        }
    }

    static var limit: StudioError {
        .message(tr("Diese Datei ist zu groß. Teile sie in kleinere Dokumente auf.",
                    "This file is too large. Split it into smaller documents."))
    }

    let text: String
    let pages: [Page]
    let omitted: [Int]
    let needsLetters: Bool

    init(data: Data, original: Bool) throws {
        guard data.count <= 40 * 1024 * 1024 else { throw Self.limit }
        let invalid = StudioError.message(tr("Diese PDF konnte nicht gelesen werden.", "Could not read this PDF."))
        guard let document = PDFDocument(data: data), document.pageCount > 0 else { throw invalid }
        guard !document.isLocked, document.allowsCopying else {
            throw StudioError.message(tr("Diese PDF ist geschützt.", "This PDF is protected."))
        }
        guard document.pageCount <= 150 else { throw Self.limit }
        var pages: [Page] = [], strings: [String] = [], omitted: [Int] = []
        var needsLetters = false
        var remaining = 50_000, area: CGFloat = 0
        for index in 0..<document.pageCount {
            try Task.checkCancellation()
            try autoreleasepool {
                guard let page = document.page(at: index), let ref = page.pageRef else { throw invalid }
                guard page.numberOfCharacters <= remaining else { throw Self.limit }
                let text = page.string ?? ""
                remaining -= text.utf16.count + (index == 0 ? 0 : 2)
                guard remaining >= 0 else { throw Self.limit }
                strings.append(text)
                if original {
                    let source = try Page(ref, page, text)
                    area += source.size.width * source.size.height
                    guard area <= 80_000_000 else { throw Self.limit }
                    pages.append(source)
                    if !source.unchanged && !needsLetters { needsLetters = WritingCoverage.requiresLetters(text) }
                } else if text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    omitted.append(index + 1)
                } else if !needsLetters {
                    needsLetters = WritingCoverage.requiresLetters(text)
                }
            }
        }
        text = strings.joined(separator: "\n\n")
        self.pages = pages
        self.omitted = omitted
        self.needsLetters = needsLetters
        guard !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              !original || pages.contains(where: { !$0.unchanged }) else {
            throw StudioError.message(tr("Wähle eine PDF mit markierbarem Text. Für ein Aufgabenfoto öffne „Hausaufgaben lösen“.",
                                         "Choose a PDF with selectable text. For a photo of a worksheet, open “Solve homework”."))
        }
    }
}
