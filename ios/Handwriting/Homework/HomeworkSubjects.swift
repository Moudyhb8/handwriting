import Foundation

extension HomeworkSolver {
    /// Each grammar includes the units and consumes the entire exercise.
    /// No arbitrary pseudocode, diagram or incomplete vector is interpreted.
    func subject(_ question: String) -> Result? {
        let q = question.hasSuffix(".") ? String(question.dropLast()) : question
        if let result = reading(q) { return result }
        let integer = #"(-?[0-9]{1,4})"#
        let positive = #"([1-9][0-9]{0,3})"#
        let operation = "(?i)(?:berechne|bestimme|find|calculate|compute|determine) "
        let pair = #"\(\#(integer), *\#(integer)\)"#
        let row = #"\[\#(integer), *\#(integer)\]"#

        if let g = q.hwMatch(operation + #"(?:das bestimmte integral von|the definite integral of) \#(integer)x *([+-]) *([0-9]{1,4}) (?:auf|on) \[\#(integer), *\#(integer)\]"#) {
            let a = Int(g[1])!, b = Int(g[2] + g[3])!, lo = Int(g[4])!, hi = Int(g[5])!
            guard hi >= lo else { return nil }
            func twicePrimitive(_ x: Int) -> Int { a * x * x + 2 * b * x }
            let upper = twicePrimitive(hi), lower = twicePrimitive(lo)
            guard upper - lower == (hi - lo) * (a * lo + b + a * hi + b) else { return nil }
            func term(_ n: Int, _ d: Int, _ power: String) -> String {
                if n == 0 { return "" }
                if abs(n) == d { return power }
                return (n % d == 0 ? "\(abs(n) / d)" : "(\(ratio(abs(n), d)))") + power
            }
            var primitive = (a < 0 ? "-" : "") + term(a, 2, "x²")
            if b != 0 {
                primitive += a == 0 ? (b < 0 ? "-" : "") : (b < 0 ? " - " : " + ")
                primitive += term(b, 1, "x")
            }
            let difference = ratio(upper, 2) + (lower < 0 ? " + " : " - ") + ratio(abs(lower), 2)
            return Result(ratio(upper - lower, 2), [
                "F(x) = " + (primitive.isEmpty ? "0" : primitive), "F(\(hi)) - F(\(lo)) = \(difference)"
            ])
        }
        if let g = q.hwMatch(operation + #"(?:die steigung von|the slope of|die ableitung von|the derivative of) f\(x\) *= *\#(integer)x\^2 *([+-]) *([0-9]{1,4})x (?:bei|at) x *= *\#(integer)"#) {
            let a = Int(g[1])!, b = Int(g[2] + g[3])!, x = Int(g[4])!
            let value = 2 * a * x + b
            func f(_ t: Int) -> Int { a * t * t + b * t }
            guard f(x + 1) - f(x - 1) == 2 * value else { return nil }
            return Result("\(value)", ["f'(x) = \(2 * a)x\(signed(b))", "f'(\(x)) = \(2 * a) · \(factor(x))\(signed(b))"])
        }
        func product(_ a: Int, _ b: Int, _ x: Int, _ y: Int) -> (Int, String)? {
            let result = a * x + b * y
            func norm(_ u: Int, _ v: Int) -> Int { u * u + v * v }
            guard 2 * result == norm(a + x, b + y) - norm(a, b) - norm(x, y) else { return nil }
            return (result, "\(a) · \(factor(x)) + \(factor(b)) · \(factor(y))")
        }
        if let g = q.hwMatch(operation + #"(?:das skalarprodukt von|the dot product of) \#(pair) (?:und|and) \#(pair)"#),
           let (n, line) = product(Int(g[1])!, Int(g[2])!, Int(g[3])!, Int(g[4])!) {
            return Result("\(n)", [line])
        }
        if let g = q.hwMatch(#"(?i)(?:multipliziere die matrix|multiply the matrix) \[\#(row), *\#(row)\] (?:mit dem spaltenvektor|by the column vector) \#(pair)"#) {
            let x = Int(g[5])!, y = Int(g[6])!
            guard let (u, a) = product(Int(g[1])!, Int(g[2])!, x, y),
                  let (v, b) = product(Int(g[3])!, Int(g[4])!, x, y) else { return nil }
            return Result("(\(u), \(v))", ["\(a) = \(u)", "\(b) = \(v)"],
                          formula: "\\begin{pmatrix}\(u)\\\\\(v)\\end{pmatrix}")
        }
        if let g = q.hwMatch(operation + #"(?:den mittelpunkt der strecke von|the midpoint of the segment from) a *\#(pair) (?:nach|to) b *\#(pair)"#) {
            let a = Int(g[1])!, b = Int(g[2])!, x = Int(g[3])!, y = Int(g[4])!
            return Result("(\(ratio(a + x, 2)), \(ratio(b + y, 2)))", ["x = (\(a)\(signed(x))) / 2", "y = (\(b)\(signed(y))) / 2"])
        }
        let redDE = #"(?:die chance|die wahrscheinlichkeit) auf rot bei einem gleichwahrscheinlichen zug aus \#(positive) roten und \#(positive) blauen kugeln"#
        let redEN = #"the probability of drawing red once from \#(positive) red and \#(positive) blue balls with equal chances per ball"#
        if let g = q.hwMatch(operation + redDE) ?? q.hwMatch(operation + redEN) {
            let red = Int(g[1])!, blue = Int(g[2])!
            return Result(ratio(red, red + blue), [say("Insgesamt ", "Total ") + "\(red) + \(blue) = \(red + blue)", "P = \(red)/\(red + blue)"])
        }
        if let g = q.hwMatch(operation + #"(?:die fläche eines rechtecks mit den seiten|the area of a rectangle measuring) \#(positive) (mm|cm|m|km) (?:und|by) \#(positive) (mm|cm|m|km)"#) {
            guard g[2] == g[4], g[2] == g[2].lowercased() else { return nil }
            return Result("\(Int(g[1])! * Int(g[3])!) \(g[2])²", ["A = a · b", "A = \(g[1]) \(g[2]) · \(g[3]) \(g[4])"])
        }
        if let g = q.hwMatch(operation + #"(?:die mittlere geschwindigkeit in m/s für|the average speed in m/s for) \#(positive) m in \#(positive) s"#) {
            guard q.contains(" m/s "), q.contains(" m in "), q.hasSuffix(" s") else { return nil }
            return Result(ratio(Int(g[1])!, Int(g[2])!) + " m/s", ["v = s/t", "v = \(g[1]) m / \(g[2]) s"])
        }
        if let g = q.hwMatch(operation + #"(?:die reine pixelmenge in byte für ein bild mit|the raw byte count for an image with) \#(positive) *\* *\#(positive) (?:pixeln und|pixels and) ([1-9]) (?:byte pro pixel ohne zusatzdaten|bytes per pixel without metadata)"#) {
            let pixels = Int(g[1])! * Int(g[2])!, size = Int(g[3])!
            return Result("\(pixels * size) " + say("Byte", "bytes"), ["\(g[1]) · \(g[2]) · \(size) = \(pixels) · \(size)"])
        }
        if let g = q.hwMatch(#"(?i)(?:ermittle s nach diesem pseudocode\. starte mit|determine s after this pseudocode\. start with) s *= *\#(integer)\. (?:addiere für jedes i aus|for each i in) \[(-?[0-9]{1,4}(?:, *-?[0-9]{1,4}){0,9})\] (?:den wert i zu s|add i to s)"#) {
            let terms = g[2].replacingOccurrences(of: " ", with: "").split(separator: ",").map { Int($0)! }
            var sum = Int(g[1])!
            let steps = terms.map { n -> String in
                let before = sum
                sum += n
                return "s = \(before)\(signed(n)) = \(sum)"
            }
            guard terms.reversed().reduce(sum, -) == Int(g[1])! else { return nil }
            return Result("\(sum)", steps)
        }
        if let g = q.hwMatch(operation + #"(?:die summe der unendlichen geometrischen reihe mit erstem glied|the sum of the infinite geometric series with first term) \#(positive) (?:und quotient|and ratio) \#(positive)/\#(positive)\. (?:begründe die konvergenz|explain convergence)"#) {
            let a = Int(g[1])!, n = Int(g[2])!, d = Int(g[3])!
            guard n < d else { return nil }
            return Result(ratio(a * d, d - n), [
                "0 < \(n)/\(d) < 1. " + say("Die Reihe konvergiert.", "The series converges."), "S = \(a) / (1 - \(n)/\(d))"
            ])
        }
        if let g = q.hwMatch(#"(?i)(?:zähle die sauerstoffatome in|count the oxygen atoms in) \#(positive) (?:molekülen|molecules of) CO₂"#), q.hasSuffix(" CO₂") {
            return Result("\(2 * Int(g[1])!) " + say("Sauerstoffatome", "oxygen atoms"),
                          [say("Zwei O-Atome pro Molekül.", "Two oxygen atoms per molecule."), "\(g[1]) · 2"])
        }
        let de = #"(?i)beweise für jede ganze zahl n, dass die summe von n und n *\+ *\#(positive) (gerade|ungerade) ist"#
        let en = #"(?i)prove that the sum of n and n *\+ *\#(positive) is (even|odd) for every integer n"#
        if let g = q.hwMatch(de) ?? q.hwMatch(en) {
            let n = Int(g[1])!, odd = ["odd", "ungerade"].contains(g[2].lowercased())
            guard odd == (n % 2 == 1) else { return nil }
            let k = n == 1 ? "n" : "n + \(n / 2)"
            let expression = (n == 1 ? "2n" : "2(\(k))") + (odd ? " + 1" : "")
            let answer = odd ? say("Die Summe ist ungerade.", "The sum is odd.") : say("Die Summe ist gerade.", "The sum is even.")
            return Result(answer, ["n + (n + \(n)) = \(expression)", "\(k) " + say("ist ganzzahlig.", "is an integer.")])
        }
        return nil
    }

    private func reading(_ text: String) -> Result? {
        let name = #"(\p{L}{2,25})"#
        let group = #"(0|[1-9][0-9]{0,4}) \#(name)"#
        let surveyDE = #"Bestimme die Anzahl der \#(name)\. Erfasst wurden \#(group), \#(group) und \#(group)\. Nur \#(name) und \#(name) zählen hier als \#(name)"#
        let surveyEN = #"Find the number of \#(name) in a survey of \#(group), \#(group) and \#(group)\. Only \#(name) and \#(name) count as \#(name) here"#
        if let g = text.hwMatch(surveyDE) ?? text.hwMatch(surveyEN) {
            guard g[1] == g[10], g[8] != g[9], Set([g[3], g[5], g[7]].map { $0.lowercased() }).count == 3 else { return nil }
            let counts = [g[3]: Int(g[2])!, g[5]: Int(g[4])!, g[7]: Int(g[6])!]
            guard let a = counts[g[8]], let b = counts[g[9]] else { return nil }
            return Result("\(a + b) \(g[1])", ["\(a) + \(b)"])
        }
        let record = #"[\p{L} -]{2,60} ([1-9][0-9]{3})"#
        let yearsDE = #"Vergleiche die erfundenen Chronikeinträge „\#(record)“ und „\#(record)“\. Wie groß ist die Differenz der Jahreszahlen\?"#
        let yearsEN = #"Compare these fictional records, “\#(record)” and “\#(record)”\. What is the difference between the year numbers\?"#
        if let g = text.hwMatch(yearsDE) ?? text.hwMatch(yearsEN) {
            let a = Int(g[1])!, b = Int(g[2])!, n = abs(a - b)
            return Result("\(n) " + (n == 1 ? say("Jahr", "year") : say("Jahre", "years")), ["\(max(a, b)) - \(min(a, b))"])
        }
        if let g = text.hwMatch(#"(?:Bestimme das finite Verb im Satz „|Identify the finite German verb in “)([\p{L} ]{4,80})\.[“”]"#) {
            var words = g[1].components(separatedBy: " ")
            if ["laut", "leise", "schnell", "langsam", "heute", "draußen", "gerne", "hier", "dort"].contains(words.last ?? "") { words.removeLast() }
            guard (3...4).contains(words.count) else { return nil }
            let singular = ["Der": ["Zug","Vogel","Hund","Bus","Junge","Fisch"], "Die": ["Katze","Ente","Frau","Maus"], "Das": ["Kind","Auto","Pferd","Schiff"]]
            let plural = ["Züge","Vögel","Hunde","Busse","Katzen","Kinder","Enten","Fische","Pferde"]
            let subject = words[words.count - 2], verb = words[words.count - 1]
            let many = words[0] == "Die" && plural.contains(subject)
            guard many || singular[words[0]]?.contains(subject) == true else { return nil }
            if words.count == 4 {
                let attributes = ["klein","groß","jung","alt","neu","rot","blau","grün","schnell"]
                guard attributes.contains(where: { $0 + (many ? "en" : "e") == words[1] }) else { return nil }
            }
            let verbs = many
                ? ["singen","fahren","schlafen","laufen","spielen","schwimmen","fliegen","bellen","lesen","warten","lachen"]
                : ["singt","fährt","schläft","läuft","spielt","schwimmt","fliegt","bellt","liest","wartet","lacht"]
            return verbs.contains(verb) ? Result(verb) : nil
        }
        if let g = text.hwMatch(#"(?:Bestimme das englische Adjektiv im Satz „|Identify the adjective in “)The ([a-z]+) ([a-z]+) ([a-z]+)\.[“”]"#),
           ["green","small","red","blue","yellow","large","big","young","old","new","tiny","happy"].contains(g[1]),
           ["kite","boat","bird","cat","dog","bus","train","car","boy","girl","child","fish","duck"].contains(g[2]),
           ["flies","floats","runs","swims","sings","smiles","sleeps","moves","jumps","waits","plays"].contains(g[3]) {
            return Result(g[1])
        }
        return nil
    }

    private enum Intent { case total, unit, speed, distance, other }

    private static func tokens(_ text: String) -> [String] {
        text.lowercased().split(whereSeparator: { !$0.isLetter }).map(String.init)
    }

    // The local Android vocabulary and smoothing factor. A high score alone
    // never authorizes a calculation. The fact sentence and units must match.
    private static let counts: [Intent: [String: Int]] = {
        let samples: [Intent: String] = [
            .total: "Wie viel kosten alle zusammen|Wie teuer ist der Einkauf insgesamt|Berechne den Gesamtpreis|Was kosten sie insgesamt|How much do they cost in total|Find the total price|How much altogether",
            .unit: "Was kostet ein Stück|Wie viel kostet eines davon|Berechne den Einzelpreis|Wie teuer ist eine Flasche|How much is one|Find the unit price|How much does each cost",
            .speed: "Wie schnell fährt er|Berechne die Geschwindigkeit|Bestimme das Tempo|What is the speed|How fast does she travel|Find the average speed",
            .distance: "Welche Strecke fährt er|Wie weit kommt sie|Berechne die Entfernung|Wie viele Kilometer legt sie zurück|How far does he travel|Find the distance|How many kilometers",
            .other: "Wie viel bleibt übrig|Wie viel spart sie|Wie viel Wechselgeld|Wie lange dauert es|Wie viele fehlen|Berechne den Rabatt|How much change|How much is left|How long does it take|What is the discount"
        ]
        return samples.mapValues { sample in
            tokens(sample).reduce(into: [String: Int]()) { $0[$1, default: 0] += 1 }
        }
    }()
    private static let vocabulary = Set(counts.values.flatMap { $0.keys })

    private func intent(_ text: String) -> Intent? {
        let words = Self.tokens(text).filter { Self.vocabulary.contains($0) }
        guard words.count >= 2 else { return nil }
        let ranks = Self.counts.map { intent, counts -> (Intent, Double) in
            let total = Double(counts.values.reduce(0, +)) + Double(Self.vocabulary.count) * 0.25
            let score = words.reduce(0.0) { $0 + log((Double(counts[$1, default: 0]) + 0.25) / total) }
            return (intent, score)
        }.sorted { $0.1 > $1.1 }
        return ranks[0].1 - ranks[1].1 > log(3.0) ? ranks[0].0 : nil
    }

    func wordProblem(_ text: String) -> Result? {
        guard let parts = text.lowercased().hwMatch(#"([^.!]+)[.!] ([\p{L} ]{4,85})[.?]?"#),
              parts[2].range(of: #"\b(?:rabatt|ersparnis|wechselgeld|weniger|mehr|steuer|abzüglich|discount|change|tax|more|less|extra)\b"#, options: .regularExpression) == nil,
              let aim = intent(parts[2]) else { return nil }
        let left: Int, right: Int, product: Bool, why: String
        var unit: String
        if let g = parts[1].hwMatch(#"([0-9]{1,5}) \p{L}+ (?:kosten|cost) (?:(je|jeweils|insgesamt|zusammen) )?([0-9]{1,5}) (?:euros?|€)(?: (each|in total))?"#) {
            guard g[2].isEmpty || g[4].isEmpty else { return nil }
            product = ["je", "jeweils", "each"].contains(g[2] + g[4])
            guard aim == (product ? .total : .unit) else { return nil }
            left = Int(g[3])!
            right = Int(g[1])!
            unit = say("Euro", "euros")
            why = product ? say("Einzelpreis mal Anzahl", "Unit price times quantity") : say("Gesamtpreis durch Anzahl", "Total price divided by quantity")
        } else if let g = parts[1].hwMatch(#"(?:\p{L}+ ){1,4}(?:fährt|läuft|travels|drives|runs) ([0-9]{1,5}) (km/h|km) (?:in|für|for) ([0-9]{1,4}) (?:stunden?|hours?|h)"#) {
            product = g[2] == "km/h"
            guard aim == (product ? .distance : .speed) else { return nil }
            left = Int(g[1])!
            right = Int(g[3])!
            unit = product ? "km" : "km/h"
            why = product ? say("Tempo mal Zeit", "Speed times time") : say("Strecke durch Zeit", "Distance divided by time")
        } else { return nil }
        guard right != 0, product || left % right == 0 else { return nil }
        let value = product ? left * right : left / right
        if value == 1 && unit == "euros" { unit = "euro" }
        return Result("\(value) \(unit)", [why, "\(left) \(product ? "·" : ":") \(right) = \(value)"])
    }
}
