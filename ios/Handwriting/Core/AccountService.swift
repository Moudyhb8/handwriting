import Foundation

enum AccountAction {
    case restore, callback(URL), cancelPending, signOut, signOutOthers
    case signIn(String, String), signUp(String, String, String, String)
    case resend(String), forgot(String), reset(String)
    case profile(String, String), password(String, String), email(String, String), delete(String)
}

enum AccountNotice {
    case signedIn, checkMail, otherInbox, changed, signedOut, localSignOut, otherSessions, deleted, discarded
}

/// A capability for one verified sign-in. It contains no token and is never persisted.
/// Background renderers and system export callbacks may outlive their SwiftUI views.
final class StudioAccess: @unchecked Sendable, Identifiable {
    let id = UUID()
    let owner: UUID
    private let lock = NSLock()
    private var deadline: Date?
    private var limit: ContinuousClock.Instant

    fileprivate init(_ session: AccountSession) {
        owner = session.user.id
        deadline = session.expires
        limit = .now.advanced(by: .seconds(max(0, session.expires.timeIntervalSinceNow)))
    }

    var remaining: Duration {
        lock.withLock {
            guard let deadline else { return .zero }
            return max(.zero, min(.seconds(deadline.timeIntervalSinceNow), ContinuousClock.now.duration(to: limit)))
        }
    }

    var valid: Bool { remaining > .zero }

    func check() throws {
        guard valid else { throw AccountFailure.expired }
    }

    fileprivate func renew(until expiry: Date) {
        lock.withLock {
            guard deadline != nil, deadline != expiry else { return }
            deadline = expiry
            limit = .now.advanced(by: .seconds(max(0, expiry.timeIntervalSinceNow)))
        }
    }

    fileprivate func revoke() {
        lock.withLock { deadline = nil }
    }
}

/// All mutations pass through one operation. An actor hop during a network call must not
/// allow an earlier response to replace a different account or rotate a token twice.
@MainActor
final class AccountService {
    private let api: AccountAPI
    private let store: AccountStore
    private let proof: () -> AccountProof
    private let now: () -> Date
    private var loaded = false
    private var running = false
    private(set) var state = AccountState()
    private(set) var access: StudioAccess?

    init(api: AccountAPI, store: AccountStore, proof: @escaping () -> AccountProof,
         now: @escaping () -> Date = Date.init) {
        self.api = api
        self.store = store
        self.proof = proof
        self.now = now
    }

    var resendAt: Date? { state.link?.sent.addingTimeInterval(60) }

    // Keep requests bound to the exact login that initiated the action. Do not block
    // sign-out while the network is in flight, or accept its result after an account switch.
    func withStudioSession<T>(_ expected: StudioAccess,
                              perform: (AccountAPI, String) async throws -> T) async throws -> T {
        guard !running else { throw AccountFailure.busy }
        guard access === expected, expected.valid, let session = state.session,
              !session.recovery, session.user.id == expected.owner, session.expires > now()
        else { throw AccountFailure.expired }
        try Task.checkCancellation()
        let result = try await perform(api, session.access)
        try Task.checkCancellation()
        guard access === expected, expected.valid else { throw AccountFailure.expired }
        return result
    }

    func lockStudio() {
        access?.revoke()
        access = nil
    }

    private func admitVerifiedSession() {
        guard let session = state.session, !session.recovery, session.expires > now() else {
            lockStudio()
            return
        }
        if let access, access.valid, access.owner == session.user.id {
            access.renew(until: session.expires)
        } else {
            lockStudio()
            access = StudioAccess(session)
        }
    }

    private func save(_ session: AccountSession? = nil, _ link: AccountLink? = nil) throws {
        let next = AccountState(session: session, link: link)
        do { try store.save(next) }
        catch { throw AccountFailure.storage }
        state = next
    }

    private func load() throws {
        if !loaded {
            do { state = try store.load() }
            catch let failure as AccountFailure { throw failure }
            catch { throw AccountFailure.storage }
            loaded = true
        }
        if let link = state.link, !(0..<3600).contains(now().timeIntervalSince(link.sent)) {
            try save(state.session)
        }
    }

    @discardableResult
    func perform(_ action: AccountAction) async throws -> AccountNotice? {
        guard !running else { throw AccountFailure.busy }
        running = true
        defer { running = false }
        if case .signOut = action { lockStudio() }
        if access?.valid == false { lockStudio() }
        do {
            let result = try await handle(action)
            // Loading a cached session alone can never grant access. A restore must finish
            // GET /user. Neither a link notice nor a recovery grant opens the studio.
            switch action {
            case .restore, .signIn:
                admitVerifiedSession()
            case .callback where result == .signedIn || result == .changed:
                admitVerifiedSession()
            default:
                if access != nil { admitVerifiedSession() }
            }
            return result
        } catch {
            if case .restore = action { lockStudio() }
            if state.session == nil || state.session?.recovery == true ||
                (error as? AccountFailure) == .storage || (error as? AccountFailure) == .expired ||
                access?.valid == false {
                lockStudio()
            }
            throw error
        }
    }

    private func handle(_ action: AccountAction) async throws -> AccountNotice? {
        try load()
        switch action {
        case .restore:
            if let link = state.link, let candidate = link.candidate {
                return try await complete(link, candidate)
            }
            if state.session != nil { _ = try await active(allowRecovery: true, verify: true) }
            return nil
        case .signUp(let email, let password, let name, let language):
            guard AccountRules.validPassword(password) else { throw AccountFailure.invalidPassword }
            let metadata = try profileData(name, language)
            return try await send(email, .confirm, "signup", ["password": password, "data": metadata])
        case .resend(let email):
            return try await send(email, .confirm, "resend", ["type": "signup"])
        case .forgot(let email):
            return try await send(email, .reset, "recover", [:])
        case .signIn(let email, let password):
            guard state.session == nil else { throw AccountFailure.credentials }
            let session = try await grant(email, password)
            do { try save(session) }
            catch {
                _ = await revoke(session)
                throw error
            }
            return .signedIn
        case .callback(let url):
            guard var link = state.link, link.candidate == nil else { throw AccountFailure.link }
            // GoTrue sends a notice after the first of the two confirmations. It grants no privileges.
            if link.purpose == .email, api.config.isFirstEmailNotice(url) {
                return .otherInbox
            }
            let code = try api.config.code(url, for: link.purpose)
            let result = try await api.call("token?grant_type=pkce",
                body: ["auth_code": code, "code_verifier": link.verifier])
            let candidate = try AccountAPI.session(result, now: now(), matching: link.owner,
                                                   recovery: link.purpose == .reset)
            // Persist only in the pending slot. A lost connection after this one-use exchange
            // can be resumed with GET /user, never by replaying the code.
            link.candidate = candidate
            try save(state.session, link)
            return try await complete(link, candidate)
        case .cancelPending:
            let candidate = state.link?.candidate
            try save(state.session)
            if let candidate { _ = await revoke(candidate) }
            return .discarded
        case .reset(let password):
            guard AccountRules.validPassword(password) else { throw AccountFailure.invalidPassword }
            guard let session = state.session, session.recovery else { throw AccountFailure.expired }
            let fresh = try await active(allowRecovery: true)
            _ = try await update(fresh, ["password": password])
            try save()
            _ = await revoke(fresh)
            return .changed
        case .profile(let name, let language):
            let data = try profileData(name, language)
            let current = try await active()
            let updated = try await update(current, ["data": data])
            try save(updated, state.link)
            return .changed
        case .password(let old, let new):
            guard AccountRules.validPassword(new) else { throw AccountFailure.invalidPassword }
            guard !old.utf8.elementsEqual(new.utf8) else { throw AccountFailure.samePassword }
            let session = try await reauthenticate(old)
            let updated = try await update(session, ["current_password": old, "password": new])
            try save(updated)
            return .changed
        case .email(let password, let raw):
            let email = try checkedAddress(raw)
            guard let original = state.session, !original.recovery,
                  !same(email, original.user.email) else { throw AccountFailure.invalidEmail }
            let current = try await reauthenticate(password)
            let pair = proof()
            let reply = try await api.call("user", method: "PUT", token: current.access,
                body: ["email": email, "code_challenge": pair.challenge, "code_challenge_method": "s256"],
                redirect: .email)
            let user = try AccountAPI.identity(reply, matching: current.user.id)
            guard same(user.email, current.user.email) else {
                try save()
                throw AccountFailure.configuration
            }
            try save(current, AccountLink(purpose: .email, email: email, verifier: pair.verifier,
                                          sent: now(), owner: current.user.id))
            return .checkMail
        case .delete(let password):
            let session = try await reauthenticate(password)
            let result = try await api.call("delete-account", token: session.access)
            guard result["deleted"] as? Bool == true else { throw AccountFailure.server }
            lockStudio()
            try save()
            return .deleted
        case .signOut:
            let old = state.session
            let candidate = state.link?.candidate
            try save()
            if let candidate { _ = await revoke(candidate) }
            if let old, !(await revoke(old)) { return .localSignOut }
            return .signedOut
        case .signOutOthers:
            let session = try await active()
            _ = try await api.call("logout?scope=others", token: session.access)
            return .otherSessions
        }
    }

    private func checkedAddress(_ raw: String) throws -> String {
        guard AccountRules.validEmail(raw) else { throw AccountFailure.invalidEmail }
        return AccountRules.address(raw)
    }

    private func same(_ a: String, _ b: String) -> Bool {
        a.caseInsensitiveCompare(b) == .orderedSame
    }

    private func profileData(_ raw: String, _ language: String) throws -> [String: String] {
        let name = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard name.unicodeScalars.count <= 60, !name.unicodeScalars.contains(where: {
            CharacterSet.controlCharacters.contains($0)
        }), ["de", "en"].contains(language) else { throw AccountFailure.invalidName }
        return ["display_name": name, "language": language]
    }

    private func send(_ raw: String, _ purpose: AccountPurpose, _ route: String,
                      _ fields: AccountAPI.Object) async throws -> AccountNotice {
        guard state.session == nil, state.link?.candidate == nil else { throw AccountFailure.credentials }
        let email = try checkedAddress(raw)
        if let next = resendAt, next > now() { throw AccountFailure.rate }
        let pair = proof()
        var body = fields
        body["email"] = email
        body["code_challenge"] = pair.challenge
        body["code_challenge_method"] = "s256"
        let reply = try await api.call(route, body: body, redirect: purpose)
        guard reply["access_token"] == nil else {
            if let session = try? AccountAPI.session(reply, now: now()) { _ = await revoke(session) }
            throw AccountFailure.configuration
        }
        try save(nil, AccountLink(purpose: purpose, email: email, verifier: pair.verifier,
                                  sent: now(), owner: nil))
        return .checkMail
    }

    private func grant(_ raw: String, _ password: String) async throws -> AccountSession {
        let email = try checkedAddress(raw)
        guard !password.isEmpty else { throw AccountFailure.credentials }
        let reply = try await api.call("token?grant_type=password", body: ["email": email, "password": password])
        let session = try AccountAPI.session(reply, now: now())
        guard same(email, session.user.email) else {
            _ = await revoke(session)
            throw AccountFailure.credentials
        }
        return session
    }

    private func reauthenticate(_ password: String) async throws -> AccountSession {
        guard let old = state.session, !old.recovery else { throw AccountFailure.expired }
        let session = try await grant(old.user.email, password)
        guard old.user.id == session.user.id else {
            _ = await revoke(session)
            throw AccountFailure.credentials
        }
        do { try save(session) }
        catch {
            _ = await revoke(session)
            throw error
        }
        _ = await revoke(old)
        return session
    }

    private func revoke(_ session: AccountSession) async -> Bool {
        do {
            _ = try await api.call("logout?scope=local", token: session.access)
            return true
        } catch { return false }
    }

    private func update(_ session: AccountSession, _ body: AccountAPI.Object) async throws -> AccountSession {
        var changed = session
        let result = try await api.call("user", method: "PUT", token: session.access, body: body)
        changed.user = try AccountAPI.identity(result, matching: session.user.id)
        return changed
    }

    private func verified(_ session: AccountSession) async throws -> AccountSession {
        let reply = try await api.call("user", method: "GET", token: session.access)
        var verified = session
        verified.user = try AccountAPI.identity(reply, matching: session.user.id)
        return verified
    }

    private func complete(_ link: AccountLink, _ candidate: AccountSession) async throws -> AccountNotice {
        let checked: AccountSession
        do {
            guard candidate.expires > now(), link.owner == state.session?.user.id,
                  same(candidate.user.email, link.email) else { throw AccountFailure.link }
            checked = try await verified(candidate)
            guard same(checked.user.email, link.email) else { throw AccountFailure.link }
        } catch let error as AccountFailure where [.expired, .link, .credentials].contains(error) {
            try save(state.session)
            _ = await revoke(candidate)
            throw AccountFailure.link
        }
        let previous = state.session
        try save(checked)
        if let previous, previous.access != checked.access { _ = await revoke(previous) }
        return link.purpose == .email ? .changed : .signedIn
    }

    private func active(allowRecovery: Bool = false, verify: Bool = false) async throws -> AccountSession {
        guard var current = state.session, allowRecovery || !current.recovery else {
            throw AccountFailure.expired
        }
        do {
            if current.recovery {
                guard current.expires > now() else { throw AccountFailure.expired }
            } else if current.expires.timeIntervalSince(now()) <= 60 {
                let reply = try await api.call("token?grant_type=refresh_token", body: ["refresh_token": current.refresh])
                current = try AccountAPI.session(reply, now: now(), matching: current.user.id)
                // Save the rotated pair before a follow-up network operation can fail.
                try save(current, state.link)
            }
            if verify {
                let checked = try await verified(current)
                if checked.user != current.user { try save(checked, state.link) }
                return checked
            }
            return current
        } catch let error as AccountFailure where [.expired, .credentials].contains(error) {
            try save()
            throw AccountFailure.expired
        }
    }
}
