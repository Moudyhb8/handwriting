import Foundation

/// XorWow, seeded like the Android writer. Each event has its own stream, so
/// changing the number of pen samples cannot affect the following letters.
private struct StrokeRandom {
    private var x: UInt32
    private var y: UInt32
    private var z: UInt32 = 0
    private var w: UInt32 = 0
    private var v: UInt32
    private var addend: UInt32

    init(_ seed: Int64) {
        let a = UInt32(truncatingIfNeeded: seed)
        let b = UInt32(truncatingIfNeeded: seed >> 32)
        x = a
        y = b
        v = ~a
        addend = (a << 10) ^ (b >> 4)
        for _ in 0..<64 { _ = next() }
    }

    private mutating func next() -> UInt32 {
        let t = x ^ (x >> 2)
        x = y
        y = z
        z = w
        w = v
        v = t ^ (t << 1) ^ v ^ (v << 4)
        addend &+= 362437
        return v &+ addend
    }

    mutating func unit() -> CGFloat { CGFloat(next() >> 8) / 16_777_216 }

    static func sample(_ seed: Int64) -> CGFloat {
        var stream = StrokeRandom(seed)
        return stream.unit()
    }
}

/// All dimensions are still in design units. Strokes have been projected
/// relative to the writing line, including their individual shear and slant.
struct InkMark {
    let label: String
    let strokes: [[PenPoint]]
    let pen: CGFloat
    let left: CGFloat
    let width: CGFloat
    let top: CGFloat
    let bottom: CGFloat
    let gap: CGFloat
    let reserve: CGFloat
    let word: Bool
    let mayJoin: Bool

    var advance: CGFloat { width + gap }
}

struct InkLine {
    let marks: ArraySlice<InkMark>
    let stretch: CGFloat
    let compression: CGFloat
    let length: CGFloat
    let overflow: Bool

    /// Take spare letter spacing first and retain visible word boundaries.
    /// A very tight cell gets a fit warning and stays inside its own rectangle.
    init(_ marks: ArraySlice<InkMark>, available: CGFloat) {
        self.marks = marks
        let solid = marks.reduce(CGFloat.zero) { $0 + $1.width }
        let gaps = marks.dropFirst().reduce(CGFloat.zero) { $0 + $1.gap }
        let spare = marks.dropFirst().reduce(CGFloat.zero) { $0 + $1.reserve }
        let squeeze = min(spare, max(0, solid + gaps - available))
        compression = spare > 0 ? squeeze / spare : 0
        let fit = min(1, (available - gaps + squeeze) / max(solid, 0.01))
        overflow = fit < 0.8
        stretch = max(0.8, fit)
        length = solid * stretch + gaps - squeeze
    }

    /// Greedy wrap at the last complete word. Very long URLs and runs
    /// without spaces are split at grapheme boundaries.
    static func wrap(_ marks: [InkMark], available: CGFloat) -> [InkLine] {
        var lines: [InkLine] = []
        var first = 0
        while first < marks.count {
            var end = first
            var boundary = first
            var length: CGFloat = 0
            while end < marks.count {
                let mark = marks[end]
                if mark.word { boundary = end }
                length += end == first ? mark.width : mark.advance
                if length > available && end > first { break }
                end += 1
            }
            if end < marks.count && boundary > first { end = boundary }
            lines.append(InkLine(marks[first..<end], available: available))
            first = end
        }
        return lines
    }
}

struct InkComposer {
    private struct Pose {
        var width: CGFloat = 1
        var height: CGFloat = 1
        var shear: CGFloat = 0
        var shift: CGFloat = 0
        var spacing: CGFloat = 0
    }

    private let design: InkDesign
    private let style: PageStyle
    private let amount: CGFloat
    private let widthRange: CGFloat
    private var recent: [String: [Int]] = [:]
    private var offset = 0
    private var pointBudget = 2_500_000
    private(set) var coverage = WritingCoverage()
    private(set) var missing: Set<String> = []

    init(profile: InkProfile, style: PageStyle) throws {
        design = try InkDesign(profile)
        self.style = style
        amount = max(0, min(1, style.naturalness))
        var spread: [CGFloat] = []
        for (label, glyphs) in profile.forms where glyphs.count > 1 && label.first?.isLetter == true {
            let count = CGFloat(glyphs.count)
            let average = max(1, glyphs.reduce(0) { $0 + $1.width } / count)
            let deviation = glyphs.reduce(CGFloat.zero) { $0 + abs($1.width / average - 1) }
            spread.append(deviation / count)
        }
        widthRange = spread.isEmpty ? 0.043 : min(0.06, max(0.02, spread.sorted()[spread.count / 2]))
    }

    private var rotating: Bool { style.vary && style.tracking == 0 && !style.tilt }
    private var moving: Bool { style.movement && !style.tilt }

    private mutating func select(_ label: String, _ options: [InkGlyph], _ repeated: Bool) -> InkGlyph {
        guard rotating, options.count > 1 else { return options[0] }
        let history = recent[label] ?? []
        let alternating = history.count == 3 && history[0] == history[2]
        let allow = options.count == 2 && alternating && !repeated &&
            StrokeRandom.sample(style.seed ^ (Int64(offset) &* 7919)) > 0.5
        let avoid = history.suffix(options.count >= 4 ? 2 : 1)
        let possible = options.indices.filter { allow || !avoid.contains($0) }
        let index = Int(StrokeRandom.sample(style.seed ^ Int64(offset)) * CGFloat(possible.count))
        let chosen = possible[index]
        recent[label] = Array(history.suffix(2)) + [chosen]
        return options[chosen]
    }

    private func pose(row: CGFloat, beat: CGFloat, line: Int, word: Int, ruled: Bool) -> Pose {
        var p = Pose()
        if moving && amount > 0 {
            let phase = row + CGFloat(offset - line) * 0.17
            let hand = beat + CGFloat(offset - word) * 0.39
            let pace = amount * (0.6 * sin(phase) + 0.4 * sin(hand))
            let lean = amount * (0.65 * cos(phase) + 0.35 * cos(hand))
            p.width += pace * widthRange
            p.height += lean * 0.025
            p.shift = ruled ? 0 : pace * 2
            p.shear = lean * 0.04
            p.spacing = pace * 1.32
        }
        if style.tilt {
            p.shear += (StrokeRandom.sample(style.seed ^ (Int64(offset) &* 7919)) - 0.5) * 0.125
        }
        if rotating && amount > 0 {
            let variation = amount * (StrokeRandom.sample(style.seed ^ (Int64(offset) &* 9619)) - 0.5)
            p.width += variation * 0.045
            p.height += variation * 0.035
        }
        return p
    }

    private func projected(_ glyph: InkGlyph, _ pose: Pose, vary: Bool) -> [[PenPoint]] {
        var stream = StrokeRandom(style.seed ^ (Int64(offset) &* -7046029254386353131))
        func swing() -> CGFloat { (stream.unit() * 2 - 1) * amount }
        let arch = swing(), entry = swing(), axis = swing(), shoulder = swing(), foot = swing()
        return glyph.strokes.map { stroke in stroke.map { point in
            var p = point
            if vary && amount > 0 {
                let x = min(1, max(0, point.x / glyph.width))
                let y = min(1, max(0, point.y / glyph.height))
                let waist = sin(CGFloat.pi * y), middle = sin(CGFloat.pi * x)
                var bend = axis * 0.051 * waist + entry * 0.064 * (0.5 - y) * middle
                bend += shoulder * 0.048 * x * x * y + foot * 0.053 * (2 * x - 1) * waist
                let lift = arch * 0.057 * middle * (1 - y) + shoulder * 0.038 * sin(2 * .pi * x) * waist
                p.x += glyph.width * max(-0.11, min(0.11, bend))
                p.y += glyph.height * max(-0.09, min(0.09, lift))
            }
            p.y = (p.y - glyph.baseline) * pose.height
            p.x = p.x * pose.width + p.y * pose.shear
            p.y += pose.shift
            return p
        }}
    }

    mutating func compose(_ text: String, ruled: Bool = false) throws -> [InkMark] {
        var marks: [InkMark] = []
        var previous: Character?
        var skipped = 0
        let line = offset
        let row = StrokeRandom.sample(style.seed ^ (Int64(line) &* 0x45d9f3b)) * 2 * CGFloat.pi
        var word = line
        var beat: CGFloat = 0
        // A single PDF glyph may encode several Latin letters. Avoid broad
        // compatibility folding, which would turn x² into x2.
        var normalized = text.precomposedStringWithCanonicalMapping
        for ligature in ["ﬀ", "ﬁ", "ﬂ", "ﬃ", "ﬄ", "ﬅ", "ﬆ"] where normalized.contains(ligature) {
            normalized = normalized.replacingOccurrences(of: ligature, with: ligature.decomposedStringWithCompatibilityMapping)
        }
        var tail = normalized[...]
        let extra = CGFloat(max(0, min(8, style.tracking)))
        while let ch = tail.first {
            if ch.isWhitespace || "\u{ad}\u{200b}\u{feff}".contains(ch) {
                if ch.isWhitespace { skipped += ch == "\t" ? 4 : 1 }
                offset += tail.removeFirst().utf16.count
                continue
            }
            if skipped > 0 || marks.isEmpty {
                word = offset
                beat = StrokeRandom.sample(style.seed ^ (Int64(word) &* -7046029254386353131)) * 2 * CGFloat.pi
            }
            let joins = style.tilt || style.tracking != 0 ? nil : design.joins[ch]
            let label = joins?.first(where: { tail.hasPrefix($0) }) ?? String(ch)
            let p = pose(row: row, beat: beat, line: line, word: word, ruled: ruled)
            var strokes: [[PenPoint]] = []
            var pen: CGFloat = 0
            var mayJoin = false
            var bounds = CGRect(x: 0, y: -100, width: 100, height: 128)
            if let options = design.variants[label] {
                let glyph = select(label, options, previous == ch && skipped == 0)
                coverage.record(label, sample: glyph)
                mayJoin = moving && style.tracking == 0 && !glyph.estimated && label.count == 1 && ch.isLowercase
                pointBudget -= glyph.strokes.reduce(0) { $0 + $1.count }
                guard pointBudget >= 0 else {
                    throw StudioError.message(tr("Zu viele Stiftpunkte. Teile die Datei auf.",
                                                 "Too many pen points. Split the document."))
                }
                strokes = projected(glyph, p, vary: rotating && (ch.isLetter || ch.isNumber))
                pen = glyph.pen
                bounds = .null
                for stroke in strokes {
                    for point in stroke {
                        bounds = bounds.union(CGRect(x: point.x, y: point.y, width: 0, height: 0))
                    }
                }
                let radius = pen * 0.58
                let horizontal = radius * (p.width + abs(p.shear * p.height) * 1.25)
                bounds = bounds.insetBy(dx: -horizontal, dy: -radius)
            } else {
                coverage.record(label, sample: nil)
                missing.insert(label)
            }

            var gap = design.gap
            if skipped > 0 {
                let rhythm = moving ? amount * 0.06 * sin(row + CGFloat(marks.count) * 0.34) : 0
                gap = design.space * (1 + rhythm) + CGFloat(min(2, skipped - 1)) * 12
            } else if ".,?!“".contains(ch) || previous == "„" {
                gap = 4.5
            } else if "co".contains(ch) || previous.map({ "TVWFrof".contains($0) }) == true {
                gap *= 0.79
            }
            gap = max(3, gap + extra + p.spacing)
            let reserve = skipped > 0 ? max(0, gap - 43) : (extra == 0 ? max(0, gap - 7) : 0)
            marks.append(InkMark(label: label, strokes: strokes, pen: pen, left: bounds.minX, width: bounds.width,
                                 top: bounds.minY, bottom: bounds.maxY, gap: gap, reserve: reserve,
                                 word: skipped > 0, mayJoin: mayJoin))
            previous = label.last
            offset += label.utf16.count
            tail.removeFirst(label.count)
            skipped = 0
        }
        offset += 1
        return marks
    }
}
