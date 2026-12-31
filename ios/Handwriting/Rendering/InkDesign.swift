import Foundation

/// Design units measure the capital height in hundredths. The baseline belongs
/// to the body of a letter even if a dot or a tail changes its bounding box.
struct InkMetrics {
    let height: CGFloat
    let baseline: CGFloat

    init(_ ch: Character) {
        switch ch {
        case "g", "p", "q", "y": (height, baseline) = (102, 74)
        case "j": (height, baseline) = (128, 100)
        case "t": (height, baseline) = (89, 89)
        case "ä", "ö", "ü": (height, baseline) = (103, 103)
        case "Ä", "Ö", "Ü": (height, baseline) = (124, 124)
        case ".": (height, baseline) = (16, 16)
        case ",": (height, baseline) = (25, 13)
        case ":": (height, baseline) = (64, 68)
        case ";": (height, baseline) = (80, 68)
        case "„": (height, baseline) = (25, 16)
        case "'", "’", "“", "”", "\"": (height, baseline) = (25, 99)
        default:
            height = "acemnorsuvwxz".contains(ch) ? 74 : 100
            baseline = height
        }
    }

    static func opticalWidth(_ ch: Character, _ width: CGFloat) -> CGFloat {
        let limits: ClosedRange<CGFloat>
        switch ch {
        case "i", "l", "I": limits = 11...31
        case "j", "t", "f", "r": limits = 22...51
        case "m": limits = 66...98
        case "w": limits = 60...91
        case "M", "W": limits = 74...112
        case ".", ",", ":", ";": limits = 10...23
        case "„", "“", "”", "\"": limits = 22...42
        case "1": limits = 22...46
        case "0"..."9": limits = 43...69
        case "A"..."Z", "Ä", "Ö", "Ü": limits = 44...81
        case "a"..."z", "ä", "ö", "ü", "ß": limits = 36...67
        case "+", "-", "=", "×", "÷", "±": limits = 36...62
        case "√": limits = 48...78
        case "(", ")", "[", "]", "{", "}": limits = 18...38
        case "/": limits = 28...52
        default: return width
        }
        return min(limits.upperBound, max(limits.lowerBound, width))
    }

    // Only the drawn stroke becomes finer. Keeping the original pen for
    // measurements preserves word spacing, table alignment and page breaks.
    static func finePenWidth(_ pen: CGFloat) -> CGFloat {
        pen <= 4 ? pen : min(6.4, 4 + 0.32 * (pen - 4))
    }
}

private typealias Strokes = [[PenPoint]]

/// Immutable during layout. Build once per render so individual profiles and
/// parallel preview jobs never share an estimate or a variant choice.
struct InkDesign {
    let variants: [String: [InkGlyph]]
    let joins: [Character: [String]]
    let gap: CGFloat
    let space: CGFloat

    init(_ profile: InkProfile) throws {
        guard let url = Bundle.main.url(forResource: "HandTraces", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let paths = try? JSONDecoder().decode([String: [String]].self, from: data),
              paths["a"] != nil else {
            throw StudioError.message(tr("Die Schriftvorlage fehlt.", "The handwriting template is missing."))
        }
        let samples = profile.forms.mapValues { $0.filter(Self.usable) }.filter { !$0.value.isEmpty }
        let pens = samples.values.flatMap { $0.map(\.pen) }.filter { (1.2...13).contains($0) }.sorted()
        let pen = pens.isEmpty ? 8 : min(11, max(2.4, pens[pens.count / 2]))
        let widths = "acenosuvxz".flatMap { ch in
            (samples[String(ch)] ?? []).map { $0.width / 50 }
        }.sorted()
        let ratio = widths.isEmpty ? 1 : min(1.3, max(0.73, widths[widths.count / 2]))
        let slant = abs(profile.slant) > 0.02 ? min(0.36, max(-0.28, profile.slant)) : 0.08
        gap = min(14, max(5, profile.gap))
        space = min(120, max(36, profile.space))
        var all = samples
        for (label, lines) in paths where all[label] == nil {
            guard let ch = label.first else { continue }
            if let matched = Self.relative(ch, samples) {
                all[label] = matched
            } else if let glyph = Self.trace(ch, lines, pen, ratio, slant) {
                all[label] = [glyph]
            }
        }
        // The homework solver also emits implications, chemical indices and
        // exponents. Derive indices from the same numeral as the main text.
        let symbols = [
            "⇒": ["4,43 51,43", "4,61 51,61", "38,24 67,52 38,80"],
            "→": ["4,52 62,52", "39,29 64,52 39,75"],
            "←": ["6,52 63,52", "30,29 4,52 30,75"],
            "_": ["4,106 56,106"], "\\": ["4,4 52,100"],
            "…": ["6,92 7,94", "29,92 30,94", "52,92 53,94"],
            "•": ["12,44 18,50 12,56 6,50 12,44 12,53"]
        ]
        for (label, lines) in symbols where all[label] == nil {
            if let ch = label.first, let glyph = Self.trace(ch, lines, pen, ratio, slant) { all[label] = [glyph] }
        }
        for (series, shift) in [("₀₁₂₃₄₅₆₇₈₉", CGFloat(22)), ("⁰¹²³⁴⁵⁶⁷⁸⁹", CGFloat(-43))] {
            for (index, ch) in series.enumerated() where all[String(ch)] == nil {
                all[String(ch)] = all[String(index)]?.map { digit in
                    var g = digit
                    g.width *= 0.6
                    g.height *= 0.6
                    g.baseline = digit.baseline * 0.6 - shift
                    g.pen *= 0.82
                    g.strokes = digit.strokes.map { stroke in stroke.map {
                        PenPoint(x: $0.x * 0.6, y: $0.y * 0.6, pressure: $0.pressure)
                    }}
                    g.estimated = true
                    return g
                }
            }
        }
        // Equivalent PDF encodings share the same handwriting.
        let aliases = ["−":"-", "–":"-", "—":"-", "‐":"-", "‑":"-", "Δ":"∆", "⋅":"·", "∙":"·", "∕":"/"]
        for (label, other) in aliases where all[label] == nil { all[label] = all[other] }
        variants = all
        var groups: [Character: [String]] = [:]
        for label in samples.keys.sorted(by: { $0.count > $1.count }) where (2...40).contains(label.count) {
            if let first = label.first { groups[first, default: []].append(label) }
        }
        joins = groups
    }

    private static func usable(_ glyph: InkGlyph) -> Bool {
        guard (0.1...5000).contains(glyph.width), (0.1...500).contains(glyph.height),
              (-250...500).contains(glyph.baseline), (0.1...100).contains(glyph.pen),
              !glyph.strokes.isEmpty, glyph.strokes.count <= 256 else { return false }
        return glyph.strokes.allSatisfy { stroke in
            !stroke.isEmpty && stroke.count <= 8192 && stroke.allSatisfy {
                abs($0.x) < 10_000 && abs($0.y) < 1000 && $0.pressure.isFinite
            }
        }
    }

    private static func relative(_ ch: Character, _ samples: [String: [InkGlyph]]) -> [InkGlyph]? {
        let umlauts: [Character: String] = ["ä":"a", "ö":"o", "ü":"u", "Ä":"A", "Ö":"O", "Ü":"U"]
        let metric = InkMetrics(ch)
        if let base = umlauts[ch], let forms = samples[base] {
            return forms.map { glyph in
                var g = glyph
                let lift = metric.baseline - g.baseline
                g.strokes = g.strokes.map { stroke in stroke.map {
                    PenPoint(x: $0.x, y: $0.y + lift, pressure: $0.pressure)
                }}
                g.strokes += dots(ch, width: g.width, samples: samples)
                g.height = metric.height
                g.baseline = metric.baseline
                g.estimated = true
                return g
            }
        }
        if ch == "=" || ch == "+", let bars = samples["-"] {
            return bars.map { bar in
                let center = bar.height / 2
                let width = max(36, min(62, bar.width))
                let lifted = bar.strokes.map { stroke in stroke.map {
                    PenPoint(x: $0.x * width / bar.width, y: $0.y - center + (ch == "=" ? 43 : 52),
                             pressure: $0.pressure)
                }}
                let second: Strokes
                if ch == "=" {
                    second = lifted.map { stroke in stroke.map {
                        PenPoint(x: $0.x, y: $0.y + 18, pressure: $0.pressure)
                    }}
                } else {
                    second = [[PenPoint(x: width / 2 + 1, y: 28), PenPoint(x: width / 2 - 1, y: 76)]]
                }
                return InkGlyph(strokes: lifted + second, width: width, height: 100,
                                baseline: 100, pen: bar.pen, estimated: true)
            }
        }
        let similar: [Character: String] = [
            "0":"Oo", "O":"0o", "o":"0O", "1":"lI|", "l":"1I", "I":"1l",
            "x":"×X", "X":"×x", "×":"xX", "-":"–—", "“":"\"", "”":"\"", "\"":"“",
            "'":"’", "’":"'", "(" :")", ")":"(", "[":"]", "]":"[", "{":"}", "}":"{"
        ]
        for donor in similar[ch] ?? "" {
            guard let forms = samples[String(donor)] else { continue }
            return forms.map { original in
                var g = original
                let scale = metric.height / g.height
                let width = InkMetrics.opticalWidth(ch, max(8, g.width * scale))
                let mirror = "()[]{}".contains(ch)
                g.strokes = g.strokes.map { stroke in stroke.map { point in
                    let x = point.x * width / g.width
                    return PenPoint(x: mirror ? width - x : x, y: point.y * scale, pressure: point.pressure)
                }}
                g.width = width
                g.height = metric.height
                g.baseline = metric.baseline
                g.estimated = true
                return g
            }
        }
        return nil
    }

    /// Reuse detached taps when another taught umlaut or i contains them.
    /// They sit above the stem and never participate in sizing the base.
    private static func dots(_ ch: Character, width: CGFloat, samples: [String: [InkGlyph]]) -> Strokes {
        let centers = [width * 0.32, width * 0.71]
        for label in ch.isUppercase ? "ÄÖÜi" : "äöüi" {
            guard let donor = samples[String(label)]?.first(where: { !$0.estimated }) else { continue }
            let detached = donor.strokes.filter { stroke in
                stroke.allSatisfy { $0.y < donor.height * 0.24 }
            }
            guard detached.count == (label == "i" ? 1 : 2) else { continue }
            let sorted = detached.sorted { $0[0].x < $1[0].x }
            return centers.enumerated().map { index, center in
                let stroke = sorted[min(index, sorted.count - 1)]
                let xs = stroke.map(\.x), ys = stroke.map(\.y)
                let left = xs.min() ?? 0, right = xs.max() ?? 0
                let top = ys.min() ?? 0, bottom = ys.max() ?? 0
                let scale = min(1, 10 / max(1, max(right - left, bottom - top)))
                return stroke.map {
                    PenPoint(x: center + ($0.x - (right + left) / 2) * scale,
                             y: 4 + ($0.y - top) * scale, pressure: $0.pressure)
                }
            }
        }
        return centers.map { x in [PenPoint(x: x, y: 4), PenPoint(x: x + 1, y: 6)] }
    }

    private static func trace(_ ch: Character, _ lines: [String], _ pen: CGFloat,
                              _ ratio: CGFloat, _ slant: CGFloat) -> InkGlyph? {
        let metrics = InkMetrics(ch)
        let offset = ".,:;'’“”\"„²³".contains(ch) ? metrics.baseline - 100 : 0
        var strokes: Strokes = []
        for line in lines {
            let points = line.split(separator: " ").compactMap { pair -> PenPoint? in
                let xy = pair.split(separator: ",")
                guard xy.count == 2, let x = Double(xy[0]), let y = Double(xy[1]) else { return nil }
                return PenPoint(x: CGFloat(x), y: CGFloat(y) + offset)
            }
            if !points.isEmpty { strokes.append(smooth(points)) }
        }
        guard !strokes.isEmpty else { return nil }
        if ch.isLetter && (ch.isASCII || "äöüÄÖÜß".contains(ch)) {
            fitBody(ch, &strokes, metrics)
        }
        let stretch: CGFloat
        switch ch {
        case "a"..."z", "ä", "ö", "ü", "ß": stretch = ratio * 1.21
        case "A"..."Z", "Ä", "Ö", "Ü": stretch = ratio * 1.12
        default: stretch = ratio
        }
        var left = CGFloat.infinity, right = -CGFloat.infinity
        for i in strokes.indices {
            for j in strokes[i].indices {
                let p = strokes[i][j]
                let x = p.x * stretch + slant * (metrics.baseline - p.y)
                left = min(left, x)
                right = max(right, x)
                strokes[i][j].x = x
            }
        }
        let width = max(4, right - left)
        let target = InkMetrics.opticalWidth(ch, width)
        for i in strokes.indices {
            for j in strokes[i].indices {
                strokes[i][j].x = (strokes[i][j].x - left) * target / width
            }
        }
        return InkGlyph(strokes: strokes, width: target, height: metrics.height,
                        baseline: metrics.baseline, pen: pen, estimated: true)
    }

    private static func fitBody(_ ch: Character, _ strokes: inout Strokes, _ m: InkMetrics) {
        let marks = "äöüÄÖÜ".contains(ch) ? 2 : ("ij".contains(ch) ? 1 : 0)
        let body = strokes.dropLast(marks)
        let ys = body.flatMap { $0.map(\.y) }
        guard let low = ys.min(), let high = ys.max() else { return }
        let base = m.baseline - 4
        let top = ch.isUppercase ? m.baseline - 96 : ("bdfhkltß".contains(ch) ? 4 : m.baseline - 70)
        let foot: CGFloat
        switch ch {
        case "p", "q": foot = body.last?.map(\.y).max() ?? high
        case "g", "y": foot = body.first?.map(\.y).max() ?? high
        case "j": foot = 74
        default: foot = high
        }
        for i in strokes.indices {
            let firstY = strokes[i][0].y
            for j in strokes[i].indices {
                let y = strokes[i][j].y
                if i >= body.count {
                    strokes[i][j].y = 4 + y - firstY
                } else if y <= foot {
                    strokes[i][j].y = top + (y - low) * (base - top) / max(1, foot - low)
                } else {
                    strokes[i][j].y = base + (y - foot) * (m.height - m.baseline) / max(1, high - foot)
                }
            }
        }
    }

    private static func smooth(_ input: [PenPoint]) -> [PenPoint] {
        guard input.count >= 3, let first = input.first, let last = input.last else { return input }
        var points = input
        for _ in 0..<2 {
            var next = [first]
            for (p, q) in zip(points, points.dropFirst()) {
                next.append(PenPoint(x: p.x * 0.75 + q.x * 0.25, y: p.y * 0.75 + q.y * 0.25))
                next.append(PenPoint(x: p.x * 0.25 + q.x * 0.75, y: p.y * 0.25 + q.y * 0.75))
            }
            next.append(last)
            points = next
        }
        return points
    }
}
