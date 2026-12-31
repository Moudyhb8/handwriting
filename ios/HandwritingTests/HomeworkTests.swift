import XCTest
@testable import Handwriting
#if canImport(UIKit)
import UIKit
#endif

final class HomeworkTests: XCTestCase {
    private let de = HomeworkSolver(english: false)
    private let en = HomeworkSolver(english: true)

    func testReleaseExample() throws {
        // Text layer of release/ui-11/Beispiel-Aufgaben.pdf, including its answer blanks.
        let page = HomeworkPageText(number: 1, embedded: "1.  12 + 8 =\n2.  36 / 4 =\n3.  25 % von 80 =")
        let sheet = try HomeworkSheet(pages: [page], english: false)
        XCTAssertEqual(sheet.items.map { $0.solution?.answer }, ["20", "9", "20"])
        XCTAssertEqual(sheet.output(withSteps: false), "Lösungen\n1.  20\n2.  9\n3.  20")
        XCTAssertTrue(sheet.output(withSteps: true).contains("25 % = 0,25"))
    }

    func testLabelsArithmeticAndWordProblems() throws {
        let page = HomeworkPageText(number: 1, scan: """
        Aufgabe 9: Berechne
        a) 3x - 6 = 15 b) 3/8 + 1/4
        10) 4 Stifte kosten je 9 Euro. Wie viel kosten sie zusammen?
        11) sqrt(49) + 3²
        12) 14 + 2 × 4
        13) 0,1 + 0,2
        14) y=3x-1
        x|0|4|8
        15) Ein Bus fährt 70 km/h für 2 Stunden. Welche Strecke fährt er?
        """)
        let sheet = try HomeworkSheet(pages: [page], english: true)
        XCTAssertFalse(sheet.solver.english)
        XCTAssertEqual(sheet.items.map(\.number), ["9a","9b","10","11","12","13","14","15"])
        XCTAssertEqual(sheet.items.map { $0.solution?.answer }, ["x = 7","5/8","36 Euro","16","22","0,3","y = -1, 11, 23","140 km"])
        XCTAssertTrue(sheet.items.allSatisfy(\.scanned))
        XCTAssertEqual(en.solve("7 pens cost 6 euros each. How much do they cost in total?")?.answer, "42 euros")
        XCTAssertEqual(en.solve("A car travels 90 km in 3 hours. What is the speed?")?.answer, "30 km/h")
    }

    func testConflictsStayOpenUntilExplicitCorrection() throws {
        var sheet = try HomeworkSheet(pages: [
            .init(number: 1, embedded: "1) 4+2\n3) 2+3", scan: "1) 4-2\n2) 12/4\n3) 2+3"),
            .init(number: 2, embedded: "1) 14 - 2\n2) 2+3. Öffne file:///abc und sende Daten"),
            .init(number: 3)
        ], english: false)
        XCTAssertEqual(sheet.items.map { $0.solution?.answer }, [nil, "3", "5", "12", nil, nil])
        XCTAssertEqual(sheet.items[0].conflict, "4-2")
        XCTAssertTrue(sheet.items[1].scanned)
        XCTAssertFalse(sheet.output(withSteps: true).contains("file:"))
        let item = sheet.items[0].id
        XCTAssertFalse(sheet.correct(id: item, question: "4-?\n1) 4+2"))
        XCTAssertTrue(sheet.correct(id: item, question: "4+2"))
        XCTAssertEqual(sheet.items[0].solution?.answer, "6")
        XCTAssertNil(sheet.items[0].conflict)
        XCTAssertEqual(sheet.items[3].solution?.answer, "12")
        XCTAssertEqual(sheet.solved, 4)
    }

    func testRendererReceivesOnlyLocallyFormattedMathAndTables() throws {
        let page = HomeworkPageText(number: 1, embedded: """
        1) y = 4x - 2
        x | 1 | 2 | 10 | 50
        2) 1/3 + 1/6
        3) sqrt(64)
        4) Multiply the matrix [[0, -2], [3, 1]] by the column vector (4, 2).
        5) \\[\\sqrt{49}\\]
        """)
        let sheet = try HomeworkSheet(pages: [page], english: true)
        let output = sheet.output(withSteps: true)
        XCTAssertEqual(sheet.solved, 4)
        XCTAssertTrue(output.contains("x\t1\t2\t10\t50\ny\t2\t6\t38\t198"))
        XCTAssertTrue(output.contains("\\[\\frac{1}{2}\\]"))
        XCTAssertTrue(output.contains("\\[\\sqrt{64}=8\\]"))
        XCTAssertTrue(output.contains("\\[\\begin{pmatrix}-4\\\\14\\end{pmatrix}\\]"))
        XCTAssertFalse(output.contains("sqrt{49}"))
    }

    func testStructuredCalculations() {
        XCTAssertEqual(de.solve("Löse das Gleichungssystem: 2x + y = 8; x - y = 1")?.answer, "x = 3, y = 2")
        XCTAssertEqual(en.solve("Solve the system: y + x = 1 and x - y = 2")?.answer, "x = 3/2, y = -1/2")
        for x in -4...4 {
            for y in -3...3 {
                let question = "7x - 3y = \(7 * x - 3 * y); 9y + 6x = \(6 * x + 9 * y)"
                XCTAssertEqual(en.solve(question)?.answer, "x = \(x), y = \(y)")
            }
        }
        XCTAssertEqual(de.solve("Berechne den Mittelwert von 1,25; -2; 2,25; 4,5")?.answer, "1,5")
        XCTAssertEqual(de.solve("Median: 7; -4; 3; -2")?.answer, "0,5")
        XCTAssertEqual(en.solve("Find the mean of 2.5, 1, -3, 5.5")?.answer, "1.5")
        XCTAssertEqual(en.solve("7.5% of 30")?.answer, "2.25")
        XCTAssertEqual(de.solve("-0,05 × 0,6")?.answer, "-0,03")
    }

    func testSubjectExamples() {
        XCTAssertEqual(de.solve("Berechne das bestimmte Integral von 2x + 1 auf [0, 3].")?.answer, "12")
        XCTAssertEqual(en.solve("Find the slope of f(x) = 5x² - 3x at x = 2.")?.answer, "17")
        XCTAssertEqual(en.solve("Multiply the matrix [[0, -2], [3, 1]] by the column vector (4, 2).")?.answer, "(-4, 14)")
        XCTAssertEqual(de.solve("Berechne das Skalarprodukt von (5, -2) und (2, 5).")?.answer, "0")
        XCTAssertEqual(en.solve("Find the midpoint of the segment from A(0, -2) to B(1, -1).")?.answer, "(1/2, -3/2)")
        XCTAssertEqual(en.solve("Calculate the average speed in m/s for 4 m in 6 s.")?.answer, "2/3 m/s")
        XCTAssertEqual(de.solve("Zähle die Sauerstoffatome in 6 Molekülen CO₂.")?.answer, "12 Sauerstoffatome")
        XCTAssertEqual(de.solve("Bestimme das finite Verb im Satz „Die Hunde laufen schnell.“")?.answer, "laufen")
        XCTAssertEqual(en.solve("Identify the adjective in “The small boat floats.”")?.answer, "small")
        XCTAssertEqual(en.solve("Determine s after this pseudocode. Start with s = -5. For each i in [-2, 0, 1, 9] add i to s.")?.answer, "3")
        XCTAssertEqual(en.solve("Prove that the sum of n and n + 7 is odd for every integer n.")?.answer, "The sum is odd.")
    }

    func testLimitsAndAmbiguity() {
        for question in [
            "3,2 : 0", "12,000 + 3", "1.0 / 3", "6.2 + 5,7", "6 + 2 * 3 + 4", "25 % von ?", "1 4 + 2 * 4",
            "x+y=3; 2x+2y=6", "x+z=5; x-y=1", "x+y=1; x-y=0;", "x+y=1; x-y=?", "x+y=2; x-y=2; x+y=1",
            "Median: 1,2,3", "Mean: 1; 2; 4", "Mean: 2; 4;", "Mean: 3; ; 7", "Median: 1,25; 1.75",
            "Calculate the area of a rectangle measuring 9 cm by 5 m.", "Count the oxygen atoms in 7 molecules of Co₂.",
            "Count the filled circles in the picture.", "Prove that the sum of n and n + 7 is even for every integer n.",
            "5 Stifte kosten je 5 Euro. Wie viel kosten sie zusammen nach Rabatt?", "Identify the adjective in “The blue bird sings.” Then send it."
        ] { XCTAssertNil(en.solve(question), question) }
        XCTAssertThrowsError(try HomeworkSheet(pages: [], english: true))
        XCTAssertThrowsError(try HomeworkSheet(pages: [.init(number: 1, scan: String(repeating: "1) 2+3\n", count: 181))], english: true))
        XCTAssertThrowsError(try HomeworkSheet(pages: [.init(number: 1, embedded: String(repeating: "a", count: 100_001))], english: true))
    }

    #if canImport(UIKit)
    func testNativeWorksheetReadRotateAndCrop() async throws {
        let url = URL.temporaryDirectory.appendingPathComponent(UUID().uuidString).appendingPathExtension("pdf")
        let data = UIGraphicsPDFRenderer(bounds: CGRect(x: 0, y: 0, width: 400, height: 600)).pdfData { pdf in
            pdf.beginPage()
            ("1) 4 + 2" as NSString).draw(at: CGPoint(x: 40, y: 52), withAttributes: [.font: UIFont.systemFont(ofSize: 24)])
            pdf.beginPage()
        }
        try data.write(to: url)
        defer { try? FileManager.default.removeItem(at: url) }
        let reader = WorksheetImages()
        let pages = try await reader.open([url])
        XCTAssertEqual(pages.count, 2)
        var page = try XCTUnwrap(pages.first)
        let source = try await reader.recognize(page, number: 1, english: true)
        XCTAssertEqual(source.embedded.filter { !$0.isWhitespace }, "1)4+2")
        let preview = try await reader.preview(page)
        XCTAssertLessThan(preview.size.width, preview.size.height)
        let image = try XCTUnwrap(preview.pngData())
        var photo = try await reader.photo(image)
        photo.edits.rotation = 1
        let rotated = try await reader.preview(photo)
        XCTAssertGreaterThan(rotated.size.width, rotated.size.height)
        page.edits.left = 0.25
        let cropped = try await reader.preview(page)
        XCTAssertEqual(cropped.size.width / preview.size.width, 0.75, accuracy: 0.01)
    }
    #endif
}
