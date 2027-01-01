import Combine
import Foundation
import Security
import CryptoKit
import Network

/// One non-synchronizing, device-only record ties the active session and the outstanding
/// email flow to a single Supabase project. Updating it does not delete the old item first.
struct AccountKeychain: AccountStore {
    let origin: URL

    private var query: [String: Any] {
        [kSecClass as String: kSecClassGenericPassword,
         kSecAttrService as String: (Bundle.main.bundleIdentifier ?? "com.handscript.app") + ".supabase",
         kSecAttrAccount as String: origin.absoluteString,
         kSecAttrSynchronizable as String: false]
    }

    func load() throws -> AccountState {
        var search = query
        search[kSecReturnData as String] = true
        search[kSecMatchLimit as String] = kSecMatchLimitOne
        var item: CFTypeRef?
        let status = SecItemCopyMatching(search as CFDictionary, &item)
        if status == errSecItemNotFound { return AccountState() }
        guard status == errSecSuccess, let bytes = item as? Data else { throw AccountFailure.storage }
        do { return try JSONDecoder().decode(AccountState.self, from: bytes) }
        catch {
            // Corrupt local credentials must not prevent a new login. Never touch the library.
            try save(AccountState())
            throw AccountFailure.expired
        }
    }

    func save(_ state: AccountState) throws {
        if state.session == nil && state.link == nil {
            let status = SecItemDelete(query as CFDictionary)
            guard status == errSecSuccess || status == errSecItemNotFound else { throw AccountFailure.storage }
            return
        }
        let fields: [String: Any] = [
            kSecValueData as String: try JSONEncoder().encode(state),
            kSecAttrAccessible as String: kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        ]
        var status = SecItemUpdate(query as CFDictionary, fields as CFDictionary)
        if status == errSecItemNotFound {
            let insert = query.merging(fields) { _, value in value }
            status = SecItemAdd(insert as CFDictionary, nil)
        }
        guard status == errSecSuccess else { throw AccountFailure.storage }
    }
}

@MainActor
final class AccountModel: ObservableObject {
    enum Connection { case loading, ready, offline, unavailable }
    @Published private(set) var connection: Connection = .loading
    @Published private(set) var index: AccountIndex?
    @Published var registering = false
    private var introSeen: UUID?
    private var generation = 0
    private var reachable = true
    private let network = NWPathMonitor()
    @Published var presented = false
    @Published private(set) var busy = false
    @Published private(set) var message: String?
    @Published private(set) var user: AccountUser?
    @Published private(set) var access: StudioAccess?
    @Published private(set) var hasStoredSession = false
    var unlocked: Bool { access?.valid == true }
    @Published private(set) var pending: AccountPurpose?
    @Published private(set) var pendingEmail: String?
    @Published private(set) var recovery = false
    @Published private(set) var canResume = false
    @Published private(set) var canResend = true
    let privacyURL: URL?
    private let service: AccountService?
    private let scheme: String
    private var deferredLink: URL?
    private var countdown: Task<Void, Never>?
    private var expiryTask: Task<Void, Never>?
    var configured: Bool { service != nil }
    private var language: String { tr("de", "en") }

    init() {
        let bundle = Bundle.main
        func value(_ key: String) -> String { bundle.object(forInfoDictionaryKey: key) as? String ?? "" }
        scheme = (bundle.bundleIdentifier ?? "com.handscript.app") + ".auth"
        privacyURL = AccountRules.https(value("HWAccountPrivacyURL"))
        #if DEBUG
        let env = ProcessInfo.processInfo.environment
        if env["HW_UI_FIXTURE"] != nil || env["XCTestConfigurationFilePath"] != nil {
            service = nil
            return
        }
        #endif
        guard let config = AccountConfiguration(url: value("HWSupabaseURL"),
                                               key: value("HWSupabasePublishableKey"), scheme: scheme) else {
            service = nil
            return
        }
        service = AccountService(api: AccountAPI(config: config, transport: AccountHTTP()),
                                 store: AccountKeychain(origin: config.origin), proof: AccountProof.new)
        network.pathUpdateHandler = { [weak self] path in
            let available = path.status == .satisfied
            Task { @MainActor in
                guard let self, self.reachable != available else { return }
                self.reachable = available
                if !available { self.suspendAccess(.offline) }
                else { await self.restore() }
            }
        }
        network.start(queue: DispatchQueue(label: "handwriting.connection"))
    }

    private func suspendAccess(_ reason: Connection) {
        generation += 1
        service?.lockStudio()
        access = nil
        index = nil
        user = nil
        connection = reason
    }

    func completeIntro() {
        guard let access, let service else { return }
        introSeen = access.id
        index?.intro = 1
        Task {
            _ = try? await service.flow("intro", ["operation": UUID().uuidString], access: access)
        }
    }

    func refreshIndex() async throws {
        guard let service, let login = service.access else { throw AccountFailure.expired }
        var next = try await service.index(login)
        guard login.valid, login === service.access, reachable else { throw AccountFailure.offline }
        if introSeen == login.id { next.intro = 1 }
        if index?.owner != next.owner || next.cursor >= (index?.cursor ?? 0) { index = next }
    }

    func download(_ row: AccountIndex.Entry, login: StudioAccess) async throws -> InkProfile {
        try await inkService(for: login).downloadProfile(row, access: login)
    }

    func transferPDF(id:UUID, revision:Int, upload:Data?, operation:UUID, login:StudioAccess) async throws -> (data:Data,revision:Int) {
        try await inkService(for:login).accountPDF(id:id,revision:revision,upload:upload,operation:operation,access:login) { data in
            SHA256.hash(data:data).map { String(format:"%02x",$0) }.joined()
        }
    }

    func review(_ book: Notebook, revision: Int, block: ReviewBlock, instruction: String, revise: Bool,
                operation: UUID, consent: Bool, login: StudioAccess) async throws -> ReviewReply {
        try await inkService(for:login).review(book,revision:revision,block:block,instruction:instruction,
            revise:revise,english:tr("de","en")=="en",operation:operation,consent:consent,access:login)
    }

    func solve(_ pages: [Int: Data], english: Bool, resultsOnly: Bool, operation: UUID,
               login: StudioAccess) async throws -> Notebook {
        try await inkService(for: login).solve(pages, english: english, resultsOnly: resultsOnly,
                                               operation: operation, access: login)
    }

    func downloadNote(_ row: AccountIndex.Entry, login: StudioAccess) async throws -> Notebook {
        let data = try await inkService(for: login).flow("get",
            ["id": row.id.uuidString, "revision": row.revision], access: login)
        return try AccountNote.decode(data, item: row)
    }

    func mutate(_ action: String, id: UUID, revision: Int, operation: UUID,
                fields: AccountAPI.Object = [:], login: StudioAccess) async throws -> Int {
        let result = try await inkService(for: login).changeFlow(action, id: id, revision: revision,
            operation: operation, fields: fields, access: login)
        try await refreshIndex()
        return result
    }

    func clearMessage() { message = nil }

    func open(_ url: URL) {
        guard configured, url.scheme == scheme, url.host == "callback" else { return }
        presented = true
        deferredLink = url
        Task { await handlePendingURL() }
    }

    private func handlePendingURL() async {
        guard !busy, let url = deferredLink else { return }
        deferredLink = nil
        await execute(.callback(url))
    }

    func restore(quiet: Bool = false) async {
        guard configured, !busy, reachable else { return }
        if !quiet { connection = .loading }
        if !unlocked { access = nil }
        await execute(.restore, quiet: true)
    }

    func renewIfNeeded() async {
        guard let service, !busy else { return }
        let expiry = service.state.session?.expires.timeIntervalSinceNow
        let overdue = service.state.link.map { Date().timeIntervalSince($0.sent) >= 3600 } ?? false
        if unlocked || overdue || (expiry ?? .infinity) <= (recovery ? 0 : 60) { await restore(quiet: true) }
    }

    func signIn(email: String, password: String) async { await execute(.signIn(email, password)) }
    func signUp(email: String, password: String, name: String) async {
        await execute(.signUp(email, password, name, language))
    }
    func resend() async { if let pendingEmail { await execute(.resend(pendingEmail)) } }
    func resendConfirmation(email: String) async { await execute(.resend(email)) }
    func forgot(email: String) async { await execute(.forgot(email)) }
    func reset(password: String) async { await execute(.reset(password)) }
    func cancelPending() async { await execute(.cancelPending) }
    func updateName(_ name: String) async -> Bool { await execute(.profile(name, language)) }
    func changePassword(current: String, new: String) async -> Bool { await execute(.password(current, new)) }
    func changeEmail(current: String, email: String) async { await execute(.email(current, email)) }
    func delete(password: String) async { await execute(.delete(password)) }
    func signOut() async {
        guard !busy else { return }
        deferredLink = nil
        access = nil
        await execute(.signOut)
    }
    func signOutOthers() async { await execute(.signOutOthers) }

    private func inkService(for login: StudioAccess) throws -> AccountService {
        guard let service, unlocked, access === login else { throw InkVaultFailure.expired }
        return service
    }

    func listInk(access: StudioAccess) async throws -> [SavedInk] {
        try await inkService(for: access).listInk(access: access)
    }
    func saveInk(_ profile: InkProfile, access: StudioAccess) async throws {
        try await inkService(for: access).saveInk(profile, access: access)
    }
    func restoreInk(_ item: SavedInk, access: StudioAccess) async throws -> InkProfile {
        try await inkService(for: access).restoreInk(item, access: access)
    }
    func deleteInk(_ item: SavedInk, access: StudioAccess) async throws {
        try await inkService(for: access).deleteInk(item, access: access)
    }

    @discardableResult
    private func execute(_ action: AccountAction, quiet: Bool = false) async -> Bool {
        guard let service, !busy else { return false }
        let wasUnlocked = unlocked
        let ticket = generation
        busy = true
        if !quiet { message = nil }
        defer {
            reflect(service)
            if !wasUnlocked && unlocked && !quiet { presented = false }
            busy = false
            if deferredLink != nil { Task { await handlePendingURL() } }
        }
        do {
            if let notice = try await service.perform(action) {
                message = confirmation(notice)
            } else if quiet, service.state.session != nil {
                message = nil
            }
            guard ticket == generation && reachable else {
                suspendAccess(reachable ? .unavailable : .offline)
                return false
            }
            if service.access != nil {
                do { try await refreshIndex() }
                catch {
                    suspendAccess(reachable ? .unavailable : .offline)
                    throw error
                }
            } else { index = nil }
            connection = .ready
            return true
        } catch {
            if case .restore = action {
                if service.state.session != nil { suspendAccess(reachable ? .unavailable : .offline) }
                else { connection = reachable ? .ready : .offline }
            }
            message = explanation(error as? AccountFailure ?? .server)
            return false
        }
    }

    private func reflect(_ service: AccountService) {
        let state = service.state
        recovery = state.session?.recovery == true
        hasStoredSession = state.session != nil && !recovery
        access = service.access?.valid == true && index?.owner == service.access?.owner && connection == .ready ? service.access : nil
        user = unlocked ? state.session?.user : nil
        expiryTask?.cancel()
        if let access {
            // A rotated session may be stored before its verification request finishes.
            // Schedule the lock against the last verified access, even if the request failed.
            let delay = access.remaining
            expiryTask = Task { [weak self] in
                do { try await Task.sleep(for: delay) } catch { return }
                guard let self, self.access === access else { return }
                self.access = nil
                self.user = nil
                self.message = self.explanation(.expired)
            }
        }
        pending = state.link?.purpose
        pendingEmail = state.link?.email
        canResume = state.link?.candidate != nil
        countdown?.cancel()
        let delay = min(60, max(0, service.resendAt?.timeIntervalSinceNow ?? 0))
        canResend = delay <= 0
        if delay > 0 {
            countdown = Task { [weak self] in
                do { try await Task.sleep(for: .seconds(delay)) } catch { return }
                self?.canResend = true
            }
        }
    }

    private func confirmation(_ notice: AccountNotice) -> String {
        switch notice {
        case .signedIn: return tr("Bestätigung erfolgreich.", "Verification successful.")
        case .checkMail: return tr("Prüfe auch den Spam-Ordner.", "Check your spam folder too.")
        case .otherInbox: return tr("Öffne jetzt den Link im anderen Postfach.", "Now open the link in your other inbox.")
        case .changed: return tr("Änderung gespeichert.", "Changes saved.")
        case .signedOut: return tr("Du bist abgemeldet.", "You’re signed out.")
        case .localSignOut: return tr("Hier abgemeldet. Der Server konnte die Abmeldung nicht bestätigen.",
                                      "Signed out here. The server couldn’t confirm sign-out.")
        case .otherSessions: return tr("Andere Sitzungen wurden abgemeldet.", "Other sessions signed out.")
        case .deleted: return tr("Konto und gesicherte Schriften gelöscht. Die lokale Bibliothek bleibt auf dem Gerät gesperrt.",
                                 "Account and saved handwriting deleted. The local library remains locked on this device.")
        case .discarded: return tr("Anfrage auf diesem Gerät verworfen.", "Request discarded on this device.")
        }
    }

    private func explanation(_ failure: AccountFailure) -> String {
        switch failure {
        case .invalidEmail: return tr("Prüfe deine E-Mail-Adresse.", "Check your email address.")
        case .invalidPassword: return tr("Wähle ein stärkeres Passwort mit mindestens 8 Zeichen und höchstens 72 UTF-8-Bytes.",
                                         "Choose a stronger password with at least 8 characters and at most 72 UTF-8 bytes.")
        case .invalidName: return tr("Prüfe den Namen. Höchstens 60 Zeichen.", "Check your name. Up to 60 characters.")
        case .samePassword: return tr("Wähle ein anderes Passwort.", "Choose a different password.")
        case .credentials: return tr("Prüfe E-Mail, Passwort und Bestätigung.", "Check your email, password and confirmation.")
        case .link: return tr("Link ungültig oder abgelaufen. Prüfe bei einer Adressänderung beide Postfächer.",
                              "Invalid or expired link. For an address change, check both inboxes.")
        case .expired: return tr("Sitzung abgelaufen. Melde dich erneut an.", "Session expired. Sign in again.")
        case .rate: return tr("Bitte warte und versuche es später erneut.", "Please wait and try again later.")
        case .storage: return tr("Entsperre dein Gerät und versuche es erneut.", "Unlock your device and try again.")
        case .offline: return tr("Verbindung unterbrochen. Versuche es erneut.", "Connection interrupted. Try again.")
        case .configuration, .unavailable: return tr("Kontodienst derzeit nicht verfügbar.", "Account service currently unavailable.")
        case .busy, .server: return tr("Vorgang nicht bestätigt. Bitte später prüfen.", "Action not confirmed. Check again later.")
        }
    }
}
