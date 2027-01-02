import XCTest
@testable import Handwriting
#if canImport(PDFKit)
import PDFKit
import UIKit
import SwiftUI
#endif

final class ProfileTests: XCTestCase {
    private let trace = """
    {"format":"handwriting/1","name":"Probe","pen":6,"slant":0,"gap":10,"space":52,
    "forms":[{"label":"i","sample":1,"estimated":false,"word":"in","index":0,
    "baseline":95,"strokes":[[11,1,1],[9,28,1,7,93,1]]}]}
    """

    func testPortableProfileKeepsDotsAndLocalIdentity() throws {
        let data = Data(trace.utf8)
        let profile = try TraceReader.decode(data)
        let glyph = try XCTUnwrap(profile.forms["i"]?.first)
        XCTAssertEqual(glyph.strokes.map(\.count), [1, 2])
        XCTAssertEqual(glyph.strokes[0][0], PenPoint(x: 4, y: 0))
        XCTAssertEqual(glyph.baseline, 94)
        XCTAssertEqual(glyph.pen, 6)
        var existing = InkProfile(name: "Existing")
        let id = existing.id
        XCTAssertEqual(existing.mergeExamples(from: profile), 1)
        XCTAssertEqual(existing.mergeExamples(from: profile), 0)
        XCTAssertEqual(existing.id, id)
        XCTAssertEqual(existing.name, "Existing")
    }

    func testMalformedTracesAreRejected() {
        for (find, substitute) in [("handwriting/1", "unknown"), ("9,28,1,7,93,1", "9,28,1"),
                                   ("9,28,1", "9,28,5"), ("false", "true"), ("\"index\":0", "\"index\":1"),
                                   ("\"pen\":6", "\"pen\":20"), ("9,28,1", "9,28")] {
            let input = trace.replacingOccurrences(of: find, with: substitute)
            XCTAssertThrowsError(try TraceReader.decode(Data(input.utf8)))
        }
        XCTAssertThrowsError(try TraceReader.decode(Data(repeating: 32, count: 1_048_577)))
    }

    func testMathCoverageAndReplacingEstimates() throws {
        var profile = InkProfile(name: "Math")
        var glyph = try XCTUnwrap(try TraceReader.decode(Data(trace.utf8)).forms["i"]?.first)
        for digit in "12345678" { XCTAssertTrue(profile.addForm(glyph, for: String(digit))) }
        XCTAssertFalse(profile.ready)
        XCTAssertEqual(ProfileAlphabet.missing(real: profile.realCharacters, mathOnly: true).prefix(2), ["+", "-"])
        glyph.estimated = true
        XCTAssertTrue(profile.addForm(glyph, for: "+"))
        XCTAssertFalse(profile.ready)
        glyph.estimated = false
        XCTAssertTrue(profile.addForm(glyph, for: "+"))
        XCTAssertTrue(profile.addForm(glyph, for: "-"))
        XCTAssertEqual(profile.forms["+"]?.count, 1)
        XCTAssertTrue(profile.mathReady)
        XCTAssertFalse(profile.textReady)
        for ch in "äbcDefgÖ" { XCTAssertTrue(profile.addForm(glyph, for: String(ch))) }
        XCTAssertTrue(profile.textReady)
    }

    func testSetupResumesOnlyAnExplicitPDFTaskAfterEnoughLetters() throws {
        var profile = InkProfile(name: "Probe")
        let sample = try XCTUnwrap(try TraceReader.decode(Data(trace.utf8)).forms["i"]?.first)
        let shared = URL(fileURLWithPath: "/sample/shared.pdf")
        let tasks: [WritingTask] = [.solve([]), .solve([shared]), .convert(nil), .convert(shared)]
        for letter in "abcdefg" { XCTAssertTrue(profile.addForm(sample, for: String(letter))) }
        for task in tasks { XCTAssertNil(profile.resume(task)) }
        XCTAssertTrue(profile.addForm(sample, for: "h"))
        for task in tasks { XCTAssertEqual(profile.resume(task), task) }
        XCTAssertNil(profile.resume(nil), "A standalone setup must not open the PDF picker.")
    }

    func testNoiseAndEdgeDetection() throws {
        var pixels = [UInt8](repeating: 0, count: 96 * 96)
        pixels[1] = 1
        XCTAssertNil(InkMask(width: 96, height: 96, pixels: pixels).sample("l", template: true))
        for y in 18...77 {
            for x in 44...49 { pixels[y * 96 + x] = 1 }
        }
        let clear = try XCTUnwrap(InkMask(width: 96, height: 96, pixels: pixels).sample("l", template: true))
        XCTAssertTrue(clear.included)
        XCTAssertEqual(clear.glyph.height, 100)
        XCTAssertEqual(clear.glyph.strokes.count, 1)
        for y in 0...18 {
            for x in 44...49 { pixels[y * 96 + x] = 1 }
        }
        let cut = try XCTUnwrap(InkMask(width: 96, height: 96, pixels: pixels).sample("l", template: true))
        XCTAssertFalse(cut.included)
        XCTAssertTrue(cut.uncertain)
    }

    func testDistantDotsDoNotShrinkOrLiftBody() throws {
        let points = [[PenPoint(x: 0, y: 40), PenPoint(x: 24, y: 80), PenPoint(x: 50, y: 40)],
                      [PenPoint(x: 12, y: 0)], [PenPoint(x: 40, y: 0)]]
        for ch in ["ä", "ö", "ü"] {
            let glyph = try XCTUnwrap(ProfileGeometry.normalize(points, for: ch))
            XCTAssertEqual(glyph.baseline - glyph.strokes[0][0].y, 74)
            XCTAssertEqual(glyph.strokes[0][1].y, glyph.baseline)
        }
    }

    #if canImport(PDFKit)
    @MainActor func testHandwritingInvitationGrowsWithTextOnPhoneAndTablet() throws {
        for width: CGFloat in [292, 350, 810] {
            var regularHeight: CGFloat = 0
            for size: DynamicTypeSize in [.large, .accessibility3] {
                let invitation = HandwritingInvitation(resume: width == 292, width: width) {}
                    .environment(\.dynamicTypeSize, size)
                    .environment(\.colorScheme, size.isAccessibilitySize ? .dark : .light)
                let host = UIHostingController(rootView: invitation)
                let fitted = host.sizeThatFits(in: CGSize(width: width, height: 3000))
                XCTAssertEqual(fitted.width, width, accuracy: 1)
                XCTAssertGreaterThanOrEqual(fitted.height, 176)
                if size.isAccessibilitySize { XCTAssertGreaterThan(fitted.height, regularHeight) }
                else { regularHeight = fitted.height }
                let renderer = ImageRenderer(content: invitation.frame(width: width))
                let attachment = XCTAttachment(image: try XCTUnwrap(renderer.uiImage))
                attachment.name = "Handwriting-\(Int(width))-\(size.isAccessibilitySize ? "AX" : "Standard")"
                attachment.lifetime = .keepAlways
                add(attachment)
            }
        }
    }

    func testCompactTemplateRoundTripAndDuplicatePageRejection() async throws {
        let (_, access) = try await signedInFixture()
        let data = try ProfileWorkbook.full.pdf(access: access, included: ["a", "s"]) { context, index in
            guard index == 0 else { return }
            context.setStrokeColor(UIColor.black.cgColor)
            context.setLineWidth(2)
            context.move(to: CGPoint(x: 50, y: 138))
            context.addLine(to: CGPoint(x: 73, y: 161))
            context.strokePath()
        }
        let doc = try XCTUnwrap(PDFDocument(data: data))
        XCTAssertEqual(doc.pageCount, 1)
        let samples = try ProfileWorkbook.read(data)
        XCTAssertEqual(samples.map(\.label), ["a"])
        XCTAssertTrue(samples[0].included)
        XCTAssertGreaterThan(samples[0].glyph.strokes[0].count, 2)
        let first = try XCTUnwrap(doc.page(at: 0))
        first.rotation = 90
        let rotated = try XCTUnwrap(doc.dataRepresentation())
        XCTAssertEqual(try ProfileWorkbook.read(rotated).map(\.label), ["a"])
        let duplicate = try XCTUnwrap(first.copy() as? PDFPage)
        doc.insert(duplicate, at: doc.pageCount)
        XCTAssertThrowsError(try ProfileWorkbook.read(XCTUnwrap(doc.dataRepresentation())))
    }

    func testBlankWorkbookCannotProduceAProfile() async throws {
        let (_, access) = try await signedInFixture()
        XCTAssertThrowsError(try ProfileWorkbook.read(ProfileWorkbook.math.pdf(access: access)))
    }
    #endif

    func testCropKeepsWordAndRequiresOptInForIndividualLetters() {
        let w = 96, h = 70
        var pixels = [UInt8](repeating: 255, count: w * h)
        for y in 9...60 {
            for x in 20...25 { pixels[y * w + x] = 0; pixels[y * w + x + 40] = 0 }
        }
        let line = NoteStrip(page: 1, suggestion: "ll", raster: ProfileRaster(width: w, height: h, pixels: pixels))
        let all = line.samples(for: .init(label: "ll"))
        XCTAssertEqual(all.map(\.label), ["ll", "l", "l"])
        XCTAssertEqual(all.map(\.included), [true, false, false])
        let first = line.samples(for: .init(label: "l", right: 0.5))
        XCTAssertEqual(first.map(\.label), ["l"])
        XCTAssertTrue(line.samples(for: .init(label: "123")).isEmpty)
    }
}
