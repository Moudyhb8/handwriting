import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif
import XCTest
@testable import Handwriting
#if canImport(Security) && canImport(CryptoKit)
import Security
import CryptoKit
#endif

final class AccountMemory: AccountStore {
    var state = AccountState()
    var blocked = false
    func load() throws -> AccountState { state }
    func save(_ value: AccountState) throws {
        if blocked { throw AccountFailure.storage }
        state = value
    }
}

final class AccountReplies: AccountTransport {
    var queue: [(Int, AccountAPI.Object)] = []
    var sent: [URLRequest] = []
    var beforeReply: ((URLRequest) async throws -> Void)?

    func send(_ request: URLRequest) async throws -> (Int, Data) {
        sent.append(request)
        guard !queue.isEmpty else { throw URLError(.notConnectedToInternet) }
        let (status, data) = queue.removeFirst()
        try await beforeReply?(request)
        return (status, try JSONSerialization.data(withJSONObject: data))
    }
}

// Test-only successful transport. The app contains no fixture that issues StudioAccess.
@MainActor func signedInFixture() async throws -> (AccountService, StudioAccess) {
    let address = "writer@example.invalid"
    let transport = AccountReplies()
    transport.queue = [(200, [
        "user": ["id": UUID().uuidString, "email": address, "email_confirmed_at": "2026-01-01T10:00:00Z"],
        "access_token": UUID().uuidString, "refresh_token": UUID().uuidString, "expires_in": 3600
    ])]
    let config = try XCTUnwrap(AccountConfiguration(url: "https://example.invalid", key: "sb_publishable_invalid_example"))
    let service = AccountService(api: AccountAPI(config: config, transport: transport), store: AccountMemory(),
                                 proof: { AccountProof(verifier: UUID().uuidString, challenge: UUID().uuidString) })
    try await service.perform(.signIn(address, UUID().uuidString))
    return (service, try XCTUnwrap(service.access))
}

final class AccountTests: XCTestCase {
    private let config = AccountConfiguration(url: "https://example.invalid", key: "sb_publishable_invalid_example")!
    private let email = "test@example.invalid"
    private let owner = UUID()
    private let clock = Date()
    private let memory = AccountMemory()
    private let replies = AccountReplies()

    private var user: AccountAPI.Object {
        ["id": owner.uuidString, "email": email, "email_confirmed_at": "2026-01-01T10:00:00Z",
         "is_anonymous": false, "user_metadata": ["display_name": "A"]]
    }
    private var grant: AccountAPI.Object {
        ["access_token": UUID().uuidString, "refresh_token": UUID().uuidString, "expires_in": 3600, "user": user]
    }
    @MainActor private func client() -> AccountService {
        let now = clock
        return AccountService(api: AccountAPI(config: config, transport: replies), store: memory,
                              proof: { AccountProof(verifier: UUID().uuidString, challenge: UUID().uuidString) },
                              now: { now })
    }

    @MainActor func testWorksheetOnlySendsSelection() async throws {
        memory.state.session = try AccountAPI.session(grant,now:clock)
        let account = client()
        let id = UUID()
        let exercise: AccountAPI.Object = ["exerciseId":"b","recognizedQuestion":"12 km in 24 min",
            "sourcePage":2,"table":[],"steps":[["explanation":"24 min = 0,4 h"]],"finalResult":"30 km/h"]
        let result: AccountAPI.Object = ["documentId":id.uuidString,"cloudRunId":id.uuidString,"exercises":[exercise]]
        replies.queue = [(200,user),(200,result)]
        try await account.perform(.restore)
        let access = try XCTUnwrap(account.access)
        let page = Data([255,216,255,1,2,3,255,217])
        let operation = UUID()
        let book = try await account.solve([2:page],english:false,resultsOnly:false,operation:operation,access:access)
        XCTAssertEqual(book.id,id)
        XCTAssertTrue(book.text.contains("30 km/h"))
        XCTAssertEqual(replies.sent.count,2)
        let request = try XCTUnwrap(replies.sent.last)
        XCTAssertEqual(request.url?.path,"/functions/v1/ai-solve")
        XCTAssertEqual(request.value(forHTTPHeaderField:"Idempotency-Key"),operation.uuidString.lowercased())
        let input = try XCTUnwrap(JSONSerialization.jsonObject(with:XCTUnwrap(request.httpBody)) as? AccountAPI.Object)
        XCTAssertEqual(Set(input.keys),["action","answerMode","language","pages"])
        let pages = try XCTUnwrap(input["pages"] as? [AccountAPI.Object])
        XCTAssertEqual(pages.count,1)
        XCTAssertEqual(pages.first?["number"] as? Int,2)
        XCTAssertEqual(pages.first?["image"] as? String,page.base64EncodedString())
        let raw = try JSONSerialization.data(withJSONObject:result)
        XCTAssertThrowsError(try WorksheetReply.notebook(raw,pages:[1],english:false))
        do {
            _ = try await account.solve([7:page],english:false,resultsOnly:false,operation:operation,access:access)
            XCTFail("Unselected page accepted")
        } catch SyncFailure.unsupported {}
        XCTAssertEqual(replies.sent.count,2)
    }

    @MainActor func testSingleExerciseReview() async throws {
        memory.state.session = try AccountAPI.session(grant,now:clock)
        let account = client()
        let id = UUID()
        let values = ["08:28","30 km/h","08:37"]
        let exercises: [AccountAPI.Object] = ["a","b","c"].enumerated().map { n,label in
            ["exerciseId":label,"sourcePage":1,"recognizedQuestion":"Question \(n)","steps":[],"table":[],
             "finalResult":values[n]]
        }
        let source:AccountAPI.Object = ["documentId":id.uuidString,"cloudRunId":id.uuidString,"exercises":exercises]
        let book = try WorksheetReply.notebook(JSONSerialization.data(withJSONObject:source),pages:[1],english:false)
        let block = try ReviewBlock.blocks(book)[1]
        var raw:AccountAPI.Object = ["documentId":id.uuidString,"baseRevision":1,"runId":UUID().uuidString,
            "kind":"explanation","taskId":"1/b","reason":"24 / 60 = 0,4","steps":[],"answer":""]
        replies.queue = [(200,user),(200,raw)]
        try await account.perform(.restore)
        let access = try XCTUnwrap(account.access)
        func send(_ revise: Bool, _ consent: Bool) async throws -> ReviewReply {
            try await account.review(book,revision:1,block:block,instruction:"Dreisatz",revise:revise,
                                     english:false,operation:UUID(),consent:consent,access:access)
        }
        do { _ = try await send(false,false); XCTFail("Missing consent") } catch SyncFailure.unsupported {}
        XCTAssertEqual(replies.sent.count,1)
        let explanation = try await send(false,true)
        XCTAssertFalse(book.text.contains("24 / 60"))
        XCTAssertTrue(try explanation.preview(book,revision:1,block:block).text.contains("24 / 60"))
        raw["kind"]="proposal"
        raw["steps"]=["24 min = 12 km","1 min = 0,5 km","60 min = 30 km"]
        raw["answer"]="30 km/h"
        replies.queue=[(200,raw)]
        let proposal = try await send(true,true)
        let result = try proposal.preview(book,revision:1,block:block)
        XCTAssertTrue(result.text.hasPrefix("a)  08:28\nb)  24 min"))
        XCTAssertTrue(result.text.hasSuffix("c)  08:37\nKI-Lernhilfe"))
        XCTAssertEqual(try ReviewBlock.blocks(result).map(\.answer),values)
        XCTAssertThrowsError(try proposal.preview(book,revision:2,block:block))
        XCTAssertThrowsError(try proposal.preview(book,revision:1,block:ReviewBlock.blocks(book)[0]))
        let sent=try XCTUnwrap(replies.sent.last?.httpBody)
        let body=try XCTUnwrap(JSONSerialization.jsonObject(with:sent) as? AccountAPI.Object)
        XCTAssertEqual(Set(body.keys),["action","language","consent","documentId","baseRevision","taskId","instruction"])
        XCTAssertEqual(replies.sent.count,3)
    }

    func testPasswordAndAddress() {
        XCTAssertFalse(AccountRules.validPassword(String(repeating: "🙂", count: 7)))
        XCTAssertTrue(AccountRules.validPassword(String(repeating: "🙂", count: 18)))
        XCTAssertFalse(AccountRules.validPassword(String(repeating: "🙂", count: 18) + "x"))
        XCTAssertTrue(AccountRules.validPassword(" 123456 "))
        XCTAssertEqual(AccountRules.address("  \(email)\n"), email)
        for invalid in ["", "a@b", "a@@b.de", "a b@b.de", "a@b..de", "a@b."] {
            XCTAssertFalse(AccountRules.validEmail(invalid))
        }
    }

    func testConfigurationAndCallback() throws {
        for url in ["http://example.invalid", "https://user@example.invalid", "https://example.invalid/rest",
                    "https://example.invalid?tenant=1", "https://example.invalid/#foo"] {
            XCTAssertNil(AccountConfiguration(url: url, key: config.publishableKey))
        }
        XCTAssertNil(AccountConfiguration(url: config.origin.absoluteString, key: "invalid"))
        let valid = config.redirect(.confirm)
        XCTAssertEqual(try config.code(URL(string: valid + "?code=unit")!, for: .confirm), "unit")
        for raw in [valid + "?code=a&code=b", valid + "?code=a#message=something",
                    valid + "/?code=a", valid + "?code=a&other=value", valid + "?code=",
                    config.redirect(.reset) + "?code=a", "wrong://callback/confirm?code=a",
                    "\(config.scheme)://callback:80/confirm?code=a",
                    "\(config.scheme)://user@callback/confirm?code=a"] {
            XCTAssertThrowsError(try config.code(URL(string: raw)!, for: .confirm))
        }
        let notice = config.redirect(.email) + "?message=first#message=first&"
        XCTAssertTrue(config.isFirstEmailNotice(URL(string: notice)!))
        XCTAssertFalse(config.isFirstEmailNotice(URL(string: config.redirect(.email) + "#message=first&code=x")!))
    }

    func testOnlyVerifiedIdentity() throws {
        XCTAssertEqual(try AccountAPI.identity(user).id, owner)
        XCTAssertThrowsError(try AccountAPI.identity(user, matching: UUID()))
        for value in ["", "not-a-date"] {
            var data = user
            data["email_confirmed_at"] = value
            data["user_metadata"] = ["email_confirmed_at": "2026-01-01T10:00:00Z"]
            XCTAssertThrowsError(try AccountAPI.identity(data))
        }
        var anonymous = user
        anonymous["is_anonymous"] = true
        XCTAssertThrowsError(try AccountAPI.identity(anonymous))
    }

    @MainActor func testRegistrationAndResend() async throws {
        let account = client()
        let password = " " + UUID().uuidString + " "
        replies.queue = [(200, [:])]
        try await account.perform(.signUp(" \(email) ", password, "", "de"))
        XCTAssertNil(account.access)
        XCTAssertNil(memory.state.session)
        XCTAssertEqual(memory.state.link?.purpose, .confirm)
        let data = try JSONEncoder().encode(memory.state)
        XCTAssertNil(data.range(of: Data(password.utf8)))
        let sent = try XCTUnwrap(replies.sent.first)
        let body = try JSONSerialization.jsonObject(with: XCTUnwrap(sent.httpBody)) as? AccountAPI.Object
        XCTAssertTrue(body?["password"] as? String == password)
        XCTAssertEqual(body?["code_challenge_method"] as? String, "s256")
        XCTAssertNil(body?["code_verifier"])
        do { try await account.perform(.resend(email)); XCTFail("No cooldown") }
        catch AccountFailure.rate {}
        XCTAssertEqual(replies.sent.count, 1)
    }

    @MainActor func testInterruptedVerification() async throws {
        let account = client()
        replies.queue = [(200, [:]), (200, grant)]
        try await account.perform(.resend(email))
        let url = URL(string: config.redirect(.confirm) + "?code=unit")!
        do { try await account.perform(.callback(url)); XCTFail("No verification") }
        catch AccountFailure.offline {}
        XCTAssertNil(account.state.session)
        XCTAssertNotNil(memory.state.link?.candidate)
        XCTAssertNil(account.access)
        let reopened = client()
        replies.queue = [(200, user)]
        try await reopened.perform(.restore)
        XCTAssertNil(memory.state.link)
        XCTAssertEqual(reopened.state.session?.user.id, owner)
        XCTAssertTrue(reopened.access?.valid == true)
        do { try await reopened.perform(.callback(url)); XCTFail("Replay allowed") }
        catch AccountFailure.link {}
        XCTAssertEqual(replies.sent.filter { $0.url?.path == "/auth/v1/token" }.count, 1)
    }

    @MainActor func testRecoveryNeverRotates() async throws {
        memory.state.session = try AccountAPI.session(grant, now: clock.addingTimeInterval(-3601), recovery: true)
        let account = client()
        do { try await account.perform(.restore); XCTFail("Recovery still active") }
        catch AccountFailure.expired {}
        XCTAssertNil(memory.state.session)
        XCTAssertTrue(replies.sent.isEmpty)
    }

    @MainActor func testStoredSessionCannotUnlockOffline() async throws {
        memory.state.session = try AccountAPI.session(grant, now: clock)
        let account = client()
        do { try await account.perform(.restore); XCTFail("Unverified restore") }
        catch AccountFailure.offline {}
        XCTAssertNil(account.access)
        XCTAssertNotNil(memory.state.session)
        try await account.perform(.cancelPending)
        XCTAssertNil(account.access)
        replies.queue = [(200, user)]
        try await account.perform(.restore)
        let permission = try XCTUnwrap(account.access)
        try permission.check()
        do { try await account.perform(.restore); XCTFail("Expected outage") }
        catch AccountFailure.offline {}
        XCTAssertThrowsError(try permission.check())
        XCTAssertNil(account.access)
        XCTAssertNotNil(memory.state.session)
        replies.queue = [(200, user)]
        try await account.perform(.restore)
        let restored = try XCTUnwrap(account.access)
        XCTAssertFalse(restored === permission)
        XCTAssertThrowsError(try permission.check())
        try restored.check()
        replies.queue = [(401, [:])]
        do { try await account.perform(.restore); XCTFail("Session revoked") }
        catch AccountFailure.expired {}
        XCTAssertNil(account.access)
        XCTAssertThrowsError(try permission.check())
    }

    @MainActor func testAccessExpiresWithoutAnotherRequest() async throws {
        var short = grant
        short["expires_in"] = 1
        let account = client()
        replies.queue = [(200, short)]
        try await account.perform(.signIn(email, UUID().uuidString))
        let permission = try XCTUnwrap(account.access)
        try permission.check()
        try await Task.sleep(for: .milliseconds(1100))
        XCTAssertThrowsError(try permission.check())
        XCTAssertEqual(replies.sent.count, 1)
        var delayed = grant
        delayed["expires_at"] = Int(clock.timeIntervalSince1970) - 1
        XCTAssertThrowsError(try AccountAPI.session(delayed, now: clock))
    }

    @MainActor func testDeniedUserCheckLocksStudio() async throws {
        for code in [400, 403, 404] {
            let account = client()
            replies.queue = [(200, grant), (code, ["error_code": "user_not_found"])]
            try await account.perform(.signIn(email, UUID().uuidString))
            let permission = try XCTUnwrap(account.access)
            do { try await account.perform(.restore); XCTFail("Denied identity accepted") }
            catch AccountFailure.expired {}
            XCTAssertThrowsError(try permission.check())
            XCTAssertNil(account.access)
            XCTAssertNil(memory.state.session)
        }
    }

    @MainActor func testRecoveryCannotOpenStudio() async throws {
        let account = client()
        replies.queue = [(200, [:]), (200, grant), (200, user), (200, user), (200, user), (204, [:])]
        try await account.perform(.forgot(email))
        try await account.perform(.callback(URL(string: config.redirect(.reset) + "?code=unit")!))
        XCTAssertTrue(account.state.session?.recovery == true)
        XCTAssertNil(account.access)
        try await account.perform(.restore)
        XCTAssertNil(account.access)
        try await account.perform(.reset(UUID().uuidString))
        XCTAssertNil(account.access)
        XCTAssertNil(memory.state.session)
    }

    @MainActor func testLogoutPermanentlyClosesOldLibraryAndExports() async throws {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: folder) }
        let account = client()
        replies.queue = [(200, grant), (204, [:]), (200, grant)]
        try await account.perform(.signIn(email, UUID().uuidString))
        let before = try XCTUnwrap(account.access)
        let library = Library(access: before, folder: folder)
        let book = Notebook(title: "Private", hasOriginal: true)
        _ = try await library.apply(.store(book, Data([1])))
        try await account.perform(.signOut)
        XCTAssertNil(account.access)
        do { _ = try await library.open(); XCTFail("Cached library exposed") }
        catch AccountFailure.expired {}
        do { _ = try await library.read(book); XCTFail("PDF exposed") }
        catch AccountFailure.expired {}
        do { _ = try await library.apply(.remove(book.id)); XCTFail("Mutation allowed") }
        catch AccountFailure.expired {}
        try await account.perform(.signIn(email, UUID().uuidString))
        let after = try XCTUnwrap(account.access)
        XCTAssertNotEqual(after.id, before.id)
        XCTAssertThrowsError(try before.check())
        let documents = try await Library(access: after, folder: folder).open()
        XCTAssertEqual(documents.notebooks.first?.id, book.id)
    }

    @MainActor func testDeletedAccountClosesStudio() async throws {
        let account = client()
        replies.queue = [(200, grant), (200, grant), (204, [:]), (200, ["deleted": true])]
        try await account.perform(.signIn(email, UUID().uuidString))
        let permission = try XCTUnwrap(account.access)
        try await account.perform(.delete(UUID().uuidString))
        XCTAssertNil(account.access)
        XCTAssertThrowsError(try permission.check())
    }

    @MainActor func testRotationAndOfflineLogout() async throws {
        memory.state.session = try AccountAPI.session(grant, now: clock.addingTimeInterval(-3601))
        let next = grant
        replies.queue = [(200, next), (200, user)]
        let account = client()
        try await account.perform(.restore)
        XCTAssertTrue(account.state.session?.refresh == next["refresh_token"] as? String)
        let result = try await account.perform(.signOut)
        XCTAssertEqual(result, .localSignOut)
        XCTAssertNil(memory.state.session)
        try await account.perform(.restore)
        XCTAssertNil(account.state.session)
        XCTAssertEqual(replies.sent.count, 3)
    }

    @MainActor func testWrongIdentityCannotDelete() async throws {
        memory.state.session = try AccountAPI.session(grant, now: clock)
        var wrong = grant
        var stranger = user
        stranger["id"] = UUID().uuidString
        wrong["user"] = stranger
        replies.queue = [(200, wrong), (204, [:])]
        let account = client()
        do { try await account.perform(.delete(UUID().uuidString)); XCTFail("Wrong account") }
        catch AccountFailure.credentials {}
        XCTAssertEqual(account.state.session?.user.id, owner)
        XCTAssertFalse(replies.sent.contains { $0.url?.path == "/functions/v1/delete-account" })
    }

    @MainActor func testStorageFailureDoesNotPublishSession() async throws {
        let account = client()
        memory.blocked = true
        replies.queue = [(200, grant)]
        do { try await account.perform(.signIn(email, UUID().uuidString)); XCTFail("Missing storage error") }
        catch AccountFailure.storage {}
        XCTAssertNil(account.state.session)
        XCTAssertEqual(replies.sent.last?.url?.query, "scope=local")
    }

    @MainActor func testNoSessionOnAutomaticConfirmation() async throws {
        let account = client()
        replies.queue = [(200, grant), (204, [:])]
        do {
            try await account.perform(.signUp(email, UUID().uuidString, "", "de"))
            XCTFail("Unapproved auto-confirmation")
        } catch AccountFailure.configuration {}
        XCTAssertNil(memory.state.session)
        XCTAssertEqual(replies.sent.last?.url?.query, "scope=local")
    }

    #if canImport(Security) && canImport(CryptoKit)
    func testAppleKeychainAndProof() throws {
        let url = try XCTUnwrap(URL(string: "https://" + UUID().uuidString + ".invalid"))
        let keychain = AccountKeychain(origin: url)
        defer { try? keychain.save(AccountState()) }
        let pair = AccountProof.new()
        XCTAssertFalse(AccountProof.new().verifier == pair.verifier)
        XCTAssertEqual(pair.verifier.utf8.count, 43)
        let digest = SHA256.hash(data: Data(pair.verifier.utf8))
        let challenge = Data(digest).base64EncodedString().replacingOccurrences(of: "+", with: "-")
            .replacingOccurrences(of: "/", with: "_").replacingOccurrences(of: "=", with: "")
        XCTAssertTrue(challenge == pair.challenge)
        let link = AccountLink(purpose: .reset, email: email, verifier: pair.verifier, sent: clock, owner: nil)
        try keychain.save(AccountState(link: link))
        XCTAssertTrue(try keychain.load().link?.verifier == pair.verifier)
        let session = try AccountAPI.session(grant, now: clock)
        try keychain.save(AccountState(session: session))
        XCTAssertNil(try keychain.load().link)
        XCTAssertTrue(try keychain.load().session?.user.id == owner)
        try keychain.save(AccountState())
        XCTAssertNil(try keychain.load().session)
    }
    #endif
}
