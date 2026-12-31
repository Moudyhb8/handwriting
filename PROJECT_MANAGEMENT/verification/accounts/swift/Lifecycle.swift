// Linux test executable only. No account data may be written outside the private pipes.
import Foundation
import FoundationNetworking

private func relay(_ object: [String: String]) -> [String: String] {
    let encoded = try! JSONEncoder().encode(object)
    FileHandle.standardOutput.write(encoded + Data([10]))
    guard let line = readLine(), let result = try? JSONDecoder().decode([String: String].self, from: Data(line.utf8)) else {
        exit(2)
    }
    return result
}

private func newProof() -> AccountProof {
    let pair = relay(["action": "proof"])
    return AccountProof(verifier: pair["verifier"]!, challenge: pair["challenge"]!)
}

private struct Lab: AccountTransport {
    func send(_ request: URLRequest) async throws -> (Int, Data) {
        let response = relay(["action": "http", "url": request.url!.absoluteString, "method": request.httpMethod!,
                              "authorization": request.value(forHTTPHeaderField: "Authorization") ?? "",
                              "body": (request.httpBody ?? Data()).base64EncodedString()])
        return (Int(response["status"]!)!, Data(base64Encoded: response["data"]!)!)
    }
}

private final class Store: AccountStore {
    private var data = Data()
    func load() throws -> AccountState {
        if data.isEmpty { return AccountState() }
        return try JSONDecoder().decode(AccountState.self, from: data)
    }
    func save(_ state: AccountState) throws { data = try JSONEncoder().encode(state) }
}

@main
struct Exercise {
    @MainActor static func main() async {
        var phase = 0
        do {
            let fixture = relay(["action": "fixture"])
            let email = fixture["email"]!, next = fixture["next"]!
            let password = " " + UUID().uuidString + " "
            let replacement = UUID().uuidString, last = UUID().uuidString
            let config = AccountConfiguration(url: "https://localhost:56343", key: "sb_publishable_loopback_test",
                                              scheme: "com.handscript.app.authpreview.auth")!
            let api = AccountAPI(config: config, transport: Lab())
            let store = Store()
            func open(_ kind: String, _ email: String) -> URL {
                let text = relay(["action": "mail", "email": email, "kind": kind])["location"]!
                return URL(string: text)!
            }
            var account = AccountService(api: api, store: store, proof: newProof)
            phase = 1
            try await account.perform(.signUp(" " + email + " ", password, "", "de"))
            guard account.state.session == nil && account.state.link?.purpose == .confirm,
                  account.access == nil else { throw AccountFailure.server }
            let confirmation = open("signup", email)
            account = AccountService(api: api, store: store, proof: newProof)
            try await account.perform(.callback(confirmation))
            guard let first = account.state.session?.user.id, account.access?.valid == true else { throw AccountFailure.server }
            do { try await account.perform(.callback(confirmation)); throw AccountFailure.server }
            catch AccountFailure.link {}
            phase = 2
            try await account.perform(.profile("Test Profil", "en"))
            account = AccountService(api: api, store: store, proof: newProof)
            guard account.access == nil else { throw AccountFailure.server }
            try await account.perform(.restore)
            guard account.state.session?.user.displayName == "Test Profil",
                  let previous = account.access, previous.valid else { throw AccountFailure.server }
            try await account.perform(.signOutOthers)
            phase = 3
            try await account.perform(.password(password, replacement))
            try await account.perform(.signOut)
            guard !previous.valid, account.access == nil else { throw AccountFailure.server }
            do { try await account.perform(.signIn(email, password)); throw AccountFailure.server }
            catch AccountFailure.credentials {}
            try await account.perform(.signIn(email, replacement))
            guard !previous.valid, account.access?.valid == true else { throw AccountFailure.server }
            phase = 4
            try await account.perform(.email(replacement, next))
            let firstLink = open("email_change", email)
            let notice = try await account.perform(.callback(firstLink))
            guard notice == .otherInbox, account.state.link?.purpose == .email else { throw AccountFailure.link }
            let changed = open("email_change", next)
            try await account.perform(.callback(changed))
            guard account.state.session?.user.id == first, account.state.session?.user.email == next else {
                throw AccountFailure.server
            }
            try await account.perform(.signOut)
            phase = 5
            _ = relay(["action": "cooldown"])
            try await account.perform(.forgot(next))
            try await account.perform(.callback(open("recovery", next)))
            guard account.state.session?.recovery == true, account.access == nil else { throw AccountFailure.server }
            do { try await account.perform(.delete(replacement)); throw AccountFailure.server }
            catch AccountFailure.expired {}
            try await account.perform(.reset(last))
            guard account.access == nil else { throw AccountFailure.server }
            try await account.perform(.signIn(next, last))
            guard let final = account.access, final.valid else { throw AccountFailure.server }
            phase = 6
            do { try await account.perform(.delete(replacement)); throw AccountFailure.server }
            catch AccountFailure.credentials {}
            try await account.perform(.delete(last))
            guard account.state.session == nil, account.state.link == nil,
                  account.access == nil, !final.valid else { throw AccountFailure.server }
            do { try await account.perform(.signIn(next, last)); throw AccountFailure.server }
            catch AccountFailure.credentials {}
            _ = relay(["action": "done"])
        } catch {
            _ = relay(["action": "failed", "phase": String(phase),
                       "error": String(describing: error as? AccountFailure ?? .server)])
            exit(1)
        }
    }
}
