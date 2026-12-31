import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

// Only opaque local placeholders reach Linux. The parent test process authenticates
// the request with its own disposable user and keeps credentials out of the pipe.
private final class Bridge16: AccountTransport {
    func send(_ request: URLRequest) async throws -> (Int, Data) {
        let path = request.url!.path
        let method = request.httpMethod!
        let body = (request.httpBody ?? Data()).base64EncodedString()
        guard request.value(forHTTPHeaderField: "Authorization") == "Bearer fixture" else {
            throw AccountFailure.credentials
        }
        let data = try JSONSerialization.data(withJSONObject: [method, path, body])
        FileHandle.standardOutput.write(data + Data([10]))
        guard let line = readLine(), let sep = line.firstIndex(of: " "),
              let code = Int(line[..<sep]),
              let result = Data(base64Encoded: String(line[line.index(after: sep)...]))
        else { throw AccountFailure.server }
        return (code, result)
    }
}

private final class Memory16: AccountStore {
    var state = AccountState()
    func load() throws -> AccountState { state }
    func save(_ value: AccountState) throws { state = value }
}

@main
struct InkRoundtrip {
    @MainActor private static func device() async throws -> (AccountService, StudioAccess) {
        let config = AccountConfiguration(url: "https://example.invalid", key: "sb_publishable_invalid_example")!
        let api = AccountAPI(config: config, transport: Bridge16())
        let owner = try AccountAPI.identity(try await api.call("user", method: "GET", token: "fixture"))
        let store = Memory16()
        store.state.session = AccountSession(access: "fixture", refresh: "fixture",
            expires: Date().addingTimeInterval(600), user: owner, recovery: false)
        let service = AccountService(api: api, store: store, proof: { fatalError() })
        try await service.perform(.restore)
        guard let permit = service.access else { throw AccountFailure.credentials }
        return (service, permit)
    }

    @MainActor static func main() async throws {
        let (first, a) = try await device()
        guard try await first.listInk(access: a).isEmpty else { throw AccountFailure.server }
        var original = InkProfile(name: "Probe Ä · 16")
        for character in "abcdefgä" {
            let glyph = InkGlyph(strokes: [[PenPoint(x: 0, y: 1), PenPoint(x: 17, y: 34)]],
                                 width: 20, height: 40, baseline: 37)
            original.addForm(glyph, for: String(character))
        }
        try await first.saveInk(original, access: a)
        let (second, b) = try await device()
        guard a.id != b.id, a.owner == b.owner else { throw AccountFailure.server }
        let rows = try await second.listInk(access: b)
        guard rows.count == 1, let row = rows.first, row.name == original.name else { throw AccountFailure.server }
        let copied = try await second.restoreInk(row, access: b)
        guard copied.id != original.id, copied.forms == original.forms, copied.ready else { throw AccountFailure.server }
        let root = URL.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: root) }
        let library = Library.personal(access: b, root: root)
        _ = try await library.apply(.profile(copied))
        try await second.deleteInk(row, access: b)
        let local = try await library.open()
        guard try await first.listInk(access: a).isEmpty, local.active?.id == copied.id,
              local.active?.name == copied.name, local.active?.forms == original.forms
        else { throw AccountFailure.server }
        FileHandle.standardOutput.write(Data("PASS\n".utf8))
    }
}
