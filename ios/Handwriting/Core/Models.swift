import Foundation

// Local profile coordinates are hundredths of the capital height. Origin at top left.
struct PenPoint: Codable, Equatable, Sendable {
    var x: CGFloat
    var y: CGFloat
    var pressure: CGFloat = 1
}

struct InkGlyph: Codable, Equatable, Sendable {
    var strokes: [[PenPoint]]
    var width: CGFloat
    var height: CGFloat
    var baseline: CGFloat
    var pen: CGFloat = 8
    var estimated: Bool = false
}

struct InkProfile: Codable, Equatable, Identifiable, Sendable {
    var id = UUID()
    var name: String
    var forms: [String: [InkGlyph]] = [:]
    var slant: CGFloat = 0.08
    var gap: CGFloat = 10
    var space: CGFloat = 52
    var updated = Date()
}

struct PageStyle: Codable, Equatable, Sendable {
    enum Paper: String, Codable, CaseIterable, Sendable { case plain, lined, grid, dots }
    enum Ink: String, Codable, CaseIterable, Sendable { case black, blue, green, red }
    var original = true
    var paper: Paper = .plain
    var ink: Ink = .black
    var scale: CGFloat = 1
    var size: CGFloat = 16
    var margin: CGFloat = 18
    var letterPaper = false
    var pageNumbers = true
    var followRuling = true
    var vary = true
    var movement = true
    var flow = true
    var tilt = false
    var naturalness: CGFloat = 0.8
    var tracking = 0
    var seed: Int64 = 42
}

struct WrittenPDF: Sendable {
    var data: Data
    var text: String
    var pageCount: Int
    var missing: [String]
    var overflow: Bool
    var unchanged: [Int] = []
    var omitted: [Int] = []
    var needsLetters = false
    var coverage = WritingCoverage()
}

enum StudioError: LocalizedError {
    case message(String)
    var errorDescription: String? {
        switch self { case .message(let value): return value }
    }
}

func tr(_ de: String, _ en: String) -> String {
    let choice = UserDefaults.standard.string(forKey: "appLanguage") ?? ""
    let language = choice.isEmpty ? Locale.preferredLanguages.first ?? "en" : choice
    return language.lowercased().hasPrefix("de") ? de : en
}

struct WritingCoverage: Sendable {
    var own = 0
    var total = 0
    var estimates = Set<String>()

    mutating func record(_ label: String, sample: InkGlyph?) {
        total += label.count
        if let sample {
            if sample.estimated { estimates.insert(label) }
            else { own += label.count }
        }
    }

    // Mirror Coverage.kt. A standalone variable or function in a formula
    // is different from prose, which requires a profile with letters.
    static func requiresLetters(_ text: String) -> Bool {
        let command = #"\\(?:frac|sqrt)\b"#
        let function = #"(?<!\p{L})\\?(?:arcsin|arccos|arctan|sin|cos|tan|cot|sinh|cosh|tanh|log|ln|exp|lim|max|min|sqrt|abs)(?!\p{L})(?=\s*(?:[(\[{_^]|\d|\p{L}(?!\p{L})))"#
        return text.split(whereSeparator: \.isNewline).contains { raw in
            guard raw.contains(where: \.isLetter) else { return false }
            let line = String(raw).replacingOccurrences(of: command, with: "√", options: .regularExpression)
                .replacingOccurrences(of: function, with: "√", options: .regularExpression)
            if line.range(of: #"\p{L}{2,}"#, options: .regularExpression) != nil { return true }
            return line.contains(where: \.isLetter) && !line.contains { $0.isNumber || "+-=×÷/√²³±·<>≤≥≠≈∞∑∫^%".contains($0) }
        }
    }
}
