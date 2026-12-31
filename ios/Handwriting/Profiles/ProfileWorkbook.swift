import PDFKit
import UIKit

enum ProfileWorkbook: String, CaseIterable {
    case full, math

    var pages: [Int] { self == .math ? [2] : [0, 1] }
    var name: String {
        self == .math ? tr("Handwriting-Mathe", "Handwriting-Math") : tr("Handwriting-Komplett", "Handwriting-Complete")
    }
    static let codes = [0xD53, 0xD6C, 0xD95]
    static let paper = CGRect(x: 0, y: 0, width: 595, height: 842)
    static let corners = [CGPoint(x: 24, y: 24), CGPoint(x: 571, y: 24),
                          CGPoint(x: 571, y: 818), CGPoint(x: 24, y: 818)]
    private static let legacySheets: [String] = {
        let start = "agimä?"
        var rest = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789ÄÖÜäöüß.,:;!?-–—'’„“”\"()[]/+=%&@#€$"
            .filter { !start.contains($0) }
        var sets = [start]
        while !rest.isEmpty {
            sets.append(String(rest.prefix(30)))
            rest.removeFirst(min(30, rest.count))
        }
        return sets + ["eennaaiirrssttuullhh"]
    }()

    struct Cell {
        let label: String
        let box: CGRect
    }

    static func cells(_ index: Int, legacy: Bool = false) -> [Cell] {
        let chars = legacy ? legacySheets[index] : ProfileAlphabet.sheets[index]
        let cols = legacy ? (index == 0 ? 3 : 5) : (index == 2 ? 6 : 8)
        let step = (legacy ? 525 : 528) / cols
        let row = legacy ? (index == 0 ? 206 : 103) : 76
        return chars.enumerated().map { i, ch in
            let x = (legacy ? 40 : 37) + (i % cols) * step
            let y = (legacy ? 132 : 122) + (i / cols) * row
            let box = CGRect(x: x, y: y, width: step - (legacy ? 10 : 7), height: legacy ? row - 28 : 54)
            return Cell(label: String(ch), box: box)
        }
    }

    func pdf(access: StudioAccess, included: Set<Character>? = nil, overlay: ((CGContext, Int) -> Void)? = nil) throws -> Data {
        try access.check()
        let data = UIGraphicsPDFRenderer(bounds: Self.paper).pdfData { pdf in
            for index in pages {
                guard access.valid else { return }
                let chars = ProfileAlphabet.sheets[index]
                if let included, included.isDisjoint(with: chars) { continue }
                pdf.beginPage()
                let context = pdf.cgContext
                let ink = UIColor(red: 0.09, green: 0.10, blue: 0.20, alpha: 1)
                let blue = UIColor(red: 0.25, green: 0.34, blue: 0.84, alpha: 1)
                let grey = UIColor(red: 0.33, green: 0.37, blue: 0.47, alpha: 1)
                func text(_ string: String, _ x: CGFloat, _ y: CGFloat, _ size: CGFloat, _ color: UIColor, bold: Bool = false) {
                    let font = UIFont.systemFont(ofSize: size, weight: bold ? .bold : .regular)
                    (string as NSString).draw(at: CGPoint(x: x, y: y - font.ascender),
                                              withAttributes: [.font: font, .foregroundColor: color])
                }
                func guides(_ box: CGRect) {
                    context.setLineWidth(0.7)
                    context.setStrokeColor(UIColor(red: 0.81, green: 0.87, blue: 0.86, alpha: 1).cgColor)
                    context.stroke(box)
                    context.setStrokeColor(UIColor(red: 0.66, green: 0.79, blue: 0.77, alpha: 1).cgColor)
                    for fraction: CGFloat in [0.39, 0.72] {
                        let y = box.minY + box.height * fraction
                        context.move(to: CGPoint(x: box.minX, y: y))
                        context.addLine(to: CGPoint(x: box.maxX, y: y))
                        context.strokePath()
                    }
                }
                context.setFillColor(UIColor.white.cgColor)
                context.fill(Self.paper)
                context.setFillColor(ink.cgColor)
                for point in Self.corners {
                    context.fill(CGRect(x: point.x - 7, y: point.y - 7, width: 14, height: 14))
                }
                for bit in 0..<12 where Self.codes[index] & (1 << bit) != 0 {
                    context.fill(CGRect(x: 233 + bit * 11, y: 21, width: 7, height: 7))
                }
                let titles = [tr("Meine Schrift", "My handwriting"), tr("Großbuchstaben & Extras", "Capital letters & extras"),
                              tr("Mathematik", "Mathematics")]
                text(titles[index], 37, 62, 21, ink, bold: true)
                text("HANDWRITING    /    V2", 449, 60, 10, blue, bold: true)
                text(tr("Schreibe mit dunkler Tinte. Lass frei, was du nicht brauchst.",
                        "Use dark ink. Leave any fields you don't need blank."), 37, 86, 10, grey)
                var printed = Set<String>()
                for (i, cell) in Self.cells(index).enumerated() {
                    if let included {
                        guard let ch = cell.label.first, included.contains(ch), printed.insert(cell.label).inserted else { continue }
                    }
                    text(cell.label, cell.box.minX + 2, cell.box.minY - 5, 15, blue, bold: true)
                    if index == 0 && (i == 30 || i == 31) {
                        text("Var.", cell.box.minX + 19, cell.box.minY - 5, 8, grey)
                    }
                    guides(cell.box)
                }
                if included == nil {
                    let example = index == 2 ? "√(9) + 2² = 7" : tr("so sieht es aus", "this is my writing")
                    text(tr("Probe    ", "Sample    ") + example, 37, 730, 12, blue, bold: true)
                    guides(CGRect(x: 37, y: 741, width: 521, height: 47))
                    text(tr("Eckmarken frei lassen", "Keep corner marks clear"), 37, 813, 9, grey)
                    text("A4     /     0\(index + 1)", 485, 813, 10, blue, bold: true)
                }
                overlay?(context, index)
            }
        }
        try access.check()
        return data
    }

    private struct Registration {
        let corners: [CGPoint]
        let page: Int
        let legacy: Bool

        func map(_ x: CGFloat, _ y: CGFloat) -> CGPoint {
            let a = corners[0], b = corners[1], d = corners[3]
            let u = (x - 24) / 547, v = (y - 24) / 794
            return CGPoint(x: a.x + (b.x - a.x) * u + (d.x - a.x) * v,
                           y: a.y + (b.y - a.y) * u + (d.y - a.y) * v)
        }
    }

    // Work in points for registration, then sample the original full-resolution image.
    private static func register(_ raster: ProfileRaster) -> Registration? {
        let w = raster.width / 3, h = raster.height / 3
        guard min(w, h) >= 460 else { return nil }
        func dark(_ x: Int, _ y: Int) -> Bool { raster.grey(x * 3 + 1, y * 3 + 1) < 100 }
        var found = [CGPoint]()
        for (sx, sy) in [(0, 0), (w - 75, 0), (w - 75, h - 75), (0, h - 75)] {
            var sumX = 0, sumY = 0, count = 0
            for y in (sy + 4)..<(sy + 71) {
                for x in (sx + 4)..<(sx + 71) where dark(x, y) {
                    if (-4...4).allSatisfy({ dy in (-4...4).allSatisfy { dx in dark(x + dx, y + dy) } }) {
                        sumX += x
                        sumY += y
                        count += 1
                    }
                }
            }
            guard (6...130).contains(count) else { return nil }
            found.append(CGPoint(x: CGFloat(sumX) / CGFloat(count) + 0.5, y: CGFloat(sumY) / CGFloat(count) + 0.5))
        }
        for turn in 0..<4 {
            let corners = (0..<4).map { found[($0 + turn) % 4] }
            let reg = Registration(corners: corners, page: 0, legacy: false)
            let a = corners[0], b = corners[1], c = corners[2], d = corners[3]
            let dx = hypot(a.x - b.x, a.y - b.y) / 547, dy = hypot(a.x - d.x, a.y - d.y) / 794
            let check = reg.map(571, 818)
            guard (0.8...1.23).contains(dx), abs(dx - dy) < 0.035, hypot(check.x - c.x, check.y - c.y) <= 3 else { continue }
            var code = 0
            for bit in 0..<12 {
                let p = reg.map(236.5 + CGFloat(bit * 11), 24.5)
                if dark(Int(p.x), Int(p.y)) { code |= 1 << bit }
            }
            if let index = codes.firstIndex(of: code) {
                return Registration(corners: corners, page: index, legacy: false)
            }
            if let index = legacySheets.indices.first(where: { (0xA20 | $0) == code }) {
                return Registration(corners: corners, page: index, legacy: true)
            }
        }
        return nil
    }

    static func read(_ data: Data) throws -> [InkSample] {
        var seen = Set<Int>()
        var samples = [InkSample]()
        try ProfileRaster.pages(data) { raster, _ in
            guard let registration = register(raster),
                  seen.insert(registration.page + (registration.legacy ? 10 : 0)).inserted else {
                throw StudioError.message(tr(
                    "Prüfe die Vorlage. Jede Seite braucht vier freie Eckmarken und darf nur einmal vorkommen.",
                    "Check the template. Each page needs four clear corner marks and may appear only once."
                ))
            }
            for cell in cells(registration.page, legacy: registration.legacy) {
                try Task.checkCancellation()
                let scale: CGFloat = registration.legacy ? 2 : 3
                let width = Int(cell.box.width * scale), height = Int(cell.box.height * scale)
                var bits = [UInt8](repeating: 0, count: width * height)
                for y in 0..<height {
                    let cy = cell.box.minY + (CGFloat(y) + 0.5) / scale
                    let a = registration.map(cell.box.minX, cy), b = registration.map(cell.box.maxX, cy)
                    for x in 0..<width {
                        let fraction = (CGFloat(x) + 0.5) / CGFloat(width)
                        let px = Int((a.x + (b.x - a.x) * fraction) * 3)
                        let py = Int((a.y + (b.y - a.y) * fraction) * 3)
                        if raster.grey(px, py) < 155 { bits[y * width + x] = 1 }
                    }
                }
                if let sample = InkMask(width: width, height: height, pixels: bits).sample(cell.label, template: true) {
                    samples.append(sample)
                }
            }
        }
        guard !samples.isEmpty else {
            throw StudioError.message(tr("Keine Schrift gefunden. Speichere die ausgefüllte Vorlage mit allen Markierungen.",
                                         "No handwriting found. Save the filled template with all its annotations."))
        }
        return samples
    }
}

// Decode one page at a time. PDFKit includes annotations made with Markup and Apple Pencil.
extension ProfileRaster {
    static func pages(_ data: Data, visit: (ProfileRaster, Int) throws -> Void) throws {
        let invalid = StudioError.message(tr("Wähle eine lesbare PDF mit höchstens sechs Seiten.",
                                             "Choose a readable PDF with up to six pages."))
        guard data.count <= 32 * 1024 * 1024, data.starts(with: "%PDF-".utf8),
              let document = PDFDocument(data: data), !document.isLocked, (1...6).contains(document.pageCount)
        else { throw invalid }
        for index in 0..<document.pageCount {
            try Task.checkCancellation()
            try autoreleasepool {
                guard let page = document.page(at: index) else { throw invalid }
                let bounds = page.bounds(for: .cropBox)
                guard bounds.width.isFinite, bounds.height.isFinite, bounds.width > 0, bounds.height > 0,
                      max(bounds.width, bounds.height) < 100_000 else { throw invalid }
                let rotated = page.rotation % 180 != 0
                let scale = 2526 / max(bounds.width, bounds.height)
                let w = Int(((rotated ? bounds.height : bounds.width) * scale).rounded())
                let h = Int(((rotated ? bounds.width : bounds.height) * scale).rounded())
                guard min(w, h) >= 120 else { throw invalid }
                // A raw bitmap CGContext already has Quartz's lower-left user origin, as
                // does PDFKit. The resulting CGImage bytes start with the top row.
                var pixels = [UInt8](repeating: 255, count: w * h)
                try pixels.withUnsafeMutableBytes { raw in
                    guard let context = CGContext(data: raw.baseAddress, width: w, height: h, bitsPerComponent: 8,
                                                  bytesPerRow: w, space: CGColorSpaceCreateDeviceGray(),
                                                  bitmapInfo: CGImageAlphaInfo.none.rawValue) else { throw invalid }
                    context.scaleBy(x: scale, y: scale)
                    page.displaysAnnotations = true
                    page.draw(with: .cropBox, to: context)
                }
                try visit(ProfileRaster(width: w, height: h, pixels: pixels), index + 1)
            }
        }
    }
}
