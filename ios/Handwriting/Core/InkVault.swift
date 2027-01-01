import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif

struct SavedInk: Identifiable, Equatable, Sendable {
    let id: UUID
    let name: String
    let createdAt: Date
}

enum InkVaultFailure: LocalizedError, Equatable {
    case unavailable, invalid, full, missing, expired, busy, tooLarge

    var errorDescription: String? {
        switch self {
        case .unavailable:
            return tr("Die Schriftbibliothek im Konto ist nicht erreichbar. Prüfe deine Verbindung und aktualisiere die Liste.",
                      "Cannot reach your account library. Check your connection and refresh the list.")
        case .invalid:
            return tr("Dieses Schriftprofil kann nicht gelesen werden.", "This handwriting profile could not be read.")
        case .full:
            return tr("Im Konto sind 20 Schriften gesichert. Entferne zuerst eine alte Sicherung.",
                      "Your account holds 20 saved profiles. Remove an older one first.")
        case .missing:
            return tr("Diese Sicherung ist nicht mehr verfügbar. Aktualisiere die Liste.",
                      "This copy is no longer available. Refresh the list.")
        case .expired:
            return tr("Melde dich für die Schriftbibliothek erneut mit deinem Passwort an.",
                      "Sign in again with your password to access the handwriting library.")
        case .busy:
            return tr("Das Konto wird geprüft. Versuche es gleich noch einmal.",
                      "Your account is being checked. Try again shortly.")
        case .tooLarge:
            return tr("Dieses Profil ist zu groß für eine Sicherung. Es bleibt auf dem Gerät.",
                      "This profile is too large to back up. It stays on this device.")
        }
    }
}

// Whitelist portable glyph data. Local profile IDs, document references, files,
// timestamps and credentials have no representation in the uploaded format.
struct InkSnapshot: Codable, Sendable {
    static let maxEncodedBytes = 2_097_152
    let version: Int
    let forms: [String: [InkGlyph]]
    let slant, gap, space: CGFloat

    init(_ profile: InkProfile) {
        version = 1
        forms = profile.forms
        slant = profile.slant
        gap = profile.gap
        space = profile.space
    }

    static func checkedName(_ input: String) throws -> String {
        let value = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard (1...60).contains(value.unicodeScalars.count), value.rangeOfCharacter(from: .controlCharacters) == nil
        else { throw InkVaultFailure.invalid }
        return value
    }

    private func validate() throws {
        guard version == 1, (1...512).contains(forms.count), (-1...1).contains(slant),
              (3...16).contains(gap), (25...80).contains(space) else { throw InkVaultFailure.invalid }
        var budget = 60_000
        for (label, variants) in forms {
            guard ProfileAlphabet.valid(label), label.utf8.count <= 120, (1...5).contains(variants.count)
            else { throw InkVaultFailure.invalid }
            for glyph in variants {
                guard (0.01...4000).contains(glyph.width), (0.01...450).contains(glyph.height),
                      (-450...450).contains(glyph.baseline), (4...13).contains(glyph.pen),
                      (1...128).contains(glyph.strokes.count) else { throw InkVaultFailure.invalid }
                for stroke in glyph.strokes {
                    budget -= stroke.count
                    guard budget >= 0 else { throw InkVaultFailure.tooLarge }
                    guard !stroke.isEmpty, stroke.allSatisfy({
                        (-100...4100).contains($0.x) && (-100...500).contains($0.y) && (0...3).contains($0.pressure)
                    }) else { throw InkVaultFailure.invalid }
                }
            }
        }
    }

    func encoded() throws -> String {
        try validate()
        let bytes = try JSONEncoder().encode(self)
        guard bytes.count <= Self.maxEncodedBytes * 3 / 4 else { throw InkVaultFailure.tooLarge }
        return bytes.base64EncodedString()
    }

    static func restore(name: String, payload: String) throws -> InkProfile {
        guard payload.utf8.count <= maxEncodedBytes, let bytes = Data(base64Encoded: payload),
              let copy = try? JSONDecoder().decode(Self.self, from: bytes)
        else { throw InkVaultFailure.invalid }
        try copy.validate()
        return InkProfile(name: try checkedName(name), forms: copy.forms, slant: copy.slant,
                          gap: copy.gap, space: copy.space)
    }
}

private enum InkAction: String {
    case list, save, get, delete

    func send(api: AccountAPI, token: String, body: [String: String]) async throws -> AccountAPI.Object {
        let url = api.config.origin.appendingPathComponent("rest/v1/rpc/hw_ink_" + rawValue)
        var request = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 25)
        request.httpMethod = "POST"
        request.setValue(api.config.publishableKey, forHTTPHeaderField: "apikey")
        request.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue("no-store", forHTTPHeaderField: "Cache-Control")
        request.httpBody = try JSONSerialization.data(withJSONObject: body, options: [.withoutEscapingSlashes])
        let (status, data) = try await api.transport.send(request)
        switch status {
        case 200: break
        case 401, 403: throw InkVaultFailure.expired
        case 404:
            let failure = try? JSONSerialization.jsonObject(with: data) as? AccountAPI.Object
            if failure?["code"] as? String == "PT404" { throw InkVaultFailure.missing }
            throw InkVaultFailure.unavailable
        case 409: throw InkVaultFailure.full
        case 413: throw InkVaultFailure.tooLarge
        default: throw InkVaultFailure.unavailable
        }
        let limit = self == .get ? InkSnapshot.maxEncodedBytes + 1024 : 32768
        guard data.count <= limit, let reply = try? JSONSerialization.jsonObject(with: data) as? AccountAPI.Object
        else { throw InkVaultFailure.invalid }
        return reply
    }
}

extension AccountService {
    private func inkRequest(_ action: InkAction, access: StudioAccess,
                            body: [String: String] = [:]) async throws -> AccountAPI.Object {
        do {
            return try await withStudioSession(access) { api, token in
                try await action.send(api: api, token: token, body: body)
            }
        } catch let failure as InkVaultFailure { throw failure }
        catch AccountFailure.busy { throw InkVaultFailure.busy }
        catch AccountFailure.expired { throw InkVaultFailure.expired }
        catch { throw InkVaultFailure.unavailable }
    }

    func listInk(access: StudioAccess) async throws -> [SavedInk] {
        let result = try await inkRequest(.list, access: access)
        guard let rows = result["items"] as? [AccountAPI.Object], rows.count <= 20 else { throw InkVaultFailure.invalid }
        let iso = ISO8601DateFormatter()
        let fractional = ISO8601DateFormatter()
        fractional.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        var seen = Set<UUID>()
        return try rows.map { row in
            guard let raw = row["id"] as? String, let id = UUID(uuidString: raw), seen.insert(id).inserted,
                  let name = row["name"] as? String, let date = row["created_at"] as? String,
                  let created = fractional.date(from: date) ?? iso.date(from: date)
            else { throw InkVaultFailure.invalid }
            return SavedInk(id: id, name: try InkSnapshot.checkedName(name), createdAt: created)
        }
    }

    func saveInk(_ profile: InkProfile, access: StudioAccess) async throws {
        let name = try InkSnapshot.checkedName(profile.name)
        let payload = try await Task.detached(priority: .userInitiated) { try InkSnapshot(profile).encoded() }.value
        let result = try await inkRequest(.save, access: access, body: ["p_name": name, "p_payload": payload])
        guard let raw = result["id"] as? String, UUID(uuidString: raw) != nil else { throw InkVaultFailure.invalid }
    }

    func restoreInk(_ item: SavedInk, access: StudioAccess) async throws -> InkProfile {
        let result = try await inkRequest(.get, access: access, body: ["p_id": item.id.uuidString])
        guard let raw = result["id"] as? String, UUID(uuidString: raw) == item.id,
              let payload = result["payload"] as? String else { throw InkVaultFailure.invalid }
        let profile = try await Task.detached(priority: .userInitiated) {
            try InkSnapshot.restore(name: item.name, payload: payload)
        }.value
        guard access.valid, self.access === access, !Task.isCancelled else { throw InkVaultFailure.expired }
        return profile
    }

    func deleteInk(_ item: SavedInk, access: StudioAccess) async throws {
        let result = try await inkRequest(.delete, access: access, body: ["p_id": item.id.uuidString])
        guard result["deleted"] as? Bool == true else { throw InkVaultFailure.missing }
    }
}

// A complete metadata snapshot. Invalid, foreign or partial replies never mean an empty library.
struct AccountIndex: Codable, Equatable, Sendable {
    struct Entry: Codable, Equatable, Sendable {
        let id: UUID
        let kind: String
        let title: String
        let revision: Int
        let cursor: Int64
        let deleted: Bool
    }
    let schema: Int
    let owner: UUID
    let cursor: Int64
    var intro: Int
    let active: UUID?
    let items: [Entry]

    static func decode(_ data: Data, for owner: UUID) throws -> Self {
        guard let value = try? JSONDecoder().decode(Self.self, from: data),
              value.schema == 1, value.owner == owner, value.cursor >= 0, value.intro >= 0,
              Set(value.items.map(\.id)).count == value.items.count,
              value.items.allSatisfy({ entry in
                  ["profile", "sample", "document"].contains(entry.kind) && entry.revision > 0 &&
                  entry.cursor > 0 && entry.cursor <= value.cursor && entry.title.unicodeScalars.count <= 120 &&
                  (entry.deleted ? entry.title.isEmpty : !entry.title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
              }),
              value.active == nil || value.items.contains(where: {
                  !$0.deleted && $0.id == value.active && $0.kind == "profile"
              }) else { throw AccountFailure.server }
        return value
    }
}

enum SyncFailure: LocalizedError {
    case conflict, unsupported
    var errorDescription: String? {
        switch self {
        case .conflict: return tr("Auf dem anderen Gerät wurde eine neuere Fassung gespeichert.",
                                  "A newer version was saved on the other device.")
        case .unsupported: return tr("Diese Fassung kann hier noch nicht geöffnet werden.",
                                     "This version cannot be opened here yet.")
        }
    }
}

extension AccountService {
    func flow(_ action: String, _ input: AccountAPI.Object, access: StudioAccess) async throws -> Data {
        try await withStudioSession(access) { api, token in
            var request = URLRequest(url: api.config.origin.appendingPathComponent("rest/v1/rpc/hw_flow"),
                                     cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 15)
            request.httpMethod = "POST"
            request.setValue(api.config.publishableKey, forHTTPHeaderField: "apikey")
            request.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.setValue("no-store", forHTTPHeaderField: "Cache-Control")
            request.httpBody = try JSONSerialization.data(withJSONObject: ["p_action": action, "p_input": input],
                                                           options: [.withoutEscapingSlashes])
            let (status, data) = try await api.transport.send(request)
            switch status {
            case 200 where data.count <= 2_500_000: return data
            case 401, 403: throw AccountFailure.expired
            case 409, 410: throw SyncFailure.conflict
            default: throw AccountFailure.server
            }
        }
    }

    func index(_ access: StudioAccess) async throws -> AccountIndex {
        try AccountIndex.decode(try await flow("state", [:], access: access), for: access.owner)
    }

    func downloadProfile(_ row: AccountIndex.Entry, access: StudioAccess) async throws -> InkProfile {
        let bytes = try await flow("get", ["id": row.id.uuidString, "revision": row.revision], access: access)
        struct ProfileReply: Decodable {
            struct Body: Decodable { let ink: String }
            let id: UUID
            let revision: Int
            let content: Body
        }
        let result = try JSONDecoder().decode(ProfileReply.self, from: bytes)
        guard row.kind == "profile", result.id == row.id, result.revision == row.revision
        else { throw SyncFailure.unsupported }
        var copy = try InkSnapshot.restore(name: row.title, payload: result.content.ink)
        copy.id = row.id
        return copy
    }

    func changeFlow(_ action: String, id: UUID, revision: Int, operation: UUID,
                    fields: AccountAPI.Object, access: StudioAccess) async throws -> Int {
        var input = fields
        input["operation"] = operation.uuidString
        input["id"] = id.uuidString
        input["baseRevision"] = revision
        let data = try await flow(action, input, access: access)
        struct Receipt: Decodable { let id: UUID; let revision: Int; let operation: UUID }
        let receipt = try JSONDecoder().decode(Receipt.self, from: data)
        guard receipt.id == id, receipt.operation == operation,
              receipt.revision == revision + (action == "activate" ? 0 : 1)
        else { throw AccountFailure.server }
        return receipt.revision
    }
}

enum AccountNote {
    // A copy is a fresh document. Preserve the originating run but rebind the
    // structured exercises so a later question cannot target the old document.
    static func independent(_ source: Notebook, id: UUID, title: String) throws -> Notebook {
        let name=title.trimmingCharacters(in:.whitespacesAndNewlines)
        guard id != source.id, !source.hasOriginal, (1...100).contains(name.count),
              name.unicodeScalars.count<=120, name.rangeOfCharacter(from:.controlCharacters)==nil
        else { throw SyncFailure.unsupported }
        var copy=source
        copy.id=id
        copy.title=name
        if let data=source.solutionStructure {
            guard var object=try JSONSerialization.jsonObject(with:data) as? AccountAPI.Object,
                  let original=object["documentId"] as? String, UUID(uuidString:original)==source.id
            else { throw SyncFailure.unsupported }
            object["documentId"]=id.uuidString.lowercased()
            copy.solutionStructure=try JSONSerialization.data(withJSONObject:object,options:[.sortedKeys])
        }
        return copy
    }

    private static let papers:[String:PageStyle.Paper] = [
        "BLANK":.plain, "LINED":.lined, "SQUARED":.grid, "DOTTED":.dots
    ]
    private static let inks:[Int32:PageStyle.Ink] = [
        Int32(bitPattern:0xff1b2426):.black, Int32(bitPattern:0xff204198):.blue,
        Int32(bitPattern:0xff116558):.green, Int32(bitPattern:0xff8e2243):.red
    ]
    static func content(_ book: Notebook, revision: Int) throws -> AccountAPI.Object {
        guard !book.hasOriginal, book.text.utf16.count <= 100_000 else { throw SyncFailure.unsupported }
        var result: AccountAPI.Object = [
            "format": "note/1", "text": book.text, "solution": book.solution,
            "profile": book.profileID.map { $0.uuidString.lowercased() as Any } ?? NSNull(),
            "profileRevision": book.profileRevision ?? revision, "seed": String(book.style.seed),
            "paper": papers.first(where: { $0.value == book.style.paper })?.key ?? "BLANK",
            "pageSize": book.style.letterPaper ? "LETTER" : "A4",
            "inkArgb": Int(inks.first(where: { $0.value == book.style.ink })?.key ?? Int32(bitPattern:0xff1b2426)),
            "renderVersion": 4, "followRuling": book.style.followRuling,
            "writing": ["inkflow":book.style.flow, "movement":book.style.movement, "vary":book.style.vary,
                        "tilt":book.style.tilt, "tracking":book.style.tracking] as AccountAPI.Object,
            "size": Double(book.style.size), "margin": Double(book.style.margin), "numbers": book.style.pageNumbers,
            "naturalness": Double(book.style.naturalness)
        ]
        if book.text == book.structuredText, let structure = book.solutionStructure {
            result["structure"] = try JSONSerialization.jsonObject(with: structure)
        }
        return result
    }

    static func decode(_ data: Data, item: AccountIndex.Entry) throws -> Notebook {
        struct Reply: Decodable {
            struct Body: Decodable {
                let format, text, seed, paper: String
                let profile: UUID?
                let profileRevision: Int
                let size, margin, naturalness: CGFloat
                let numbers, solution: Bool
                let pageSize: String?
                let inkArgb: Int32?
                let renderVersion: Int?
                let followRuling: Bool?
                struct Writing: Decodable {
                    let vary, movement, inkflow, tilt: Bool
                    let tracking: Int
                }
                let writing: Writing?
            }
            let id: UUID
            let revision: Int
            let content: Body
        }
        let reply = try JSONDecoder().decode(Reply.self, from: data)
        let note = reply.content
        guard reply.id == item.id, reply.revision == item.revision, item.kind == "document",
              note.format == "note/1", note.text.utf16.count <= 100_000, note.profileRevision >= 0,
              let seed = Int64(note.seed), (1...100).contains(note.size), (0...100).contains(note.margin),
              (0...1).contains(note.naturalness) else { throw SyncFailure.unsupported }
        var book = Notebook(id: item.id, title: item.title, profileID: note.profile)
        book.style.original = false
        book.style.seed = seed
        guard let paper = papers[note.paper] ?? PageStyle.Paper(rawValue: note.paper.lowercased()),
              let ink = inks[note.inkArgb ?? Int32(bitPattern:0xff1b2426)],
              ["LETTER","A4"].contains(note.pageSize ?? "A4"),
              (1...4).contains(note.renderVersion ?? 4) else { throw SyncFailure.unsupported }
        book.style.paper = paper
        book.style.ink = ink
        book.style.letterPaper = note.pageSize == "LETTER"
        book.style.followRuling = note.followRuling ?? true
        if let options = note.writing {
            guard (0...8).contains(options.tracking) else { throw SyncFailure.unsupported }
            book.style.vary = options.vary
            book.style.movement = options.movement
            book.style.flow = options.inkflow
            book.style.tilt = options.tilt
            book.style.tracking = options.tracking
        }
        book.style.size = note.size
        book.style.margin = note.margin
        book.style.naturalness = note.naturalness
        book.style.pageNumbers = note.numbers
        book.text = note.text
        book.solution = note.solution
        book.profileRevision = note.profileRevision
        if let root = try JSONSerialization.jsonObject(with: data) as? AccountAPI.Object,
           let content = root["content"] as? AccountAPI.Object, let structure = content["structure"] as? AccountAPI.Object {
            book.solutionStructure = try JSONSerialization.data(withJSONObject: structure)
            book.structuredText = book.text
        }
        return book
    }
}

// The selected, flattened page images are the entire upload. Never include a profile or the PDF.
struct WorksheetReply: Decodable {
    struct Item: Decodable {
        struct Step: Decodable { let explanation: String; let mathLatex: String? }
        let exerciseId: String
        let recognizedQuestion: String
        let finalResult: String
        let finalMathLatex: String?
        let steps: [Step]
        let uncertainty: String?
        let sourcePage: Int
        let table: [[String]]
    }
    let documentId: UUID
    let cloudRunId: UUID
    let exercises: [Item]

    static func notebook(_ data: Data, pages: Set<Int>, english: Bool) throws -> Notebook {
        guard data.count <= 192_000, let value = try? JSONDecoder().decode(Self.self, from: data),
              (1...60).contains(value.exercises.count), value.cloudRunId == value.documentId
        else { throw SyncFailure.unsupported }
        var seen = Set<String>()
        var lines: [String] = []
        var previous = 0
        for item in value.exercises {
            guard pages.contains(item.sourcePage), item.sourcePage >= previous,
                  seen.insert("\(item.sourcePage)/\(item.exerciseId)").inserted,
                  (1...24).contains(item.exerciseId.utf16.count), item.recognizedQuestion.utf16.count <= 500,
                  item.steps.count <= 12, item.table.count <= 20,
                  item.table.allSatisfy({ row in row.count <= 10 && row.allSatisfy { $0.utf16.count <= 32 } }),
                  item.finalResult.utf16.count <= 540,
                  !item.finalResult.isEmpty || item.uncertainty?.isEmpty == false
            else { throw SyncFailure.unsupported }
            previous = item.sourcePage
            var block = [String]()
            if let rule = item.finalMathLatex, !rule.isEmpty { block.append(rule) }
            for step in item.steps {
                for part in [step.explanation, step.mathLatex ?? ""] where !part.isEmpty && block.last != part {
                    guard part.utf16.count <= 400 else { throw SyncFailure.unsupported }
                    block.append(part)
                }
            }
            block.append(contentsOf: item.table.map { $0.joined(separator: " | ") })
            let answer = item.uncertainty ?? item.finalResult
            if block.last != answer { block.append(answer) }
            lines.append(item.exerciseId + ")  " + block.joined(separator: "\n     "))
        }
        lines.append(english ? "AI study aid" : "KI-Lernhilfe")
        var book = Notebook(id: value.documentId, title: english ? "Solutions" : "Lösungen")
        book.style.original = false
        book.style.margin = 16
        book.text = lines.joined(separator: "\n")
        guard book.text.utf16.count <= 50_000 else { throw SyncFailure.unsupported }
        book.solution = true
        book.solutionStructure = data
        book.structuredText = book.text
        return book
    }
}

extension AccountService {
    func solve(_ pages: [Int: Data], english: Bool, resultsOnly: Bool, operation: UUID,
               access: StudioAccess) async throws -> Notebook {
        guard (1...6).contains(pages.count), pages.keys.allSatisfy({ (1...6).contains($0) }),
              pages.values.allSatisfy({ !$0.isEmpty && $0.count <= 900_000 }) else { throw SyncFailure.unsupported }
        let selected: [AccountAPI.Object] = pages.sorted { $0.key < $1.key }.map {
            ["number": $0.key, "text": "", "image": $0.value.base64EncodedString()]
        }
        let body: AccountAPI.Object = ["action": "homework", "language": english ? "en" : "de",
            "answerMode": resultsOnly ? "result" : "working", "pages": selected]
        let data = try JSONSerialization.data(withJSONObject: body, options: [.withoutEscapingSlashes])
        let reply = try await requestAI(data, operation: operation, access: access)
        return try WorksheetReply.notebook(reply, pages: Set(pages.keys), english: english)
    }

    private func requestAI(_ data: Data, operation: UUID, access: StudioAccess) async throws -> Data {
        guard data.count <= 4_500_000 else { throw SyncFailure.unsupported }
        return try await withStudioSession(access) { api, token in
            var request = URLRequest(url: api.config.origin.appendingPathComponent("functions/v1/ai-solve"),
                                     cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 90)
            request.httpMethod = "POST"
            request.setValue(api.config.publishableKey, forHTTPHeaderField: "apikey")
            request.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.setValue(operation.uuidString.lowercased(), forHTTPHeaderField: "Idempotency-Key")
            request.httpBody = data
            let (status, reply) = try await api.transport.send(request)
            if status == 429 { throw AccountFailure.rate }
            guard status == 200 else { throw AccountFailure.unavailable }
            guard reply.count <= 192_000 else { throw SyncFailure.unsupported }
            return reply
        }
    }
}

struct ReviewBlock: Identifiable, Equatable, Sendable {
    let id, label, question, answer: String
    let index: Int

    static func blocks(_ book: Notebook) throws -> [ReviewBlock] {
        guard book.solution, book.text == book.structuredText, let data = book.solutionStructure,
              data.count <= 512_000,
              let source = try JSONSerialization.jsonObject(with:data) as? AccountAPI.Object,
              let id = source["documentId"] as? String, UUID(uuidString:id) == book.id,
              let items = source["exercises"] as? [AccountAPI.Object], (1...60).contains(items.count)
        else { throw SyncFailure.unsupported }
        var keys = Set<String>()
        return try items.enumerated().map { n,item in
            guard let label = item["exerciseId"] as? String, (1...24).contains(label.utf16.count),
                  let question = item["recognizedQuestion"] as? String, question.utf16.count <= 1200,
                  let answer = item["finalResult"] as? String, answer.utf16.count <= 500
            else { throw SyncFailure.unsupported }
            let page = item["sourcePage"] as? Int ?? 1
            let key = "\(page)/\(label)"
            guard (1...6).contains(page), keys.insert(key).inserted else { throw SyncFailure.unsupported }
            return ReviewBlock(id:key,label:label,question:question,answer:answer,index:n)
        }
    }
}

struct ReviewReply: Decodable, Sendable {
    let documentId, runId: UUID
    let baseRevision: Int
    let kind, reason, taskId, answer: String
    let steps: [String]

    func check(book: Notebook, revision: Int, block: ReviewBlock, revise: Bool) throws {
        func safe(_ value:String,_ limit:Int) -> Bool {
            !value.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty && value.utf16.count <= limit &&
            value.unicodeScalars.allSatisfy {
                ($0.value == 10 || !CharacterSet.controlCharacters.contains($0)) &&
                !(0x202a...0x202e).contains($0.value) && !(0x2066...0x2069).contains($0.value)
            }
        }
        guard book.id == documentId, baseRevision == revision, revision > 0, taskId == block.id,
              try ReviewBlock.blocks(book).contains(block) else { throw SyncFailure.conflict }
        guard safe(reason,800), kind == "clarify" || kind == (revise ? "proposal" : "explanation")
        else { throw SyncFailure.unsupported }
        if kind == "proposal" {
            guard safe(answer,500), (1...12).contains(steps.count), steps.allSatisfy({ safe($0,400) })
            else { throw SyncFailure.unsupported }
        } else if !steps.isEmpty || !answer.isEmpty { throw SyncFailure.unsupported }
    }

    // Only replace an unambiguous single text block. Never infer a table or a second task.
    func preview(_ book:Notebook, revision:Int, block:ReviewBlock) throws -> Notebook {
        try check(book:book,revision:revision,block:block,revise:kind=="proposal")
        guard kind != "clarify", let data = book.solutionStructure,
              var source = try JSONSerialization.jsonObject(with:data) as? AccountAPI.Object,
              var items = source["exercises"] as? [AccountAPI.Object], items.indices.contains(block.index)
        else { throw SyncFailure.unsupported }
        var item = items[block.index]
        guard (item["table"] as? [[String]] ?? []).isEmpty,
              let previous = item["steps"] as? [AccountAPI.Object], previous.count <= 12
        else { throw SyncFailure.unsupported }
        let base = block.label.trimmingCharacters(in:CharacterSet(charactersIn:".)")) + ")  "
        var lines = book.text.components(separatedBy:"\n")
        let indices = lines.indices.filter { lines[$0].hasPrefix(base) }
        guard indices.count == 1, let start = indices.first else { throw SyncFailure.unsupported }
        var end = start+1
        while end < lines.count && lines[end].hasPrefix("     ") { end += 1 }
        var updated: [String]
        if kind == "proposal" {
            item["steps"] = steps.enumerated().map { ["stepNumber":$0.offset+1,"explanation":$0.element] as AccountAPI.Object }
            item["finalResult"] = answer
            for key in ["finalMathLatex","verification","uncertainty"] { item.removeValue(forKey:key) }
            updated = steps
            if updated.last != answer { updated.append(answer) }
        } else {
            guard previous.count < 12, reason.utf16.count <= 400 else { throw SyncFailure.unsupported }
            item["steps"] = previous + [["stepNumber":previous.count+1,"explanation":reason]]
            updated = [String(lines[start].dropFirst(base.count))]
            for line in lines[start+1..<end] { updated.append(String(line.dropFirst(5))) }
            updated.insert(reason,at:updated.last==block.answer ? updated.count-1 : updated.count)
        }
        let replacement = base + updated.map { $0.replacingOccurrences(of:"\n",with:"\n     ") }
            .joined(separator:"\n     ")
        lines.replaceSubrange(start..<end,with:[replacement])
        var next = book
        next.text = lines.joined(separator:"\n")
        guard next.text != book.text, next.text.utf16.count <= 50_000 else { throw SyncFailure.unsupported }
        items[block.index] = item
        source["exercises"] = items
        next.solutionStructure = try JSONSerialization.data(withJSONObject:source)
        next.structuredText = next.text
        return next
    }
}

extension AccountService {
    func review(_ book: Notebook, revision: Int, block: ReviewBlock, instruction: String, revise: Bool,
                english: Bool, operation: UUID, consent: Bool, access: StudioAccess) async throws -> ReviewReply {
        let prompt = instruction.trimmingCharacters(in:.whitespacesAndNewlines)
        guard consent, (1...600).contains(prompt.utf16.count), revision > 0, !block.answer.isEmpty,
              try ReviewBlock.blocks(book).contains(block) else { throw SyncFailure.unsupported }
        let request: AccountAPI.Object = ["action":revise ? "revise" : "ask","language":english ? "en" : "de",
            "consent":true,"documentId":book.id.uuidString.lowercased(),"baseRevision":revision,
            "taskId":block.id,"instruction":prompt]
        let reply = try await requestAI(JSONSerialization.data(withJSONObject:request),operation:operation,access:access)
        let result = try JSONDecoder().decode(ReviewReply.self,from:reply)
        try result.check(book:book,revision:revision,block:block,revise:revise)
        return result
    }
}

// The authenticated account is the only source of file references.
// Match the actual bytes to the committed metadata before opening a file.
extension AccountService {
    private func pdfBytes(id:UUID, file:UUID, sha:String, upload:Data?, access:StudioAccess) async throws -> Data {
        guard sha.utf8.count==64, sha.utf8.allSatisfy({ (48...57).contains($0) || (97...102).contains($0) })
        else { throw SyncFailure.unsupported }
        return try await withStudioSession(access) { api, token in
            var request=URLRequest(url:api.config.origin.appendingPathComponent("functions/v1/account-file"),
                                   cachePolicy:.reloadIgnoringLocalCacheData,timeoutInterval:65)
            request.httpMethod = upload == nil ? "GET" : "POST"
            request.setValue(api.config.publishableKey,forHTTPHeaderField:"apikey")
            request.setValue("Bearer "+token,forHTTPHeaderField:"Authorization")
            request.setValue(id.uuidString.lowercased(),forHTTPHeaderField:"x-document-id")
            request.setValue(file.uuidString.lowercased(),forHTTPHeaderField:"x-file-id")
            request.setValue(sha,forHTTPHeaderField:"x-content-sha256")
            request.setValue("no-store",forHTTPHeaderField:"Cache-Control")
            if let upload {
                request.setValue("application/pdf",forHTTPHeaderField:"Content-Type")
                request.httpBody=upload
            }
            let (status,response)=try await api.transport.send(request)
            guard status==200 else {
                if status==401 || status==403 { throw AccountFailure.expired }
                if status==409 { throw SyncFailure.conflict }
                if status==413 { throw AccountFailure.storage }
                throw AccountFailure.unavailable
            }
            return response
        }
    }

    func accountPDF(id:UUID, revision:Int, upload:Data?, operation:UUID, access:StudioAccess,
                    checksum:(Data)->String) async throws -> (data:Data,revision:Int) {
        guard revision>0 else { throw SyncFailure.conflict }
        let raw=try await flow("get",["id":id.uuidString],access:access)
        guard let row=try JSONSerialization.jsonObject(with:raw) as? AccountAPI.Object,
              row["revision"] as? Int == revision, row["kind"] as? String == "document",
              (row["id"] as? String)?.lowercased()==id.uuidString.lowercased(),
              let title=row["title"] as? String, var content=row["content"] as? AccountAPI.Object,
              content["format"] as? String == "note/1" else { throw SyncFailure.conflict }
        let existing=content["files"] as? [String]
        let previous=content["pdfDigest"] as? String
        let limit=16*1024*1024
        if let upload {
            guard (12...limit).contains(upload.count), upload.starts(with:"%PDF-".utf8)
            else { throw SyncFailure.unsupported }
            let sha=checksum(upload)
            if let existing, existing.count==1, UUID(uuidString:existing[0]) != nil, previous==sha {
                return (upload,revision)
            }
            let receipt=try await pdfBytes(id:id,file:operation,sha:sha,upload:upload,access:access)
            struct Confirmation: Decodable { let file:UUID; let sha256:String; let bytes:Int }
            guard receipt.count<=4096, let confirmed=try? JSONDecoder().decode(Confirmation.self,from:receipt),
                  confirmed.file==operation, confirmed.sha256==sha, confirmed.bytes==upload.count
            else { throw SyncFailure.unsupported }
            content["files"]=[operation.uuidString.lowercased()]
            content["pdfDigest"]=sha
            let next=try await changeFlow("put",id:id,revision:revision,operation:operation,
                fields:["kind":"document","title":title,"content":content],access:access)
            return (upload,next)
        }
        guard let existing, existing.count==1, let file=UUID(uuidString:existing[0]), let sha=previous
        else { throw SyncFailure.unsupported }
        let received=try await pdfBytes(id:id,file:file,sha:sha,upload:nil,access:access)
        guard (12...limit).contains(received.count), received.starts(with:"%PDF-".utf8), checksum(received)==sha
        else { throw SyncFailure.unsupported }
        try access.check()
        return (received,revision)
    }
}
