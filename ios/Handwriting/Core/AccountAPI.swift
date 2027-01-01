import Foundation
#if canImport(FoundationNetworking)
import FoundationNetworking
#endif
#if canImport(CryptoKit)
import CryptoKit
#endif

enum AccountFailure: Error, Equatable {
    case configuration, invalidEmail, invalidPassword, invalidName, credentials, link
    case expired, offline, busy, rate, server, storage, samePassword, unavailable
}

enum AccountPurpose: String, Codable {
    case confirm, reset, email
}

enum AccountRules {
    static func address(_ raw: String) -> String {
        raw.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    static func validEmail(_ input: String) -> Bool {
        let value = address(input)
        let parts = value.split(separator: "@", omittingEmptySubsequences: false)
        guard parts.count == 2, !parts[0].isEmpty, value.utf8.count <= 254,
              parts[0].utf8.count <= 64, parts[1].contains("."),
              !value.unicodeScalars.contains(where: {
                  CharacterSet.whitespacesAndNewlines.union(.controlCharacters).contains($0)
              }) else { return false }
        return parts.allSatisfy { !$0.hasPrefix(".") && !$0.hasSuffix(".") && !$0.contains("..") }
    }

    // Supabase Auth performs the password hashing. Never trim, truncate or normalize passwords.
    static func validPassword(_ input: String) -> Bool {
        input.unicodeScalars.count >= 8 && input.utf8.count <= 72
    }

    static func https(_ raw: String) -> URL? {
        guard let url = URL(string: raw), url.scheme == "https", url.host?.isEmpty == false,
              url.user == nil, url.password == nil, url.fragment == nil, url.query == nil,
              !raw.contains("$(") else { return nil }
        return url
    }
}

struct AccountConfiguration {
    let origin: URL
    let publishableKey: String
    let scheme: String

    init?(url: String, key: String, scheme: String = "com.handscript.app.auth") {
        guard let origin = AccountRules.https(url), ["", "/"].contains(origin.path),
              key.hasPrefix("sb_publishable_"), (24...256).contains(key.utf8.count),
              key.utf8.allSatisfy({ (48...57).contains($0) || (65...90).contains($0) ||
                                   (97...122).contains($0) || $0 == 45 || $0 == 95 }),
              !scheme.isEmpty else { return nil }
        self.origin = origin
        self.publishableKey = key
        self.scheme = scheme
    }

    func redirect(_ purpose: AccountPurpose) -> String {
        "\(scheme)://callback/\(purpose.rawValue)"
    }

    func isFirstEmailNotice(_ url: URL) -> Bool {
        guard var parts = URLComponents(url: url, resolvingAgainstBaseURL: false) else { return false }
        let query = parts.queryItems ?? []
        var fragment = URLComponents()
        fragment.percentEncodedQuery = parts.percentEncodedFragment
        // The intermediate GoTrue notice can include a trailing empty fragment item.
        // Only a nonempty message is recognized and no provider text is displayed.
        let messages = (query + (fragment.queryItems ?? [])).filter { $0.value?.isEmpty == false }
        parts.query = nil
        parts.fragment = nil
        return parts.string == redirect(.email) && !messages.isEmpty &&
            messages.allSatisfy { $0.name == "message" }
    }

    func code(_ url: URL, for purpose: AccountPurpose) throws -> String {
        guard let parts = URLComponents(url: url, resolvingAgainstBaseURL: false),
              parts.scheme == scheme, parts.percentEncodedHost == "callback",
              parts.user == nil, parts.password == nil, parts.port == nil,
              parts.percentEncodedPath == "/\(purpose.rawValue)", parts.fragment == nil,
              let items = parts.queryItems, items.count == 1, items[0].name == "code",
              let code = items[0].value, (1...1024).contains(code.utf8.count),
              code.unicodeScalars.allSatisfy({ $0.isASCII && CharacterSet.alphanumerics.union(
                CharacterSet(charactersIn: "-._~")).contains($0) }) else { throw AccountFailure.link }
        return code
    }
}

struct AccountProof {
    let verifier: String
    let challenge: String

    #if canImport(CryptoKit)
    static func new() -> AccountProof {
        var generator = SystemRandomNumberGenerator()
        let bytes = Data((0..<32).map { _ in UInt8.random(in: 0...255, using: &generator) })
        func base64URL(_ data: Data) -> String {
            data.base64EncodedString().replacingOccurrences(of: "+", with: "-")
                .replacingOccurrences(of: "/", with: "_").replacingOccurrences(of: "=", with: "")
        }
        let verifier = base64URL(bytes)
        let challenge = base64URL(Data(SHA256.hash(data: Data(verifier.utf8))))
        return AccountProof(verifier: verifier, challenge: challenge)
    }
    #endif
}

protocol AccountTransport {
    func send(_ request: URLRequest) async throws -> (Int, Data)
}

final class AccountHTTP: NSObject, URLSessionTaskDelegate, AccountTransport {
    // A redirect must never forward a password, token or API key to a different endpoint.
    func urlSession(_ session: URLSession, task: URLSessionTask,
                    willPerformHTTPRedirection response: HTTPURLResponse,
                    newRequest request: URLRequest,
                    completionHandler: @escaping (URLRequest?) -> Void) {
        completionHandler(nil)
    }

    func send(_ request: URLRequest) async throws -> (Int, Data) {
        let config = URLSessionConfiguration.ephemeral
        config.httpShouldSetCookies = false
        config.httpCookieStorage = nil
        config.urlCache = nil
        config.urlCredentialStorage = nil
        config.timeoutIntervalForResource = min(95,max(30,request.timeoutInterval+5))
        let session = URLSession(configuration: config, delegate: self, delegateQueue: nil)
        defer { session.finishTasksAndInvalidate() }
        let (data, response) = try await session.data(for: request)
        guard let http = response as? HTTPURLResponse, http.url == request.url else {
            throw AccountFailure.server
        }
        return (http.statusCode, data)
    }
}

struct AccountUser: Codable, Equatable {
    let id: UUID
    let email: String
    let displayName: String
}

struct AccountSession: Codable {
    let access: String
    let refresh: String
    let expires: Date
    var user: AccountUser
    var recovery: Bool
}

struct AccountLink: Codable {
    let purpose: AccountPurpose
    let email: String
    let verifier: String
    let sent: Date
    let owner: UUID?
    var candidate: AccountSession?
}

struct AccountState: Codable {
    var session: AccountSession?
    var link: AccountLink?
}

protocol AccountStore {
    func load() throws -> AccountState
    func save(_ state: AccountState) throws
}

struct AccountAPI {
    typealias Object = [String: Any]
    let config: AccountConfiguration
    let transport: AccountTransport

    func call(_ route: String, method: String = "POST", token: String? = nil,
              body: Object = [:], redirect: AccountPurpose? = nil) async throws -> Object {
        let prefix = route == "delete-account" ? "/functions/v1/" : "/auth/v1/"
        guard var parts = URLComponents(url: config.origin, resolvingAgainstBaseURL: false) else {
            throw AccountFailure.configuration
        }
        let path = route.split(separator: "?", maxSplits: 1)
        parts.path = prefix + String(path[0])
        if path.count == 2 { parts.query = String(path[1]) }
        if let redirect { parts.queryItems = [URLQueryItem(name: "redirect_to", value: config.redirect(redirect))] }
        guard let url = parts.url else { throw AccountFailure.configuration }
        var request = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 20)
        request.httpMethod = method
        request.setValue(config.publishableKey, forHTTPHeaderField: "apikey")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue("no-store", forHTTPHeaderField: "Cache-Control")
        if let token { request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }
        if method != "GET" { request.httpBody = try JSONSerialization.data(withJSONObject: body) }
        let result: (Int, Data)
        do { result = try await transport.send(request) }
        catch is URLError { throw AccountFailure.offline }
        catch { throw AccountFailure.server }
        let (status, data) = result
        guard data.count <= 262144 else { throw AccountFailure.server }
        let json = (try? JSONSerialization.jsonObject(with: data)) as? Object
        if status == 429 { throw AccountFailure.rate }
        if route == "user", method == "GET",
           [400, 403].contains(status) || (status == 404 && json?["error_code"] as? String == "user_not_found") {
            throw AccountFailure.expired
        }
        if status == 404 || status >= 500 { throw AccountFailure.unavailable }
        guard (200..<300).contains(status) else {
            if status < 400 { throw AccountFailure.server }
            if route == "token?grant_type=password" { throw AccountFailure.credentials }
            if route == "token?grant_type=pkce" { throw AccountFailure.link }
            if route == "token?grant_type=refresh_token" || status == 401 { throw AccountFailure.expired }
            switch json?["error_code"] as? String {
            case "weak_password": throw AccountFailure.invalidPassword
            case "same_password": throw AccountFailure.samePassword
            case "over_email_send_rate_limit": throw AccountFailure.rate
            default: throw AccountFailure.server
            }
        }
        if data.isEmpty { return [:] }
        guard let json else { throw AccountFailure.server }
        return json
    }

    static func identity(_ object: Object, matching id: UUID? = nil) throws -> AccountUser {
        guard let raw = object["id"] as? String, let uuid = UUID(uuidString: raw),
              id == nil || id == uuid, object["is_anonymous"] == nil || object["is_anonymous"] as? Bool == false,
              let confirmed = object["email_confirmed_at"] as? String,
              let address = object["email"] as? String, AccountRules.validEmail(address) else {
            throw AccountFailure.credentials
        }
        let timestamp = ISO8601DateFormatter()
        if timestamp.date(from: confirmed) == nil {
            timestamp.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
            guard timestamp.date(from: confirmed) != nil else { throw AccountFailure.credentials }
        }
        let metadata = object["user_metadata"] as? Object
        let name = (metadata?["display_name"] as? String) ?? ""
        return AccountUser(id: uuid, email: address, displayName: String(name.prefix(60)))
    }

    static func session(_ object: Object, now: Date, matching id: UUID? = nil,
                        recovery: Bool = false) throws -> AccountSession {
        guard let access = object["access_token"] as? String, !access.isEmpty,
              let refresh = object["refresh_token"] as? String, !refresh.isEmpty,
              let seconds = object["expires_in"] as? Int, (1...604800).contains(seconds),
              let identity = object["user"] as? Object else { throw AccountFailure.server }
        var expires = now.addingTimeInterval(Double(seconds))
        if let timestamp = object["expires_at"] {
            guard let epoch = timestamp as? Int else { throw AccountFailure.server }
            expires = min(expires, Date(timeIntervalSince1970: Double(epoch)))
            guard expires > now else { throw AccountFailure.expired }
        }
        return AccountSession(access: access, refresh: refresh,
                              expires: expires,
                              user: try Self.identity(identity, matching: id), recovery: recovery)
    }
}
