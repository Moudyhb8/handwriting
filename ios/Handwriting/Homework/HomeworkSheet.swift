import Foundation

struct HomeworkPageText: Sendable {
    let number: Int
    var embedded = ""
    var scan = ""
}

struct HomeworkItem: Identifiable, Sendable {
    let id = UUID() // The same task number may recur on a different page.
    let number: String
    let page: Int
    var question: String
    var solution: HomeworkSolution?
    var scanned: Bool
    var conflict: String?
}

struct HomeworkSheet: Sendable {
    enum Failure: Error { case tooLarge }

    let solver: HomeworkSolver
    var items: [HomeworkItem]

    init(pages: [HomeworkPageText], english: Bool) throws {
        guard (1...50).contains(pages.count),
              pages.reduce(0, { $0 + $1.embedded.utf16.count + $1.scan.utf16.count }) <= 100_000 else {
            throw Failure.tooLarge
        }
        let solver = HomeworkSolver(english: Self.detectLanguage(pages, fallback: english))
        self.solver = solver
        var output: [HomeworkItem] = []
        for page in pages {
            let rows = try Self.merge(page)
            guard output.count + rows.count <= 180 else { throw Failure.tooLarge }
            for var row in rows {
                if row.conflict == nil { row.solution = solver.solve(row.question) }
                output.append(row)
            }
        }
        items = output
    }

    var solved: Int { items.filter { $0.solution != nil }.count }

    /// The output contains only locally computed steps, restricted labels and
    /// status lines. Unrecognized document commands never reach the renderer.
    func output(withSteps: Bool) -> String {
        var lines = [solver.say("Lösungen", "Solutions")]
        var current = 0
        for item in items {
            if current != item.page && (items.last?.page ?? 1) > 1 {
                lines.append(solver.say("Seite ", "Page ") + "\(item.page)")
            }
            current = item.page
            let label = item.number.isEmpty ? "" : item.number + ".  "
            guard let solution = item.solution else {
                lines.append(label + solver.say("Original prüfen auf Seite ", "Check original on page ") + "\(item.page)")
                continue
            }
            if !solution.table.isEmpty {
                lines.append(label + (solution.steps.first ?? ""))
                lines += solution.table.map { $0.joined(separator: "\t") }
                continue
            }
            guard withSteps, let first = solution.steps.first else {
                lines.append(label + solution.answer)
                continue
            }
            if let formula = solution.formula {
                lines.append(label + first)
                lines += solution.steps.dropFirst().map { "     " + $0 }
                lines.append("\\[" + formula + "\\]")
            } else if solution.steps.count == 1 && !first.contains("=") && !first.hasPrefix("√") {
                lines.append(label + first + " = " + solution.answer)
            } else {
                lines.append(label + first)
                lines += solution.steps.dropFirst().map { "     " + $0 }
                lines.append("     " + solver.say("Ergebnis  ", "Result  ") + solution.answer)
            }
        }
        return lines.joined(separator: "\n")
    }

    @discardableResult
    mutating func correct(id: UUID, question: String) -> Bool {
        guard let i = items.firstIndex(where: { $0.id == id }),
              question.rangeOfCharacter(from: .controlCharacters.union(.newlines)) == nil,
              let solution = solver.solve(question) else { return false }
        items[i].question = question.trimmingCharacters(in: .whitespaces)
        items[i].solution = solution
        items[i].conflict = nil
        items[i].scanned = false
        return true
    }

    private static let german = Set("übungsblatt arbeitsblatt übungen rechnen aufgabe aufgaben hausaufgaben mathe berechne bestimme ermittle rechne löse zeichne beschreibe addiere multipliziere vergleiche begründe erkläre wie viel viele was wer welche ist sind für der die das den und eine ein jeweils insgesamt zusammen preis gesamtpreis einzelpreis kosten kostet teuer strecke geschwindigkeit fährt stunden gleichung tabelle gleichungssystem mittelwert durchschnitt werte wurzel brüche abbildung ergebnis lösung zahlen".split(separator: " "))
    private static let english = Set("worksheet sheet practice exercise exercises task tasks question questions homework math maths calculate evaluate solve find complete determine identify adjective german describe draw subtract add multiply divide compute compare explain write how much many what which who are is does they the and for each together altogether unit price total cost costs speed distance travel travels hours hour equation table square root fraction average mean diagram figure result answer solution example number numbers".split(separator: " "))

    private static func detectLanguage(_ pages: [HomeworkPageText], fallback: Bool) -> Bool {
        var de = 0, en = 0
        for page in pages {
            for source in [page.embedded, page.scan] {
                let previous = de + en
                for word in source.lowercased().split(whereSeparator: { !$0.isLetter }) {
                    if german.contains(word) { de += 1 }
                    if english.contains(word) { en += 1 }
                }
                if previous != de + en { break }
            }
        }
        if en * 2 > de * 3 { return true }
        if de * 2 > en * 3 { return false }
        return fallback
    }

    private static func split(_ text: String, page: Int, scanned: Bool) throws -> [HomeworkItem] {
        let pattern = #"(?i)(?:(?:aufgabe|exercise|task)\s+([0-9]{1,4})([a-z]?)[.:)]?|\(?([0-9]{1,4})([a-z]?)(?:\)|:(?![0-9])|\.(?![0-9]))|\(?([a-z])\))\s*(.*)"#
        let lines = text.hwReplace(#"\s+(?=[a-z]\)\s)"#, "\n")
            .split(whereSeparator: \.isNewline).map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
        let numbered = lines.contains { $0.hwMatch(pattern) != nil }
        var rows: [HomeworkItem] = [], parent = "", number = "", parts: [String] = []
        func commit() throws {
            guard rows.count < 180 else { throw Failure.tooLarge }
            rows.append(HomeworkItem(number: number, page: page, question: parts.joined(separator: " "), scanned: scanned))
            parts.removeAll()
        }
        for line in lines {
            guard let g = line.hwMatch(pattern) else {
                if !numbered || !number.isEmpty { parts.append(line) }
                if !numbered { try commit() }
                continue
            }
            if !g[5].isEmpty && number == parent &&
                parts.joined(separator: " ").hwMatch(#"(?i)(?:(?:berechne|rechne|löse|calculate|solve|evaluate)\s*:?)?"#) != nil {
                parts.removeAll()
            } else if !number.isEmpty { try commit() }
            if g[5].isEmpty { parent = g[1] + g[3] }
            number = parent + g[2] + g[4] + g[5]
            if !g[6].isEmpty { parts.append(g[6]) }
        }
        if !number.isEmpty { try commit() }
        return rows
    }

    private static func evidence(_ text: String) -> String {
        text.hwNormalized.lowercased().replacingOccurrences(of: " ", with: "")
            .replacingOccurrences(of: "euro", with: "€").hwReplace(#"[?=]$"#, "")
    }

    /// Match the nth occurrence of each label against the visual reading.
    /// If signs or digits differ, the user must choose/correct the source.
    private static func merge(_ page: HomeworkPageText) throws -> [HomeworkItem] {
        var rows = try split(page.embedded, page: page.number, scanned: false)
        let scan = try split(page.scan, page: page.number, scanned: true)
        if rows.isEmpty {
            return scan.isEmpty ? [HomeworkItem(number: "", page: page.number, question: "", scanned: true)] : scan
        }
        let ids = Set(rows.map(\.number))
        var seen: [String: Int] = [:]
        for (i, visual) in scan.enumerated() {
            let number = visual.number
            if !ids.contains(number), !number.isEmpty {
                let next = scan.dropFirst(i + 1).first { ids.contains($0.number) }
                let index = rows.firstIndex { $0.number == next?.number } ?? rows.count
                rows.insert(visual, at: index)
            } else {
                let occurrence = seen[number, default: 0]
                seen[number] = occurrence + 1
                let matches = rows.indices.filter { rows[$0].number == number }
                if occurrence < matches.count, evidence(rows[matches[occurrence]].question) != evidence(visual.question) {
                    rows[matches[occurrence]].conflict = visual.question
                }
            }
        }
        return rows
    }
}
