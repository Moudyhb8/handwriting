import Foundation

struct HomeworkSolution: Equatable, Sendable {
    let answer: String
    let steps: [String]
    let formula: String?
    let table: [[String]]

    init(_ answer: String, _ steps: [String] = [], formula: String? = nil, table: [[String]] = []) {
        self.answer = answer
        self.steps = steps
        self.formula = formula
        self.table = table
    }
}

// Patterns are constants owned by the app. A match always consumes the entire task.
// Use ASCII digits for the bounded integer conversions below, even for OCR text.
extension String {
    func hwMatch(_ pattern: String) -> [String]? {
        let key = pattern as NSString
        let regex: NSRegularExpression
        if let cached = Self.hwPatterns.object(forKey: key) {
            regex = cached
        } else {
            guard let compiled = try? NSRegularExpression(pattern: #"\A(?:"# + pattern + #")\z"#) else { return nil }
            Self.hwPatterns.setObject(compiled, forKey: key)
            regex = compiled
        }
        let source = self as NSString
        guard let match = regex.firstMatch(in: self, range: NSRange(location: 0, length: source.length)) else { return nil }
        return (0..<match.numberOfRanges).map {
            let capture = match.range(at: $0)
            return capture.location == NSNotFound ? "" : source.substring(with: capture)
        }
    }

    private static let hwPatterns: NSCache<NSString, NSRegularExpression> = {
        let cache = NSCache<NSString, NSRegularExpression>()
        cache.countLimit = 96
        return cache
    }()

    func hwReplace(_ regex: String, _ value: String) -> String {
        replacingOccurrences(of: regex, with: value, options: .regularExpression)
    }

    var hwNormalized: String {
        hwReplace(#"[−–]"#, "-").hwReplace("[×·]", "*")
            .replacingOccurrences(of: "÷", with: "/")
            .replacingOccurrences(of: "²", with: "^2")
            .replacingOccurrences(of: "³", with: "^3")
            .hwReplace(#"\s+"#, " ").trimmingCharacters(in: .whitespacesAndNewlines)
    }
}

/// Port of the bounded Android offline rules. Unrecognized or ambiguous input
/// returns nil. No script evaluation, remote services, rounding or guessed units.
struct HomeworkSolver: Sendable {
    let english: Bool
    typealias Result = HomeworkSolution

    func say(_ de: String, _ en: String) -> String { english ? en : de }

    func solve(_ input: String) -> Result? {
        guard !input.isEmpty, input.utf16.count <= 500 else { return nil }
        let question = input.hwNormalized
        if question.filter({ $0 == "=" }).count == 2, let result = system(question.lowercased()) { return result }
        if let stat = statistic(question.lowercased()) { return stat }
        if let subject = subject(question) { return subject }
        if let words = wordProblem(question) { return words }
        let raw = question.lowercased()
            .hwReplace(#"^(?:berechne|rechne|löse|calculate|solve|evaluate)\s*:?\s*"#, "")
            .hwReplace(#"\s*\?$"#, "").hwReplace(#"\s*=$"#, "")
        guard raw.range(of: #"[0-9] [0-9]"#, options: .regularExpression) == nil else { return nil }
        let compact = raw.replacingOccurrences(of: " ", with: "")
        if let result = arithmetic(compact) { return result }
        if let g = compact.hwMatch(#"(-?[0-9]{1,5})x([+-][0-9]{1,5})=(-?[0-9]{1,5})"#) {
            let a = Int(g[1])!, b = Int(g[2])!, c = Int(g[3])!
            guard a != 0, (c - b) % a == 0 else { return nil }
            let x = (c - b) / a
            guard a * x + b == c else { return nil }
            return Result("x = \(x)", [raw, "\(a)x = \(c)\(signed(-b)) = \(c - b)", "x = \(c - b) : \(factor(a))"])
        }
        if let g = compact.hwMatch(#"([0-9]{1,4})/([0-9]{1,4})([+-])([0-9]{1,4})/([0-9]{1,4})"#) {
            let a = Int(g[1])!, b = Int(g[2])!, c = Int(g[4])!, d = Int(g[5])!
            guard b != 0, d != 0 else { return nil }
            let common = b * d / gcd(b, d)
            let left = a * (common / b), right = c * (common / d)
            let top = left + (g[3] == "+" ? right : -right)
            let divisor = gcd(top, common)
            let expected = a * d + (g[3] == "+" ? c : -c) * b
            guard (top / divisor) * b * d == (common / divisor) * expected else { return nil }
            var steps = [say("Gemeinsamer Nenner ", "Common denominator ") + "\(common)",
                         "\(left)/\(common) \(g[3]) \(right)/\(common) = \(top)/\(common)"]
            if divisor > 1 { steps.append(say("Kürzen durch ", "Reduce by ") + "\(divisor)") }
            let formula = top >= 0 && common > divisor ? "\\frac{\(top / divisor)}{\(common / divisor)}" : nil
            return Result(ratio(top, common), steps, formula: formula)
        }
        if let g = compact.hwMatch(#"(?:sqrt\(([0-9]{1,8})\)|√([0-9]{1,8}))(?:([+-])([0-9]{1,3})\^([23]))?"#) {
            let n = Int(g[1] + g[2])!, root = Int(Double(n).squareRoot())
            guard root * root == n else { return nil }
            var steps = ["\(root) · \(root) = \(n)"]
            guard let base = Int(g[4]), let exponent = Int(g[5]) else {
                return Result("\(root)", steps, formula: "\\sqrt{\(n)}=\(root)")
            }
            let power = exponent == 3 ? base * base * base : base * base
            steps.append(Array(repeating: g[4], count: exponent).joined(separator: " · ") + " = \(power)")
            steps.append("\(root) \(g[3]) \(power)")
            return Result(String(root + (g[3] == "-" ? -power : power)), steps)
        }
        if let g = compact.hwMatch(#"y=(-?[0-9]{1,3})x([+-][0-9]{1,3})[;,]?x[:=|](-?[0-9]{1,3}(?:[,;|]-?[0-9]{1,3}){1,9})"#) {
            let a = Int(g[1])!, b = Int(g[2])!
            let xs = g[3].components(separatedBy: CharacterSet(charactersIn: ",;|"))
            let ys = xs.map { String(a * Int($0)! + b) }
            return Result("y = " + ys.joined(separator: ", "), ["y = \(a)x\(signed(b))", "x = " + xs.joined(separator: ", ")],
                          table: [["x"] + xs, ["y"] + ys])
        }
        return nil
    }

    func gcd(_ x: Int, _ y: Int) -> Int { y == 0 ? abs(x) : gcd(y, x % y) }

    func ratio(_ n: Int, _ d: Int) -> String {
        let divisor = gcd(n, d)
        let a = n / divisor * (d < 0 ? -1 : 1), b = abs(d) / divisor
        return b == 1 ? "\(a)" : "\(a)/\(b)"
    }

    func factor(_ n: Int) -> String { n < 0 ? "(\(n))" : "\(n)" }
    func signed(_ n: Int) -> String { (n < 0 ? " - " : " + ") + String(abs(n)) }

    // Parse up to six digits and two decimal places. Even a product of two
    // maximal scaled values fits Int64. Never silently round repeating decimals.
    private static let quantity = #"-?[0-9]{1,6}(?:[.,][0-9]{1,2})?"#

    private func hundredths(_ value: String) -> Int? {
        guard value.hwMatch(Self.quantity) != nil else { return nil }
        let parts = value.split(whereSeparator: { $0 == "." || $0 == "," })
        let fractional = parts.count == 2 ? Int((parts[1] + "0").prefix(2))! : 0
        return Int(parts[0])! * 100 + (value.hasPrefix("-") ? -fractional : fractional)
    }

    private func decimal(_ n: Int, _ d: Int) -> String? {
        guard d != 0 else { return nil }
        let denominator = abs(d)
        var remainder = abs(n) % denominator
        var output = ((n < 0) != (d < 0) && n != 0 ? "-" : "") + String(abs(n) / denominator)
        for i in 0..<6 where remainder != 0 {
            if i == 0 { output += english ? "." : "," }
            remainder *= 10
            output += String(remainder / denominator)
            remainder %= denominator
        }
        return remainder == 0 ? output : nil
    }

    private func arithmetic(_ expression: String) -> Result? {
        let first = expression.hwMatch(#"(-?[0-9]{1,6})\*(-?[0-9]{1,6})([+-])([0-9]{1,6})"#)
        if let g = first ?? expression.hwMatch(#"(-?[0-9]{1,6})([+-])([0-9]{1,6})\*(-?[0-9]{1,6})"#) {
            let a = Int(g[first != nil ? 1 : 3])!, b = Int(g[first != nil ? 2 : 4])!
            let op = g[first != nil ? 3 : 2], other = Int(g[first != nil ? 4 : 1])!
            let product = a * b
            let left = first != nil ? product : other, right = first != nil ? other : product
            let result = left + (op == "+" ? right : -right)
            return Result("\(result)", ["\(a) · \(factor(b)) = \(product)", "\(left) \(op) \(factor(right))"])
        }
        let dot = expression.contains("."), comma = expression.contains(",")
        guard !dot || !comma else { return nil }
        let q = Self.quantity
        if let g = expression.hwMatch("(\(q))%(?:von|of)(\(q))"),
           let rate = hundredths(g[1]), let base = hundredths(g[2]),
           let fraction = decimal(rate, 10_000), let result = decimal(rate * base, 1_000_000) {
            return Result(result, ["\(decimal(rate, 100)!) % = \(fraction)", "\(decimal(base, 100)!) · \(fraction)"])
        }
        guard let g = expression.hwMatch("(\(q))([+*/:-])(\(q))"),
              let a = hundredths(g[1]), let b = hundredths(g[3]) else { return nil }
        let result: String?
        switch g[2] {
        case "+": result = decimal(a + b, 100)
        case "-": result = decimal(a - b, 100)
        case "*": result = decimal(a * b, 10_000)
        default:
            guard b != 0, dot || comma || a % b == 0 else { return nil }
            result = decimal(a, b)
        }
        guard let result else { return nil }
        let op = g[2] == "*" ? "·" : g[2]
        let right = decimal(b, 100)!
        return Result(result, ["\(decimal(a, 100)!) \(op) " + (b < 0 ? "(\(right))" : right)])
    }

    private func statistic(_ question: String) -> Result? {
        let intro = #"(?:(?:berechne|ermittle|bestimme|find|calculate|compute|determine|what is|was ist) )?(?:(?:den|der|das|the) )?"#
        let operation = #"(median|durchschnitt|(?:arithmetischen? )?mittelwert|arithmetisches? mittel|(?:arithmetic )?mean|average)"#
        let tail = #"(?: (?:der (?:zahlen|werte)|von|of(?: (?:the )?(?:numbers|values))?))?(?: *: *| )(.+)"#
        guard let g = question.hwReplace(#" *\?$"#, "").hwMatch(intro + operation + tail) else { return nil }
        let list = g[2]
        let parts: [String]
        if list.contains(";") {
            guard !list.contains(".") || !list.contains(",") else { return nil }
            parts = list.components(separatedBy: ";")
        } else {
            guard list.contains(", "), list.replacingOccurrences(of: ", ", with: "").contains(",") == false else { return nil }
            parts = list.components(separatedBy: ", ")
        }
        let values = parts.compactMap { hundredths($0.trimmingCharacters(in: .whitespaces)) }
        let count = values.count
        guard (2...12).contains(count), count == parts.count else { return nil }
        if g[1] == "median" {
            let sorted = values.sorted()
            let a = sorted[(count - 1) / 2], b = sorted[count / 2]
            let order = sorted.map { decimal($0, 100)! }.joined(separator: "; ")
            let middle = count.isMultiple(of: 2)
                ? "(\(decimal(a, 100)!) + \(b < 0 ? "(\(decimal(b, 100)!))" : decimal(b, 100)!)) : 2"
                : say("Mittlerer Wert", "Middle value")
            return Result(decimal(a + b, 200)!, [order, middle])
        }
        let sum = values.reduce(0, +)
        guard let mean = decimal(sum, count * 100) else { return nil }
        let total = decimal(sum, 100)!
        return Result(mean, [say("Summe der \(count) Werte", "Sum of \(count) values") + " = \(total)", "\(total) : \(count)"])
    }

    private func system(_ question: String) -> Result? {
        let title = #"^(?:(?:löse|solve) )?(?:das |the )?(?:gleichungssystem|lgs|system(?: of equations)?|linear system|simultaneous equations)(?: *: *| )"#
        let stripped = question.hwReplace(title, "")
        var rows = stripped.hwReplace(#"^(?:solve|löse)(?: *: *| )"#, "").hwReplace(#" *; *| (?:und|and) "#, ";")
        if question != stripped && !rows.contains(";") {
            rows = rows.hwReplace(#"(?<=[0-9]) (?=[xy])"#, ";")
        }
        func parse(_ row: String) -> (Int, Int, Int)? {
            guard row.range(of: #"[0-9] [0-9]"#, options: .regularExpression) == nil,
                  let g = row.replacingOccurrences(of: " ", with: "").hwMatch(
                    #"([+-]?)(?:([1-9][0-9]{0,2})\*?)?([xy])([+-])(?:([1-9][0-9]{0,2})\*?)?([xy])=(-?[0-9]{1,4})"#),
                  g[3] != g[6] else { return nil }
            let a = (g[1] == "-" ? -1 : 1) * (Int(g[2]) ?? 1)
            let b = (g[4] == "-" ? -1 : 1) * (Int(g[5]) ?? 1)
            let c = Int(g[7])!
            return g[3] == "x" ? (a, b, c) : (b, a, c)
        }
        let halves = rows.components(separatedBy: ";")
        guard halves.count == 2, let (a, b, p) = parse(halves[0]), let (c, d, q) = parse(halves[1]) else { return nil }
        let det = a * d - b * c, x = p * d - b * q, y = a * q - p * c
        guard det != 0, a * x + b * y == p * det, c * x + d * y == q * det else { return nil }
        let sign = det < 0 ? -1 : 1
        return Result("x = \(ratio(x, det)), y = \(ratio(y, det))", [
            "\(d * sign) · I\(signed(-b * sign)) · II   \(abs(det))x = \(x * sign)",
            "\(-c * sign) · I\(signed(a * sign)) · II   \(abs(det))y = \(y * sign)",
            say("Beide Gleichungen stimmen.", "Both equations hold.")
        ])
    }
}
