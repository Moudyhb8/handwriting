import Foundation

// Only an expressly chosen PDF action may continue after a handwriting setup.
// The presenting sheet owns the action and its staged files until it closes.
enum WritingTask: Equatable {
    case convert(URL?)
    case solve([URL])
}

// Preserve the character order and slot IDs shared by both mobile clients.
enum ProfileAlphabet {
    static let lower = "abcdefghijklmnopqrstuvwxyzäöüß"
    static let upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ"
    static let digits = "0123456789"
    static let operators = "()[]+-=×÷/√²³π±·"
    static let more = "{}<>≤≥≠≈∞∑∫∆^∂θ°αβγ"
    static let math = digits + operators + more + "%"
    static let punctuation = ".,:;!?"
    static let other = "–—'’„“”\"%&@#€$"
    static let sheets = [lower + "ss" + digits + punctuation + operators, upper + other + more, math]
    static let all = sheets.joined()
    static let frequent = "enisratdhulcgmobfkwzpvjyxqäöüß" + digits + punctuation + upper

    static func valid(_ label: String) -> Bool {
        if label.count == 1, let ch = label.first, all.contains(ch) { return true }
        return (1...24).contains(label.count) && label.unicodeScalars.allSatisfy {
            (65...0x24f).contains($0.value) && CharacterSet.letters.contains($0)
        }
    }

    static func missing(real: Set<Character>, mathOnly: Bool, preferred: [String] = []) -> [Character] {
        let ops = operators + more + "%"
        let needed = max(0, 2 - real.intersection(ops).count)
        let first = ("+-=×÷√/" + ops).filter { !real.contains($0) }.prefix(needed)
        let priority = preferred.joined() + (mathOnly ? String(first) + math : frequent + all)
        let allowed = mathOnly ? math : all
        var seen = real
        return Array(priority.filter { allowed.contains($0) && seen.insert($0).inserted }.prefix(24))
    }
}

extension InkProfile {
    func resume(_ task: WritingTask?) -> WritingTask? {
        ready ? task : nil
    }

    var realCharacters: Set<Character> {
        Set(forms.compactMap { key, variants in
            guard key.count == 1, variants.contains(where: { !$0.estimated }) else { return nil }
            return key.first
        })
    }

    var letterCount: Int { realCharacters.intersection(ProfileAlphabet.lower + ProfileAlphabet.upper).count }
    var textReady: Bool { letterCount >= 8 }
    var mathReady: Bool {
        let symbols = realCharacters.intersection(ProfileAlphabet.math)
        return symbols.count >= 8 && symbols.subtracting(ProfileAlphabet.digits).count >= 2
    }
    var ready: Bool { textReady || mathReady }

    // A real example replaces an approximation. An import can never overwrite a real example.
    @discardableResult
    mutating func addForm(_ glyph: InkGlyph, for label: String) -> Bool {
        guard ProfileAlphabet.valid(label) else { return false }
        var variants = forms[label] ?? []
        if glyph.estimated {
            guard label.count == 1 && variants.isEmpty else { return false }
        } else {
            variants.removeAll(where: \.estimated)
        }
        guard variants.count < 5, !variants.contains(where: { $0.strokes == glyph.strokes }),
              label.count == 1 || !variants.isEmpty || forms.keys.filter({ $0.count > 1 }).count < 300
        else { return false }
        variants.append(glyph)
        forms[label] = variants
        return true
    }

    mutating func mergeExamples(from incoming: InkProfile) -> Int {
        var count = 0
        for key in incoming.forms.keys.sorted() {
            for glyph in incoming.forms[key] ?? [] {
                if addForm(glyph, for: key) { count += 1 }
            }
        }
        return count
    }
}

// Decode only portable stroke triples. File paths and profile identifiers stay local.
enum TraceReader {
    private struct Trace: Decodable {
        let format, name: String
        let pen, slant, gap, space: CGFloat
        let forms: [Form]
    }

    private struct Form: Decodable {
        let label, word: String
        let index, sample: Int
        let estimated: Bool
        let baseline: CGFloat
        let strokes: [[CGFloat]]
    }

    static func decode(_ data: Data) throws -> InkProfile {
        let invalid = StudioError.message(tr(
            "Ungültiges Schriftprofil. Wähle eine JSON-Datei im Format handwriting/1.",
            "Invalid writing profile. Choose a handwriting/1 JSON file."
        ))
        guard data.count <= 1_048_576,
              let file = try? JSONDecoder().decode(Trace.self, from: data),
              file.format == "handwriting/1", (1...512).contains(file.forms.count),
              !file.name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              file.name.utf16.count <= 60, file.name.rangeOfCharacter(from: .controlCharacters) == nil,
              (4...13).contains(file.pen), (-35...35).contains(file.slant),
              (3...16).contains(file.gap), (25...80).contains(file.space)
        else { throw invalid }
        var profile = InkProfile(name: file.name, slant: tan(file.slant * .pi / 180), gap: file.gap, space: file.space)
        var budget = 30_000
        for form in file.forms {
            let label = form.label
            guard ProfileAlphabet.valid(label), form.word.utf16.count <= 64,
                  (0..<form.word.utf16.count).contains(form.index),
                  form.word.utf16.dropFirst(form.index).starts(with: label.utf16),
                  (-30...150).contains(form.baseline), form.sample >= (form.estimated ? 0 : 1),
                  (1...32).contains(form.strokes.count), form.strokes.contains(where: { $0.count >= 6 }),
                  profile.forms[label]?.first?.estimated != true,
                  !form.estimated || (label.count == 1 && profile.forms[label] == nil),
                  (profile.forms[label]?.count ?? 0) < 5
            else { throw invalid }

            var strokes = [[PenPoint]]()
            var minX: CGFloat = 2400, minY: CGFloat = 180, maxX: CGFloat = -20, maxY: CGFloat = -60
            for values in form.strokes {
                budget -= values.count / 3
                guard budget >= 0, (3...1800).contains(values.count), values.count % 3 == 0 else { throw invalid }
                var path = [PenPoint]()
                for i in stride(from: 0, to: values.count, by: 3) {
                    let x = values[i], y = values[i + 1], pressure = values[i + 2]
                    guard (-20...2400).contains(x), (-60...180).contains(y), (0.6...1.4).contains(pressure)
                    else { throw invalid }
                    minX = min(x, minX)
                    minY = min(y, minY)
                    maxX = max(x, maxX)
                    maxY = max(y, maxY)
                    path.append(PenPoint(x: x, y: y, pressure: pressure))
                }
                strokes.append(path)
            }
            guard (0...CGFloat(135 * label.count)).contains(maxX - minX), (1...165).contains(maxY - minY)
            else { throw invalid }
            let paths = strokes.map { stroke in
                stroke.map { PenPoint(x: $0.x - minX, y: $0.y - minY, pressure: $0.pressure) }
            }
            let glyph = InkGlyph(strokes: paths, width: max(0.5, maxX - minX), height: maxY - minY,
                                 baseline: form.baseline - minY, pen: file.pen, estimated: form.estimated)
            profile.addForm(glyph, for: label)
        }
        guard !profile.realCharacters.isEmpty else { throw invalid }
        return profile
    }
}
