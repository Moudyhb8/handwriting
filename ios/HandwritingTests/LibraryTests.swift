import XCTest
@testable import Handwriting
#if canImport(PDFKit)
import PDFKit
#endif

final class LibraryTests: XCTestCase {
    private let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
    override func tearDownWithError() throws {
        if FileManager.default.fileExists(atPath: folder.path) { try FileManager.default.removeItem(at: folder) }
    }

    func testPersonalLibrariesAreIsolated() async throws {
        let (_, first) = try await signedInFixture()
        let (_, second) = try await signedInFixture()
        let alice = Library.personal(access: first, root: folder)
        let bob = Library.personal(access: second, root: folder)
        let profile = InkProfile(name: "Alice")
        let book = Notebook(title: "Private", profileID: profile.id, hasOriginal: true)
        _ = try await alice.apply(.profile(profile))
        _ = try await alice.apply(.store(book, Data([1])))
        let empty = try await bob.open()
        XCTAssertTrue(empty.profiles.isEmpty && empty.notebooks.isEmpty)
        let hidden = try await bob.read(book)
        XCTAssertNil(hidden)
        _ = try await bob.apply(.store(book, Data([2])))
        let reopened = Library.personal(access: first, root: folder)
        let saved = try await reopened.open()
        XCTAssertEqual(saved.activeID, profile.id)
        let a = try await reopened.read(book)
        let b = try await bob.read(book)
        XCTAssertEqual(a, Data([1]))
        XCTAssertEqual(b, Data([2]))
        let available = try await bob.legacyAvailable()
        XCTAssertFalse(available)
    }

    func testLegacyAdoptionRequiresConsentAndOneOwner() async throws {
        let (_, first) = try await signedInFixture()
        let (_, second) = try await signedInFixture()
        let legacy = Library(access: first, folder: folder)
        let profile = InkProfile(name: "Original")
        let book = Notebook(title: "Before", profileID: profile.id, hasOriginal: true)
        _ = try await legacy.apply(.name("Ada"))
        _ = try await legacy.apply(.profile(profile))
        _ = try await legacy.apply(.store(book, Data([3])))
        let manifest = folder.appendingPathComponent("library.json")
        let original = try Data(contentsOf: manifest)
        let alice = Library.personal(access: first, root: folder)
        let bob = Library.personal(access: second, root: folder)
        let before = try await alice.open()
        XCTAssertTrue(before.name.isEmpty && before.profiles.isEmpty && before.notebooks.isEmpty)
        let offered = try await alice.legacyAvailable()
        XCTAssertTrue(offered)
        let privateBytes = try await alice.read(book)
        XCTAssertNil(privateBytes)
        let adopted = try await alice.adoptLegacy()
        XCTAssertEqual(adopted.name, "Ada")
        XCTAssertEqual(adopted.activeID, profile.id)
        XCTAssertEqual(adopted.notebooks.first?.profileID, profile.id)
        let copied = try await alice.read(book)
        XCTAssertEqual(copied, Data([3]))
        for library in [bob, Library.personal(access: first, root: folder)] {
            let available = try await library.legacyAvailable()
            XCTAssertFalse(available)
            do { _ = try await library.adoptLegacy(); XCTFail("Already claimed") }
            catch AccountFailure.storage {}
        }
        _ = try await alice.apply(.remove(book.id))
        let retained = try await legacy.read(book)
        XCTAssertEqual(retained, Data([3]))
        XCTAssertEqual(try Data(contentsOf: manifest), original)
    }

    func testInterruptedAdoptionCanResumeForSameAccount() async throws {
        let (_, first) = try await signedInFixture()
        let (_, second) = try await signedInFixture()
        let legacy = Library(access: first, folder: folder)
        let book = Notebook(title: "A", hasOriginal: true)
        let missing = Notebook(title: "B", hasOriginal: true)
        _ = try await legacy.apply(.store(book, Data([1])))
        _ = try await legacy.apply(.store(missing, Data([2])))
        let pdf = folder.appendingPathComponent(missing.id.uuidString + ".pdf")
        try FileManager.default.removeItem(at: pdf)
        let alice = Library.personal(access: first, root: folder)
        let bob = Library.personal(access: second, root: folder)
        do { _ = try await alice.adoptLegacy(); XCTFail("Missing PDF accepted") }
        catch CocoaError.fileReadNoSuchFile {}
        let before = try await alice.open()
        XCTAssertTrue(before.notebooks.isEmpty)
        let withheld = try await alice.read(book)
        XCTAssertNil(withheld)
        let available = try await bob.legacyAvailable()
        XCTAssertFalse(available)
        try Data([2]).write(to: pdf)
        let reopened = Library.personal(access: first, root: folder)
        let retry = try await reopened.legacyAvailable()
        XCTAssertTrue(retry)
        let adopted = try await reopened.adoptLegacy()
        XCTAssertEqual(adopted.notebooks.map(\.id), [book.id, missing.id])
        let restored = try await reopened.read(missing)
        XCTAssertEqual(restored, Data([2]))
    }

    func testLegacyAdoptionPreservesCurrentLibrary() async throws {
        let (_, access) = try await signedInFixture()
        let old = Library(access: access, folder: folder)
        let personal = Library.personal(access: access, root: folder)
        let otherWindow = Library.personal(access: access, root: folder)
        var profile = InkProfile(name: "Old")
        var book = Notebook(title: "Old", profileID: profile.id, hasOriginal: true)
        _ = try await old.apply(.profile(profile))
        _ = try await old.apply(.store(book, Data([1])))
        profile.name = "Current"
        book.title = "Current"
        _ = try await personal.apply(.name("Current"))
        _ = try await personal.apply(.profile(profile))
        _ = try await personal.apply(.store(book, Data([2])))
        _ = try await otherWindow.open()
        let merged = try await personal.adoptLegacy()
        XCTAssertEqual(merged.name, "Current")
        XCTAssertEqual(merged.active?.name, "Current")
        let copy = try XCTUnwrap(merged.notebooks.first { $0.title == "Old" })
        XCTAssertNotEqual(copy.id, book.id)
        XCTAssertNotEqual(copy.profileID, profile.id)
        XCTAssertEqual(copy.profileID, merged.profiles.first { $0.name == "Old" }?.id)
        let oldData = try await personal.read(copy)
        let newData = try await personal.read(book)
        XCTAssertEqual(oldData, Data([1]))
        XCTAssertEqual(newData, Data([2]))
        let later = try await otherWindow.apply(.name("Updated"))
        XCTAssertEqual(later.notebooks.count, 2)
        let available = try await otherWindow.legacyAvailable()
        XCTAssertFalse(available)
    }

    func testSignedOutCannotAdoptLegacy() async throws {
        let (account, access) = try await signedInFixture()
        _ = try await Library(access: access, folder: folder).apply(.name("Ada"))
        let personal = Library.personal(access: access, root: folder)
        try await account.perform(.signOut)
        do { _ = try await personal.legacyAvailable(); XCTFail("Checked while signed out") }
        catch AccountFailure.expired {}
        do { _ = try await personal.adoptLegacy(); XCTFail("Claimed while signed out") }
        catch AccountFailure.expired {}
        let (_, other) = try await signedInFixture()
        let eligible = try await Library.personal(access: other, root: folder).legacyAvailable()
        XCTAssertTrue(eligible)
    }

    func testReopenDuplicateAndDeleteIndependently() async throws {
        let (_, access) = try await signedInFixture()
        let store = Library(access: access, folder: folder)
        var profile = InkProfile(name: "Probe")
        profile.forms["a"] = [try XCTUnwrap(InkDesign(profile).variants["a"]?.first)]
        _ = try await store.apply(.profile(profile))
        var book = Notebook(title: "Deutsch", profileID: profile.id, hasOriginal: true)
        book.style.paper = .lined
        book.style.scale = 0.9
        let input = Data("Synthetic fixture".utf8)
        _ = try await store.apply(.store(book, input))
        let copyState = try await store.apply(.duplicate(book.id, "Zweite Fassung"))
        let copy = try XCTUnwrap(copyState.notebooks.first { $0.id != book.id })
        XCTAssertEqual(copy.style, book.style)
        _ = try await store.apply(.remove(book.id))
        _ = try await store.apply(.rename(copy.id, " Übersicht "))
        let reopened = Library(access: access, folder: folder)
        let archive = try await reopened.open()
        XCTAssertEqual(archive.notebooks.map(\.title), ["Übersicht"])
        XCTAssertEqual(archive.active?.forms, profile.forms)
        let read = try await reopened.read(copy)
        XCTAssertEqual(read, input)
        let kept = try await reopened.apply(.removeProfile(profile.id))
        XCTAssertNil(kept.active)
        XCTAssertNil(kept.notebooks.first?.profileID)
        let original = try await reopened.read(copy)
        XCTAssertEqual(original, input)
    }

    func testInvalidWritesPreserveStateAndDamagedIndexIsNeverReplaced() async throws {
        let (_, access) = try await signedInFixture()
        let store = Library(access: access, folder: folder)
        _ = try await store.apply(.name("Ada"))
        for change in [LibraryChange.name(String(repeating: "x", count: 31)),
                       .store(Notebook(title: "Bad\nTitle"), nil),
                       .store(Notebook(title: "Empty", hasOriginal: true), Data())] {
            do {
                _ = try await store.apply(change)
                XCTFail("Accepted invalid input")
            } catch {}
        }
        let snapshot = try await Library(access: access, folder: folder).open()
        XCTAssertEqual(snapshot.name, "Ada")
        XCTAssertTrue(snapshot.notebooks.isEmpty)
        let url = folder.appendingPathComponent("library.json")
        let bytes = Data("Unreadable index".utf8)
        try bytes.write(to: url)
        do {
            _ = try await Library(access: access, folder: folder).apply(.name("Bob"))
            XCTFail("Overwrote damaged library")
        } catch {}
        XCTAssertEqual(try Data(contentsOf: url), bytes)
    }

    func testOrderingAndSearch() {
        let first = Notebook(title: "Text 10", modified: Date(timeIntervalSince1970: 0))
        let second = Notebook(title: "Text 2", modified: Date(timeIntervalSince1970: 5))
        let third = Notebook(title: "Mathe", modified: Date(timeIntervalSince1970: 10))
        let all = [first, third, second]
        XCTAssertEqual(Notebook.filtered(all), [third, second, first])
        XCTAssertEqual(Notebook.filtered(all, order: .oldest), [first, second, third])
        XCTAssertEqual(Notebook.filtered(all, search: " TEXT ", order: .title), [second, first])
    }

    func testSolutionFlowsThroughPersonalInkAndReopens() async throws {
        let (_, access) = try await signedInFixture()
        let store = Library(access: access, folder: folder)
        let page = HomeworkPageText(number: 1, embedded: "1. 12 + 8 =\n2. 36 / 4 =")
        let text = try HomeworkSheet(pages: [page], english: false).output(withSteps: false)
        var profile = InkProfile(name: "Demo")
        let shapes = try InkDesign(profile)
        for ch in "abcdeghi" {
            var form = try XCTUnwrap(shapes.variants[String(ch)]?.first)
            form.estimated = false
            profile.addForm(form, for: String(ch))
        }
        XCTAssertTrue(profile.textReady)
        _ = try await store.apply(.profile(profile))
        var book = Notebook(title: "Mathe", profileID: profile.id, text: text, solution: true)
        book.style.original = false
        _ = try await store.apply(.store(book, nil))
        let restored = try await Library(access: access, folder: folder).open()
        var ink = try InkComposer(profile: XCTUnwrap(restored.active), style: book.style)
        let marks = try ink.compose(XCTUnwrap(restored.notebooks.first?.text))
        XCTAssertTrue(marks.contains { $0.label == "ö" })
        XCTAssertTrue(marks.contains { $0.label == "9" })
        XCTAssertTrue(ink.missing.isEmpty)
    }

    #if canImport(PDFKit)
    func testAndroidWaterCycleFilesEndToEnd() async throws {
        let (_, access) = try await signedInFixture()
        func input(_ name: String) throws -> Data {
            let url = try XCTUnwrap(Bundle(for: LibraryTests.self).url(forResource: name, withExtension: "pdf"))
            return try Data(contentsOf: url)
        }
        var profile = InkProfile(name: "V13")
        for sample in ["B-Start", "C-Ergaenzen"] {
            for entry in try ProfileWorkbook.read(input(sample)) where entry.included {
                profile.addForm(entry.glyph, for: entry.label)
            }
        }
        XCTAssertTrue(profile.textReady)
        let source = try input("positions")
        let book = Notebook(title: "Wasserkreislauf", profileID: profile.id, hasOriginal: true)
        let library = Library(access: access, folder: folder)
        _ = try await library.apply(.profile(profile))
        _ = try await library.apply(.store(book, source))
        let reopened = Library(access: access, folder: folder)
        let archive = try await reopened.open()
        let stored = try await reopened.read(book)
        let result = try WritingEngine.render(access: access, pdf: stored, text: "", profile: XCTUnwrap(archive.active), style: book.style)
        XCTAssertEqual(result.pageCount, 2)
        XCTAssertTrue(result.text.contains("erwärmt"))
        XCTAssertEqual(result.coverage.total, 653)
        XCTAssertGreaterThan(result.coverage.own, 0)
        XCTAssertTrue(result.missing.isEmpty)
        XCTAssertTrue(result.unchanged.isEmpty)
        XCTAssertFalse(result.overflow)
        let converted = try XCTUnwrap(PDFDocument(data: result.data))
        let original = try XCTUnwrap(PDFDocument(data: source))
        for index in 0..<2 {
            XCTAssertEqual(converted.page(at: index)?.bounds(for: .mediaBox), original.page(at: index)?.bounds(for: .mediaBox))
        }
        let file = XCTAttachment(data: result.data, uniformTypeIdentifier: "com.adobe.pdf")
        file.name = "Wasserkreislauf-iOS.pdf"
        file.lifetime = .keepAlways
        add(file)
    }
    #endif
}
