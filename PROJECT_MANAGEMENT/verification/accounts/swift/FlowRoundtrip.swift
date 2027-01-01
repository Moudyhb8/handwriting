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
        #if PDF_TRANSFER
        let fields = ["x-document-id","x-file-id","x-content-sha256"].map { request.value(forHTTPHeaderField:$0) ?? "" }
        let data = try JSONSerialization.data(withJSONObject: [method,path,body]+fields)
        #else
        let data = try JSONSerialization.data(withJSONObject: [method, path, body])
        #endif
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
struct FlowRoundtrip {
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

    @MainActor static func main() async {
        do { try await exercise() }
        catch {
            // Share only the error category. The requests contain private account data.
            FileHandle.standardOutput.write(Data(("FAIL " + String(describing: type(of: error)) + "\n").utf8))
        }
    }

    @MainActor static func exercise() async throws {
        let (first, a) = try await device()
        #if PDF_TRANSFER
        let index = try await first.index(a)
        guard let item = index.items.first(where: { $0.kind=="document" && !$0.deleted }) else { throw AccountFailure.server }
        let original = try Data(contentsOf:URL(fileURLWithPath:"Dreisatz.pdf"))
        let changed = try Data(contentsOf:URL(fileURLWithPath:"Vorher.pdf"))
        let sums = try String(contentsOfFile:"hashes",encoding:.utf8).components(separatedBy:"\n")
        // The Linux fixture supplies independently calculated SHA-256 digests for exactly two files.
        func known(_ bytes:Data) -> String {
            bytes==original ? sums[0] : bytes==changed ? sums[1] : ""
        }
        let got = try await first.accountPDF(id:item.id,revision:item.revision,upload:nil,
            operation:UUID(),access:a,checksum:known)
        guard got.data == original else { throw AccountFailure.server }
        let sent = try await first.accountPDF(id:item.id,revision:item.revision,upload:changed,
            operation:UUID(),access:a,checksum:known)
        guard sent.revision==item.revision+1 else { throw AccountFailure.server }
        let again = try await first.accountPDF(id:item.id,revision:sent.revision,upload:nil,
            operation:UUID(),access:a,checksum:known)
        guard again.data==changed else { throw AccountFailure.server }
        #elseif ANDROID_TRANSFER
        let index = try await first.index(a)
        guard let ink = index.items.first(where: { $0.id == index.active && $0.kind == "profile" }),
              let row = index.items.first(where: { $0.kind == "document" && $0.revision == 3 }) else {
            throw AccountFailure.server
        }
        let copy = try await first.downloadProfile(ink,access:a)
        let raw = try await first.flow("get",["id":row.id.uuidString],access:a)
        var book = try AccountNote.decode(raw,item:row)
        #if TEMPLATE_TRANSFER
        guard copy.letterCount>=24, copy.forms[";"] != nil else { throw AccountFailure.server }
        #else
        guard copy.forms.count == 8 else { throw AccountFailure.server }
        #endif
        guard copy.ready, copy.forms["ö"] != nil, book.profileID == copy.id,
              book.profileRevision == ink.revision, book.solution,
              let structure = book.solutionStructure,
              let object = try JSONSerialization.jsonObject(with:structure) as? AccountAPI.Object,
              let items = object["exercises"] as? [AccountAPI.Object],
              items.count == 3, items[1]["finalResult"] as? String == "30 km/h" else {
            throw AccountFailure.server
        }
        book.style.margin = 22
        book.style.paper = .grid
        book.style.ink = .blue
        book.style.tracking = 3
        book.style.letterPaper = true
        let next = try await first.changeFlow("put",id:book.id,revision:row.revision,operation:UUID(),
            fields:["kind":"document","title":"Test 03 Swift","content":try AccountNote.content(book,revision:ink.revision)],access:a)
        guard next == 4 else { throw AccountFailure.server }
        #else
        guard try await first.index(a).items.isEmpty else { throw AccountFailure.server }
        var original = InkProfile(name: "Probe Ä")
        for character in "abcdefgä" {
            let glyph = InkGlyph(strokes: [[PenPoint(x: 0, y: 1), PenPoint(x: 17, y: 34)]],
                                 width: 20, height: 40, baseline: 37)
            original.addForm(glyph, for: String(character))
        }
        let profile = try await first.changeFlow("put", id: original.id, revision: 0, operation: UUID(),
            fields: ["kind":"profile","title":original.name,"content":["ink":try InkSnapshot(original).encoded()],
                     "makeActive":true,"baseActive":NSNull()], access:a)
        var book = Notebook(title:"Test 03",profileID:original.id)
        book.text = "b) 30 km/h"
        book.style.original = false
        let version = try await first.changeFlow("put",id:book.id,revision:0,operation:UUID(),
            fields:["kind":"document","title":book.title,"content":try AccountNote.content(book,revision:profile)],access:a)
        let (second,b) = try await device()
        let index = try await second.index(b)
        guard index.active == original.id, index.items.count == 2, index.owner == a.owner,
              let row = index.items.first(where: { $0.id == book.id }),
              let ink = index.items.first(where: { $0.id == original.id }) else { throw AccountFailure.server }
        let copy = try await second.downloadProfile(ink,access:b)
        guard copy.id == original.id, copy.forms == original.forms, copy.ready else { throw AccountFailure.server }
        let raw = try await second.flow("get",["id":book.id.uuidString],access:b)
        var other = try AccountNote.decode(raw,item:row)
        guard other.text == book.text, other.profileID == copy.id else { throw AccountFailure.server }
        other.text = "b) 12 km / 0,4 h = 30 km/h"
        let revision = try await second.changeFlow("put",id:other.id,revision:version,operation:UUID(),
            fields:["kind":"document","title":book.title,"content":try AccountNote.content(other,revision:profile)],access:b)
        let after = try await first.flow("get",["id":book.id.uuidString],access:a)
        let item = AccountIndex.Entry(id:book.id,kind:"document",title:book.title,revision:revision,cursor:3,deleted:false)
        guard revision == 2, try AccountNote.decode(after,item:item).text == other.text else { throw AccountFailure.server }
        #endif
        FileHandle.standardOutput.write(Data("PASS\n".utf8))
    }
}
