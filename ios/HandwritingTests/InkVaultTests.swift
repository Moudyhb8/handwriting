import XCTest
@testable import Handwriting

final class InkVaultTests: XCTestCase {
    func testSharedFlowContract() throws {
        #if os(Linux)
        let url = URL(fileURLWithPath: "HandwritingTests/Fixtures/Flow-v1.json")
        #else
        let url = try XCTUnwrap(Bundle(for: InkVaultTests.self).url(forResource: "Flow-v1", withExtension: "json"))
        #endif
        let json = try XCTUnwrap(JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any])
        func bytes(_ key: String) throws -> Data {
            try JSONSerialization.data(withJSONObject: XCTUnwrap(json[key]))
        }
        let owner = try XCTUnwrap(UUID(uuidString: "00000000-0000-0000-0000-000000000001"))
        let state = try AccountIndex.decode(bytes("state"), for: owner)
        XCTAssertEqual(state.cursor, 3)
        XCTAssertThrowsError(try AccountIndex.decode(bytes("wrongOwner"), for: owner))
        XCTAssertThrowsError(try AccountIndex.decode(bytes("duplicate"), for: owner))
        let ink = try InkSnapshot.restore(name: "Vorlage", payload: XCTUnwrap(json["ink"] as? String))
        XCTAssertEqual(ink.letterCount, 8)
        XCTAssertFalse(ink.realCharacters.contains("z"))
        let book = try AccountNote.decode(bytes("note"), item: state.items[0])
        XCTAssertEqual(book.profileID, state.active)
        XCTAssertEqual(book.style.seed, -9223372036854775807)
        XCTAssertEqual(book.style.paper, .lined)
        XCTAssertTrue(JSONSerialization.isValidJSONObject(try AccountNote.content(book, revision: 5)))
        XCTAssertEqual(try AccountNote.content(book, revision: 5)["profileRevision"] as? Int, 1)
        var source=book
        source.solution=true
        source.structuredText=book.text
        source.solutionStructure=try JSONSerialization.data(withJSONObject:[
            "documentId":book.id.uuidString, "cloudRunId":book.id.uuidString,
            "exercises":[["exerciseId":"b","recognizedQuestion":"12 km","finalResult":"30 km/h"]]
        ] as [String:Any])
        let target=UUID()
        let copy=try AccountNote.independent(source,id:target,title:"Kopie")
        XCTAssertEqual(copy,try AccountNote.independent(source,id:target,title:"Kopie"))
        XCTAssertEqual(copy.profileRevision,source.profileRevision)
        XCTAssertEqual(copy.style,source.style)
        XCTAssertEqual(try ReviewBlock.blocks(copy).first?.answer,"30 km/h")
        XCTAssertEqual(try ReviewBlock.blocks(source).first?.answer,"30 km/h")
        XCTAssertThrowsError(try AccountNote.independent(source,id:source.id,title:"Gleich"))
        XCTAssertThrowsError(try AccountNote.independent(source,id:target,title:" "))
        source.hasOriginal=true
        XCTAssertThrowsError(try AccountNote.independent(source,id:target,title:"Hintergrund"))
    }

    func testReviewProfileCanBeUsedAfterTransfer() throws {
        #if os(Linux)
        let url = URL(fileURLWithPath: "HandwritingTests/Fixtures/Review-16.json")
        #else
        let url = try XCTUnwrap(Bundle(for: InkVaultTests.self).url(forResource: "Review-16", withExtension: "json"))
        #endif
        let ink = try TraceReader.decode(Data(contentsOf: url))
        let restored = try InkSnapshot.restore(name: ink.name, payload: InkSnapshot(ink).encoded())
        XCTAssertTrue(restored.textReady)
        XCTAssertEqual(restored.letterCount, 10)
        XCTAssertEqual(restored.forms, ink.forms)
        var writer = try InkComposer(profile: restored, style: PageStyle())
        _ = try writer.compose("abendlicht")
        XCTAssertEqual(writer.coverage.own, 10)
        XCTAssertTrue(writer.missing.isEmpty)
    }

    private let transport = AccountReplies()
    private let store = AccountMemory()
    private let email = "ink@example.invalid"
    private let user = UUID()
    private var grant: AccountAPI.Object {
        ["access_token": UUID().uuidString, "refresh_token": UUID().uuidString, "expires_in": 600,
         "user": ["id": user.uuidString, "email": email, "email_confirmed_at": "2026-01-02T03:04:05Z"]]
    }
    private var profile: InkProfile {
        var ink = InkProfile(name: "Probe Ä")
        ink.addForm(InkGlyph(strokes: [[PenPoint(x: 0, y: 1), PenPoint(x: 3, y: 6)]],
                             width: 3, height: 6, baseline: 5), for: "ä")
        return ink
    }

    @MainActor private func account() async throws -> (AccountService, StudioAccess) {
        let config = try XCTUnwrap(AccountConfiguration(url: "https://example.invalid", key: "sb_publishable_invalid_example"))
        let service = AccountService(api: AccountAPI(config: config, transport: transport), store: store,
                                     proof: { fatalError() })
        transport.queue = [(200, grant)]
        try await service.perform(.signIn(email, UUID().uuidString))
        return (service, try XCTUnwrap(service.access))
    }

    @MainActor func testSnapshotsContainOnlyChosenInk() async throws {
        let (service, login) = try await account()
        XCTAssertEqual(transport.sent.count, 1)
        let ink = profile
        let key = UUID()
        transport.queue = [(200, ["id": key.uuidString])]
        try await service.saveInk(ink, access: login)
        let request = try XCTUnwrap(transport.sent.last)
        XCTAssertEqual(request.url?.path, "/rest/v1/rpc/hw_ink_save")
        XCTAssertEqual(request.httpMethod, "POST")
        XCTAssertEqual(request.value(forHTTPHeaderField: "Cache-Control"), "no-store")
        XCTAssertTrue(request.value(forHTTPHeaderField: "Authorization")?.hasPrefix("Bearer ") == true)
        let body = try XCTUnwrap(try JSONSerialization.jsonObject(with: XCTUnwrap(request.httpBody)) as? [String: String])
        XCTAssertEqual(Set(body.keys), ["p_name", "p_payload"])
        XCTAssertEqual(body["p_name"], ink.name)
        let payload = try XCTUnwrap(body["p_payload"])
        let data = try XCTUnwrap(Data(base64Encoded: payload))
        let copy = try XCTUnwrap(try JSONSerialization.jsonObject(with: data) as? AccountAPI.Object)
        XCTAssertEqual(Set(copy.keys), ["version", "forms", "slant", "gap", "space"])
        let row: AccountAPI.Object = ["id": key.uuidString, "name": ink.name, "created_at": "2026-12-31T12:01:02.321123+00:00"]
        transport.queue = [(200, ["items": [row]]), (200, ["id": key.uuidString, "payload": payload]), (200, ["deleted": true])]
        let rows = try await service.listInk(access: login)
        let item = try XCTUnwrap(rows.first)
        XCTAssertEqual(item.id, key)
        let restored = try await service.restoreInk(item, access: login)
        XCTAssertNotEqual(restored.id, ink.id)
        XCTAssertEqual(restored.forms, ink.forms)
        try await service.deleteInk(item, access: login)
        XCTAssertTrue(transport.queue.isEmpty)
    }

    func testInvalidMeasurementsAndUnsupportedSnapshots() throws {
        var ink = profile
        ink.forms["ä"]![0].strokes[0][0].x = 9000
        XCTAssertThrowsError(try InkSnapshot(ink).encoded())
        ink = profile
        ink.forms["ä"]![0].strokes[0] = Array(repeating: PenPoint(x: 1, y: 1), count: 60_001)
        XCTAssertThrowsError(try InkSnapshot(ink).encoded())
        XCTAssertThrowsError(try InkSnapshot.restore(name: "X", payload: "bad!"))
        let valid = try InkSnapshot(profile).encoded()
        XCTAssertThrowsError(try InkSnapshot.restore(name: "  ", payload: valid))
        var state = try XCTUnwrap(try JSONSerialization.jsonObject(with: XCTUnwrap(Data(base64Encoded: valid))) as? AccountAPI.Object)
        state["version"] = 100
        let future = try JSONSerialization.data(withJSONObject: state).base64EncodedString()
        XCTAssertThrowsError(try InkSnapshot.restore(name: "X", payload: future))
    }

    @MainActor func testRejectedAndIncompleteOperations() async throws {
        let (service, login) = try await account()
        transport.queue = [(403, [:]), (409, [:]), (404, ["code": "PT404"]), (404, ["code": "PGRST202"]),
                           (200, ["id": UUID().uuidString, "payload": try InkSnapshot(profile).encoded()])]
        let entry = SavedInk(id: UUID(), name: "Test", createdAt: Date())
        do { _ = try await service.listInk(access: login); XCTFail() } catch InkVaultFailure.expired {}
        do { try await service.saveInk(profile, access: login); XCTFail() } catch InkVaultFailure.full {}
        do { try await service.deleteInk(entry, access: login); XCTFail() } catch InkVaultFailure.missing {}
        do { _ = try await service.listInk(access: login); XCTFail() } catch InkVaultFailure.unavailable {}
        do { _ = try await service.restoreInk(entry, access: login); XCTFail() } catch InkVaultFailure.invalid {}
        XCTAssertTrue(transport.queue.isEmpty)
    }

    @MainActor func testLogoutDuringDownloadAndStaleUpload() async throws {
        let (service, login) = try await account()
        let entry = SavedInk(id: UUID(), name: "Test", createdAt: Date())
        transport.queue = [(200, ["id": entry.id.uuidString, "payload": try InkSnapshot(profile).encoded()]),
                           (204, [:]), (200, grant)]
        transport.beforeReply = { [weak service] request in
            if request.url?.path.hasSuffix("/hw_ink_get") == true {
                try await service?.perform(.signOut)
            }
        }
        do { _ = try await service.restoreInk(entry, access: login); XCTFail() } catch InkVaultFailure.expired {}
        XCTAssertFalse(login.valid)
        try await service.perform(.signIn(email, UUID().uuidString))
        XCTAssertTrue(service.access?.valid == true)
        let count = transport.sent.count
        do { try await service.saveInk(profile, access: login); XCTFail() } catch InkVaultFailure.expired {}
        do { try await service.deleteInk(entry, access: login); XCTFail() } catch InkVaultFailure.expired {}
        XCTAssertEqual(transport.sent.count, count)
    }
}
