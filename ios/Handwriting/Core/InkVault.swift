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
