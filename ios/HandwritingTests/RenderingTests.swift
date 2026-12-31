#if canImport(PDFKit)
import PDFKit
import UIKit
#endif
import XCTest
@testable import Handwriting

final class RenderingTests: XCTestCase {
    private let profile = InkProfile(name: "Rendering fixture")

    func testMathCoverageAndPersonalWords() throws {
        for line in ["x + 2 = 4", "sin(x) = 0", "y = 3x", #"\frac{1}{2} + \sqrt{9}"#, "π × 2"] {
            XCTAssertFalse(WritingCoverage.requiresLetters(line), line)
        }
        for line in ["Wasser", "x", "log in", "x = 3\nBerechne y", "Über 3 m"] {
            XCTAssertTrue(WritingCoverage.requiresLetters(line), line)
        }
        var personal = profile
        var sample = try XCTUnwrap(InkDesign(profile).variants["a"]?.first)
        sample.estimated = false
        personal.forms["an"] = [sample]
        var composer = try InkComposer(profile: personal, style: PageStyle())
        _ = try composer.compose("an ä 漢")
        XCTAssertEqual(composer.coverage.own, 2)
        XCTAssertEqual(composer.coverage.total, 4)
        XCTAssertEqual(composer.coverage.estimates, ["ä"])
        XCTAssertEqual(composer.missing, ["漢"])
    }

    func testFineNibDoesNotChangeBaselineOrLetterBody() throws {
        XCTAssertEqual(InkMetrics.finePenWidth(3.2), 3.2)
        XCTAssertEqual(InkMetrics.finePenWidth(11), 6.24, accuracy: 0.001)
        XCTAssertEqual(InkMetrics.finePenWidth(13), 6.4)
        let design = try InkDesign(profile)
        for label in ["ä", "ö", "ü", "Ä", "Ö", "Ü"] {
            let g = try XCTUnwrap(design.variants[label]?.first)
            let bodyY = g.strokes.dropLast(2).flatMap { $0.map(\.y) }
            XCTAssertEqual(try XCTUnwrap(bodyY.max()) - g.baseline, -4, accuracy: 0.01)
            let expected: CGFloat = label == label.lowercased() ? -70 : -96
            XCTAssertEqual(try XCTUnwrap(bodyY.min()) - g.baseline, expected, accuracy: 0.01)
            XCTAssertTrue(g.strokes.suffix(2).allSatisfy { ($0.first?.y ?? 100) < 10 })
        }
    }

    func testStableMotionAndPersonalVariants() throws {
        let design = try InkDesign(profile)
        let form = try XCTUnwrap(design.variants["s"]?.first)
        var other = form
        other.strokes[0][0].x += 5
        var personal = profile
        personal.forms["s"] = [form, other]
        var style = PageStyle()
        style.naturalness = 0
        var a = try InkComposer(profile: personal, style: style)
        var b = try InkComposer(profile: personal, style: style)
        let first = try a.compose("Flüsse, Sonne und Wa\u{308}rme.")
        let second = try b.compose("Flüsse, Sonne und Wärme.")
        XCTAssertEqual(first.map(\.strokes), second.map(\.strokes))
        XCTAssertNotEqual(first[3].strokes, first[4].strokes)
        XCTAssertTrue(a.missing.isEmpty)
        let wrapped = InkLine.wrap(first, available: 170)
        XCTAssertGreaterThan(wrapped.count, 1)
        XCTAssertEqual(wrapped.flatMap { $0.marks.map(\.label) }, first.map(\.label))
        XCTAssertTrue(InkLine(first[...], available: 200).overflow)
    }

    func testDisplayFormulaGrammar() throws {
        var composer = try InkComposer(profile: profile, style: PageStyle())
        let formula = try InkFormula.make(#"\[\frac{1}{2}+\sqrt{9}=x^{3}\]"#, composer: &composer)
        XCTAssertEqual(formula?.rules.count, 2)
        let matrix = try InkFormula.make(#"\[\begin{bmatrix}1&2\\3&4\end{bmatrix}\]"#, composer: &composer)
        XCTAssertEqual(matrix?.pieces.count, 4)
        XCTAssertNil(try InkFormula.make(#"\[\unknown{x}\]"#, composer: &composer))
        XCTAssertNil(try InkFormula.make("x^{3}", composer: &composer))
        _ = try composer.compose("2x = 4 ⇒ x = 2. CO₂, m³")
        XCTAssertTrue(composer.missing.isEmpty)
    }

    #if canImport(PDFKit)
    @MainActor func testRevokedAccessStopsAllPDFGenerators() async throws {
        let (account, access) = try await signedInFixture()
        try await account.perform(.signOut)
        XCTAssertThrowsError(try WritingEngine.example(access: access))
        XCTAssertThrowsError(try WritingEngine.sample(access: access, profile: profile))
        XCTAssertThrowsError(try WritingEngine.render(access: access, pdf: nil, text: "Demo", profile: profile, style: PageStyle()))
        XCTAssertThrowsError(try ProfileWorkbook.full.pdf(access: access))
    }

    func testBuiltInExampleAndPreviewHaveSameSize() async throws {
        let (_, access) = try await signedInFixture()
        let example = try XCTUnwrap(PDFDocument(data: WritingEngine.example(access: access)))
        let preview = try XCTUnwrap(PDFDocument(data: WritingEngine.sample(access: access, profile: profile)))
        XCTAssertEqual(example.pageCount, 1)
        XCTAssertEqual(preview.pageCount, 1)
        XCTAssertEqual(example.page(at: 0)?.bounds(for: .mediaBox), preview.page(at: 0)?.bounds(for: .mediaBox))
        XCTAssertFalse((example.string ?? "").isEmpty)
        XCTAssertFalse((preview.string ?? "").contains("still"))
    }

    func testMixedDocumentKeepsImagePageAndOriginalBounds() async throws {
        let (_, access) = try await signedInFixture()
        let frame = CGRect(x: 0, y: 0, width: 420, height: 240)
        let bytes = UIGraphicsPDFRenderer(bounds: frame).pdfData { pdf in
            pdf.beginPage()
            ("Die Sonne erwärmt das Meer." as NSString).draw(
                at: CGPoint(x: 15, y: 54), withAttributes: [.font: UIFont.systemFont(ofSize: 16)])
            pdf.beginPage(withBounds: CGRect(x: 0, y: 0, width: 200, height: 270), pageInfo: [:])
            pdf.cgContext.fill(CGRect(x: 20, y: 45, width: 60, height: 80))
        }
        let written = try WritingEngine.render(access: access, pdf: bytes, text: "", profile: profile, style: PageStyle())
        XCTAssertEqual(written.unchanged, [2])
        XCTAssertTrue(written.text.contains("erwärmt"))
        var reflow = PageStyle()
        reflow.original = false
        let textOnly = try WritingEngine.render(access: access, pdf: bytes, text: "", profile: profile, style: reflow)
        XCTAssertEqual(textOnly.omitted, [2])
        XCTAssertTrue(written.missing.isEmpty)
        let output = try XCTUnwrap(PDFDocument(data: written.data))
        XCTAssertEqual(output.pageCount, 2)
        XCTAssertEqual(output.page(at: 0)?.bounds(for: .mediaBox), frame)
        XCTAssertEqual(output.page(at: 1)?.bounds(for: .mediaBox).height, 270)
        XCTAssertFalse((output.string ?? "").contains("erwärmt"))
    }

    func testReflowTablesAndInputLimits() async throws {
        let (_, access) = try await signedInFixture()
        var style = PageStyle()
        style.original = false
        style.letterPaper = true
        style.paper = .grid
        let text = "x\ty\n1\t2\n3\t4\n" + String(repeating: "See\n", count: 40) + "漢"
        let written = try WritingEngine.render(access: access, pdf: nil, text: text, profile: profile, style: style)
        XCTAssertEqual(written.missing, ["漢"])
        XCTAssertGreaterThan(written.pageCount, 1)
        let output = try XCTUnwrap(PDFDocument(data: written.data))
        XCTAssertEqual(output.pageCount, written.pageCount)
        XCTAssertEqual(output.page(at: 0)?.bounds(for: .mediaBox).width, 612)
        XCTAssertThrowsError(try WritingEngine.render(access: access, pdf: Data(), text: "", profile: profile, style: style))
        XCTAssertThrowsError(try WritingEngine.render(access: access, pdf: nil, text: String(repeating: "a", count: 50_001),
                                                      profile: profile, style: style))
    }
    #endif
}
