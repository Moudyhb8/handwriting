import Foundation

/// Only explicitly delimited display math is interpreted. Unknown commands
/// stay verbatim so a worksheet cannot silently acquire a different equation.
struct InkFormula {
    struct Piece {
        let line: InkLine
        var position: CGPoint
        var scale: CGFloat
    }

    var pieces: [Piece] = []
    var rules: [[CGPoint]] = []
    var width: CGFloat = 0
    var height: CGFloat = 0

    private enum Atom {
        case plain(String)
        case fraction(String, String)
        case root(String)
        case script(String, Bool)
    }

    static func make(_ source: String, composer: inout InkComposer) throws -> InkFormula? {
        let line = source.trimmingCharacters(in: .whitespaces)
        guard line.hasPrefix("\\["), line.hasSuffix("\\]"), (5...120).contains(line.utf16.count) else { return nil }
        let raw = line.dropFirst(2).dropLast(2).replacingOccurrences(of: " ", with: "")
        if raw.hasPrefix("\\begin") { return try matrix(raw, &composer) }

        // Match the restricted grammar used in the Android reflow renderer.
        var text = raw[...]
        var atoms: [Atom] = []
        func group() -> String? {
            guard text.first == "{" else { return nil }
            text.removeFirst()
            let value = text.prefix(while: { $0.isASCII && ($0.isLetter || $0.isNumber) })
            guard !value.isEmpty else { return nil }
            text.removeFirst(value.count)
            guard text.first == "}" else { return nil }
            text.removeFirst()
            return String(value)
        }
        while !text.isEmpty {
            if !atoms.isEmpty {
                guard let op = text.first, "+-=".contains(op) else { return nil }
                atoms.append(.plain(String(text.removeFirst())))
            }
            if text.hasPrefix("\\frac") {
                text.removeFirst(5)
                guard let a = group(), let b = group() else { return nil }
                atoms.append(.fraction(a, b))
            } else if text.hasPrefix("\\sqrt") {
                text.removeFirst(5)
                guard let radicand = group() else { return nil }
                atoms.append(.root(radicand))
            } else {
                let body = text.prefix(while: { $0.isASCII && ($0.isLetter || $0.isNumber) })
                guard !body.isEmpty else { return nil }
                atoms.append(.plain(String(body)))
                text.removeFirst(body.count)
                if text.first == "^" || text.first == "_" {
                    let raised = text.removeFirst() == "^"
                    guard let script = group() else { return nil }
                    atoms.append(.script(script, raised))
                }
            }
        }
        guard !atoms.isEmpty else { return nil }
        var result = InkFormula()
        let fractions = atoms.contains { if case .fraction = $0 { return true }; return false }
        let axis: CGFloat = fractions ? 125 : 89
        var x: CGFloat = 0
        for atom in atoms {
            switch atom {
            case .plain(let text):
                let line = try typeset(text, &composer)
                result.add(line, x, axis + 44)
                x += line.length + 14
            case .fraction(let top, let bottom):
                let numerator = try typeset(top, &composer), denominator = try typeset(bottom, &composer)
                let span = max(numerator.length, denominator.length) * 0.8 + 22
                result.add(numerator, x + (span - numerator.length * 0.8) / 2, axis - 32, 0.8)
                result.add(denominator, x + (span - denominator.length * 0.8) / 2, axis + 100, 0.8)
                result.rules.append([CGPoint(x: x, y: axis), CGPoint(x: x + span, y: axis)])
                x += span + 14
            case .root(let text):
                let line = try typeset(text, &composer)
                result.rules.append([CGPoint(x: x, y: axis + 8), CGPoint(x: x + 12, y: axis + 3),
                                     CGPoint(x: x + 30, y: axis + 50), CGPoint(x: x + 54, y: axis - 73),
                                     CGPoint(x: x + 72 + line.length, y: axis - 73)])
                result.add(line, x + 64, axis + 44)
                x += line.length + 86
            case .script(let text, let raised):
                let line = try typeset(text, &composer)
                result.add(line, x - 6, axis + (raised ? -17 : 69), 0.62)
                x += line.length * 0.62 + 8
            }
        }
        result.width = x
        result.height = fractions ? 258 : 184
        return result
    }

    private static func matrix(_ input: String, _ composer: inout InkComposer) throws -> InkFormula? {
        guard let kind = ["matrix", "bmatrix", "pmatrix"].first(where: {
            input.hasPrefix("\\begin{\($0)}") && input.hasSuffix("\\end{\($0)}")
        }) else { return nil }
        let body = input.dropFirst(kind.count + 8).dropLast(kind.count + 6)
        let rows = body.components(separatedBy: "\\\\").map { $0.components(separatedBy: "&") }
        let columns = rows.first?.count ?? 0
        guard (1...6).contains(rows.count), (1...6).contains(columns),
              rows.allSatisfy({ row in
                  row.count == columns && row.allSatisfy { cell in
                      cell.range(of: #"^[+-]?(?:[A-Za-z]|[0-9]+(?:[.,][0-9]+)?)$"#,
                                 options: .regularExpression) != nil
                  }
              }) else { return nil }
        var result = InkFormula()
        let cells = try rows.map { row in try row.map { try typeset($0, &composer) } }
        let bracket: CGFloat = kind == "matrix" ? 0 : 44
        var x = bracket
        for col in 0..<columns {
            let width = cells.map { $0[col].length }.max() ?? 0
            for (row, entries) in cells.enumerated() {
                let line = entries[col]
                result.add(line, x + (width - line.length) / 2, CGFloat(row) * 152 + 111)
            }
            x += width + 60
        }
        result.width = x - 60 + bracket
        result.height = CGFloat(rows.count) * 152
        if bracket > 0 {
            for edge in [CGFloat.zero, result.width] {
                let direction: CGFloat = edge == 0 ? 1 : -1
                let h = result.height
                if kind == "bmatrix" {
                    result.rules.append([CGPoint(x: edge + direction * 26, y: 0), CGPoint(x: edge, y: 0),
                                         CGPoint(x: edge, y: h), CGPoint(x: edge + direction * 26, y: h)])
                } else {
                    result.rules.append((0...24).map { i in
                        let t = CGFloat(i) / 24
                        return CGPoint(x: edge + direction * 27 * (1 - sin(t * .pi)), y: t * h)
                    })
                }
            }
        }
        return result
    }

    private static func typeset(_ value: String, _ composer: inout InkComposer) throws -> InkLine {
        let marks = try composer.compose(value, ruled: true)
        return InkLine(marks[...], available: .greatestFiniteMagnitude)
    }

    private mutating func add(_ line: InkLine, _ x: CGFloat, _ y: CGFloat, _ scale: CGFloat = 1) {
        pieces.append(Piece(line: line, position: CGPoint(x: x, y: y), scale: scale))
    }
}
