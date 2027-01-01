import SwiftUI
import UniformTypeIdentifiers
import LocalAuthentication

@main
@MainActor
struct HandwritingApp: App {
    @StateObject private var account = AccountModel()
    @AppStorage("appLanguage") private var language = ""
    var body: some Scene {
        WindowGroup {
            StartView()
                .environmentObject(account)
                .environment(\.locale, language.isEmpty ? .autoupdatingCurrent : Locale(identifier: language))
                .tint(.hwAccent)
        }
    }
}

@MainActor
final class Studio: ObservableObject {
    @Published private(set) var archive = Archive()
    @Published private(set) var loaded = false
    @Published private(set) var loadFailed = false
    @Published private(set) var legacyAvailable = false
    @Published var problem: String?
    let library: Library
    let access: StudioAccess
    init(access: StudioAccess) {
        self.access = access
        #if DEBUG
        let env = ProcessInfo.processInfo.environment
        if env["HW_UI_FIXTURE"] != nil || env["XCTestConfigurationFilePath"] != nil {
            library = Library.personal(access: access, root: URL.temporaryDirectory.appendingPathComponent(UUID().uuidString))
            return
        }
        #endif
        let support = URL.applicationSupportDirectory.appendingPathComponent("Handwriting", isDirectory: true)
        library = Library.personal(access: access, root: support)
    }
    private weak var account: AccountModel?
    private var revisions = [UUID: Int]()
    private var activeID: UUID?
    private var updating = false
    func load(_ model: AccountModel) async {
        guard access.valid, !updating else { return }
        account = model
        updating = true
        defer { updating = false }
        loadFailed = false
        do {
            guard let index = model.index, index.owner == access.owner else { throw AccountFailure.expired }
            var snapshot = try await library.open()
            let delta = index.items.filter { $0.kind != "sample" && revisions[$0.id] != $0.revision }
            var changes: [LibraryChange] = []
            for item in delta {
                if item.kind == "document" {
                    if item.deleted { changes.append(.remove(item.id)) }
                    else { changes.append(.store(try await model.downloadNote(item, login: access), nil)) }
                } else if item.deleted {
                    if snapshot.profiles.contains(where: { $0.id == item.id }) { changes.append(.removeProfile(item.id)) }
                } else {
                    changes.append(.profile(try await model.download(item, login: access)))
                }
            }
            if let active = index.active, snapshot.activeID != active || !changes.isEmpty { changes.append(.select(active)) }
            for change in changes { snapshot = try await library.apply(change) }
            for row in delta { revisions[row.id] = row.revision }
            activeID = index.active
            legacyAvailable = (try? await library.legacyAvailable()) == true
            try access.check()
            if snapshot.revision >= archive.revision { archive = snapshot }
            loaded = true
        } catch {
            loaded = false
            loadFailed = true
            problem = tr("Deine Bibliothek konnte nicht geöffnet werden. Entsperre dein Gerät und versuche es erneut.",
                         "Your library could not be opened. Unlock your device and try again.")
        }
    }
    func adoptLegacy() async throws {
        try access.check()
        let context = LAContext()
        guard context.canEvaluatePolicy(.deviceOwnerAuthentication, error: nil) else {
            throw StudioError.message(tr("Richte zuerst einen Gerätecode ein, um die frühere Bibliothek zu schützen.",
                                         "Set a device passcode first to protect the earlier library."))
        }
        guard try await context.evaluatePolicy(.deviceOwnerAuthentication, localizedReason:
            tr("Frühere lokale Bibliothek diesem Konto zuordnen", "Assign the earlier local library to this account"))
        else { return }
        try access.check()
        let snapshot = try await library.adoptLegacy()
        try access.check()
        if snapshot.revision >= archive.revision { archive = snapshot }
        legacyAvailable = false
    }
    func revision(_ id: UUID) -> Int { revisions[id] ?? 0 }

    func transferPDF(_ id:UUID, upload:Data?, operation:UUID) async throws -> Data {
        try access.check()
        guard !updating, let account, let basis=revisions[id] else { throw SyncFailure.conflict }
        updating=true
        defer { updating=false }
        let result=try await account.transferPDF(id:id,revision:basis,upload:upload,operation:operation,login:access)
        try access.check()
        revisions[id]=result.revision
        if result.revision != basis { try await account.refreshIndex() }
        return result.data
    }

    func review(_ book: Notebook, revision: Int, block: ReviewBlock, instruction: String, revise: Bool,
                operation: UUID, consent: Bool) async throws -> ReviewReply {
        try access.check()
        guard let account, revisions[book.id] == revision, !updating else { throw SyncFailure.conflict }
        let reply = try await account.review(book,revision:revision,block:block,instruction:instruction,
            revise:revise,operation:operation,consent:consent,login:access)
        try access.check()
        guard revisions[book.id] == revision else { throw SyncFailure.conflict }
        return reply
    }

    func latestNote(_ id:UUID) async throws -> Notebook? {
        try access.check()
        guard let account, !updating else { throw AccountFailure.busy }
        try await account.refreshIndex()
        try access.check()
        guard let index=account.index, index.owner==access.owner,
              let item=index.items.first(where: { $0.id==id && $0.kind=="document" })
        else { throw SyncFailure.unsupported }
        if item.deleted { return nil }
        let note=try await account.downloadNote(item,login:access)
        try access.check()
        return note
    }

    private func sendNote(_ book: Notebook, _ account: AccountModel, operation:UUID=UUID()) async throws {
        let profileVersion = book.profileID.flatMap { revisions[$0] } ?? 0
        let content = try AccountNote.content(book, revision: profileVersion)
        let fields: [String: Any] = ["kind": "document", "title": book.title, "content": content]
        revisions[book.id] = try await account.mutate("put", id: book.id,
            revision: revisions[book.id] ?? 0, operation: operation, fields: fields, login: access)
    }

    func save(_ requested: LibraryChange, expected:Int?=nil, operation:UUID=UUID()) async throws {
        try access.check()
        guard !updating, let account else { throw AccountFailure.busy }
        updating = true
        defer { updating = false }
        let baseActive: Any = activeID.map { $0.uuidString as Any } ?? NSNull()
        let change: LibraryChange
        if case .duplicate(let id,let title)=requested,
           let source=archive.notebooks.first(where: { $0.id==id }), !source.hasOriginal {
            change = .store(try AccountNote.independent(source,id:UUID(),title:title),nil)
        } else { change=requested }
        switch change {
        case .store(let book, _) where !book.hasOriginal:
            if let expected, revision(book.id) != expected { throw SyncFailure.conflict }
            try await sendNote(book, account, operation:operation)
        case .rename(let id, let title) where revisions[id] != nil:
            guard var book = archive.notebooks.first(where: { $0.id == id }) else { throw SyncFailure.conflict }
            book.title = title
            try await sendNote(book, account)
        case .remove(let id) where revisions[id] != nil:
            revisions[id] = try await account.mutate("delete", id: id,
                revision: revisions[id] ?? 0, operation: UUID(), login: access)
        case .profile(let profile):
            let encoded = try InkSnapshot(profile).encoded()
            let fields: [String: Any] = ["kind": "profile", "title": try InkSnapshot.checkedName(profile.name),
                "content": ["ink": encoded], "makeActive": true, "baseActive": baseActive]
            revisions[profile.id] = try await account.mutate("put", id: profile.id,
                revision: revisions[profile.id] ?? 0, operation: UUID(), fields: fields, login: access)
            activeID = profile.id
        case .select(let id) where revisions[id] != nil:
            _ = try await account.mutate("activate", id: id, revision: revisions[id] ?? 0, operation: UUID(),
                fields: ["baseActive": baseActive], login: access)
            activeID = id
        case .removeProfile(let id) where revisions[id] != nil:
            revisions[id] = try await account.mutate("delete", id: id,
                revision: revisions[id] ?? 0, operation: UUID(), login: access)
            if activeID == id { activeID = nil }
        default: break
        }
        let snapshot = try await library.apply(change)
        try access.check()
        if snapshot.revision >= archive.revision { archive = snapshot }
    }
}

private enum Panel: Identifiable {
    case example, personal, profiles, inkLibrary, documents, setup(URL?), homework([URL]), route(URL)
    var id: String {
        switch self {
        case .example: return "example"
        case .personal: return "personal"
        case .profiles: return "profiles"
        case .inkLibrary: return "inkLibrary"
        case .documents: return "documents"
        case .setup: return "setup"
        case .homework: return "homework"
        case .route: return "route"
        }
    }
}

struct Workspace: Identifiable {
    var book: Notebook
    var source: Data?
    var basis = 0
    var id: UUID { book.id }
}

private enum NextAction {
    case panel(Panel), picker, open(Notebook), pdf(URL), edit(Workspace)
}

@MainActor
private struct StartView: View {
    @EnvironmentObject private var account: AccountModel
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        Group {
            if account.configured && (account.connection != .ready || scenePhase == .background) {
                VStack(spacing: 20) {
                    if account.connection == .loading || scenePhase == .background {
                        ProgressView(tr("Dein Konto wird geladen …", "Loading your account…"))
                    } else {
                        Text(account.connection == .offline
                             ? tr("Du brauchst eine Internetverbindung, um HANDWRITING zu nutzen.",
                                  "You need an internet connection to use HANDWRITING.")
                             : tr("Der Kontodienst ist gerade nicht erreichbar.",
                                  "The account service is currently unavailable."))
                            .font(.title2.bold()).multilineTextAlignment(.center)
                        Button(tr("Erneut versuchen", "Try again")) { Task { await account.restore() } }
                            .buttonStyle(PrimaryButton())
                        if account.hasStoredSession {
                            Button(tr("Hier abmelden", "Sign out here")) { Task { await account.signOut() } }
                        }
                    }
                }.padding().frame(maxWidth: 480)
            } else if let access = account.access, access.valid {
                // A new sign-in must never inherit a previous editor, picker, or presented document.
                SignedInStudio(access: access).id(access.id)
            } else {
                WelcomeView()
                    .sheet(isPresented: $account.presented) { AccountView() }
            }
        }
        .onOpenURL { url in
            if !url.isFileURL { account.open(url) }
        }
        .task(id: scenePhase) {
            guard scenePhase == .active, account.configured else { return }
            await account.restore()
            while !Task.isCancelled {
                do { try await Task.sleep(for: .seconds(30)) } catch { return }
                await account.renewIfNeeded()
            }
        }
    }
}

@MainActor
private struct SignedInStudio: View {
    @EnvironmentObject private var account: AccountModel
    @StateObject private var studio: Studio
    @AppStorage("appLanguage") private var language = ""
    init(access: StudioAccess) {
        _studio = StateObject(wrappedValue: Studio(access: access))
    }
    @State private var panel: Panel?
    @State private var editor: Workspace?
    @State private var picking = false
    @State private var pending: NextAction?
    @State private var staged: URL?
    @State private var incoming: URL?
    @State private var waitingForProfile: URL?
    @State private var waitingForHomework = false
    @State private var busy = false
    @State private var savingProfile = false
    @State private var setupError: String?
    @State private var confirmingLegacy = false

    private var active: InkProfile? { studio.archive.active }

    var body: some View {
        Group {
            if !studio.loaded {
                if !studio.loadFailed { ProgressView() }
                else { Button(tr("Erneut versuchen", "Try again")) { Task { await studio.load(account); presentIncoming() } } }
            } else {
                HomeView(example: { panel = .example }, personal: { panel = .personal },
                         profiles: { panel = .profiles }, inkLibrary: { panel = .inkLibrary },
                         documents: { panel = .documents },
                         homework: {
                             if active?.ready == true { panel = .homework([]) }
                             else { waitingForHomework = true; panel = .setup(nil) }
                         }, typed: { waitingForHomework = false; startPDF(nil) },
                         open: { run(.open($0)) })
                    .safeAreaInset(edge: .bottom) {
                        if studio.legacyAvailable {
                            Button(tr("Frühere Gerätedaten übernehmen", "Transfer earlier device data")) {
                                confirmingLegacy = true
                            }
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .background(.regularMaterial)
                        }
                    }
            }
        }
        .id(language)
        .disabled(busy)
        .alert(tr("Diese lokalen Daten gehören dir?", "Do you own this local library?"),
               isPresented: $confirmingLegacy) {
            Button(tr("Abbrechen", "Cancel"), role: .cancel) {}
            Button(tr("Zuordnung bestätigen", "Confirm transfer")) {
                Task {
                    busy = true
                    defer { busy = false }
                    do { try await studio.adoptLegacy() }
                    catch let error as LAError where [.userCancel, .systemCancel, .appCancel].contains(error.code) {}
                    catch { studio.problem = error.localizedDescription }
                }
            }
        } message: {
            let address = account.user?.email ?? ""
            Text(tr("Übernimm nur eigene Dokumente, Schriftproben und Namen. Nach der Gerätefreigabe gehören die früheren Daten auf diesem Gerät dauerhaft zu \(address), auch wenn du die Übernahme wiederholen musst. Es wird nichts hochgeladen.",
                    "Transfer only your own documents, handwriting and name. Once you unlock this device, the earlier data on it will be permanently assigned to \(address), even if you have to retry. Nothing is uploaded."))
        }
        .overlay { if busy { ProgressView().padding(24).background(.regularMaterial, in: Capsule()) } }
        .task(id: account.index?.cursor) {
            guard editor == nil && panel == nil else { return }
            await studio.load(account)
            presentIncoming()
        }
        .sheet(isPresented: Binding(
            get: { panel == nil && editor == nil && !picking && account.presented },
            set: { if !$0 && panel == nil { account.presented = false } }
        ), onDismiss: presentIncoming) {
            AccountView()
        }
        .sheet(item: $panel, onDismiss: resume) { item in
            switch item {
            case .example: ExampleView()
            case .personal: PersonalView()
            case .profiles: ProfilesView { queue(.picker) }
            case .inkLibrary: InkLibraryView()
            case .documents: DocumentsView { queue(.open($0)) }
            case .homework(let urls):
                HomeworkView(incoming: urls) { result in
                    var book = result
                    book.profileID = active?.id
                    queue(.edit(Workspace(book: book)))
                }
            case .setup(let url):
                ProfileSetup(initial: active, incoming: url) { profile in
                    guard !savingProfile else { return }
                    savingProfile = true
                    Task {
                        defer { savingProfile = false }
                        do {
                            try await studio.save(.profile(profile))
                            if profile.ready {
                                if waitingForHomework { waitingForHomework = false; queue(.panel(.homework([]))) }
                                else if let waitingForProfile { queue(.pdf(waitingForProfile)) }
                                else { queue(.picker) }
                            } else { panel = nil }
                        } catch { setupError = error.localizedDescription }
                    }
                }
                .disabled(savingProfile).interactiveDismissDisabled(savingProfile)
                .problem($setupError)
            case .route(let url):
                ImportOptions(url: url) { choice in
                    switch choice {
                    case .typed:
                        if active?.ready == true { queue(.pdf(url)) }
                        else {
                            waitingForProfile = url
                            queue(.panel(.setup(nil)))
                        }
                    case .profile: queue(.panel(.setup(url)))
                    case .exercises: queue(.panel(.homework([url])))
                    }
                }
            }
        }
        .fullScreenCover(item: $editor, onDismiss: resume) { workspace in
            DocumentEditor(workspace: workspace)
        }
        .fileImporter(isPresented: $picking, allowedContentTypes: [.pdf]) { result in
            switch result {
            case .success(let url): run(.pdf(url))
            case .failure(let error): studio.problem = error.localizedDescription
            }
        }
        .onOpenURL { url in
            guard url.isFileURL, studio.access.valid else { return }
            incoming = url
            presentIncoming()
        }
        .problem($studio.problem)
        .onDisappear { cleanStage() }
        .environmentObject(studio)
    }

    private func startPDF(_ url: URL?) {
        if active?.ready == true {
            if let url { run(.pdf(url)) } else { picking = true }
        } else {
            waitingForProfile = url
            panel = .setup(nil)
        }
    }

    private func queue(_ next: NextAction) {
        pending = next
        panel = nil
    }

    private func resume() {
        if let action = pending {
            pending = nil
            run(action)
        } else {
            cleanStage()
            Task {
                do {
                    try await account.refreshIndex()
                    guard panel == nil, editor == nil else { return }
                    await studio.load(account)
                    presentIncoming()
                } catch {
                    studio.problem = tr("Deine Dokumente konnten nicht aktualisiert werden.",
                                        "Your documents could not be refreshed.")
                }
            }
        }
    }

    private func cleanStage() {
        if let staged { try? FileManager.default.removeItem(at: staged.deletingLastPathComponent()) }
        staged = nil
        waitingForProfile = nil
    }

    private func presentIncoming() {
        guard studio.access.valid, studio.loaded, !busy, panel == nil, !account.presented, !picking, editor == nil, let url = incoming else { return }
        incoming = nil
        busy = true
        Task {
            defer { busy = false }
            do {
                let access = studio.access
                let stagedURL = try await Task.detached { try LocalImport.stage(url, access: access) }.value
                staged = stagedURL
                guard access.valid else { cleanStage(); return }
                panel = stagedURL.pathExtension.lowercased() == "json" ? .setup(stagedURL) : .route(stagedURL)
            } catch { studio.problem = error.localizedDescription }
        }
    }

    private func run(_ action: NextAction) {
        guard studio.access.valid else { cleanStage(); return }
        switch action {
        case .panel(let next): panel = next
        case .picker: cleanStage(); picking = true
        case .edit(let space): cleanStage(); editor = space
        case .open, .pdf:
            busy = true
            Task {
                defer { busy = false; cleanStage() }
                do {
                    if case .open(let book) = action {
                        guard studio.archive.notebooks.first(where: { $0.id==book.id })==book else {
                            throw SyncFailure.conflict
                        }
                        let basis=studio.revision(book.id)
                        let data = try await studio.library.read(book)
                        try studio.access.check()
                        editor = Workspace(book: book, source: data, basis:basis)
                    } else if case .pdf(let url) = action {
                        let access = studio.access
                        let data = try await Task.detached { try LocalImport.read(url, access: access) }.value
                        var title = String(url.deletingPathExtension().lastPathComponent.prefix(100))
                        if title.isEmpty || title.rangeOfCharacter(from: .controlCharacters) != nil { title = "Handwriting" }
                        let book = Notebook(title: title, profileID: active?.id, hasOriginal: true)
                        try studio.access.check()
                        editor = Workspace(book: book, source: data)
                    }
                } catch { studio.problem = error.localizedDescription }
            }
        }
    }
}

private enum LocalImport {
    static func read(_ url: URL, access: StudioAccess) throws -> Data {
        try access.check()
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        var error: NSError?
        var result: Result<Data, Error>?
        NSFileCoordinator(filePresenter: nil).coordinate(readingItemAt: url, options: [], error: &error) { file in
            result = Result {
                let limit = 40 * 1024 * 1024
                let handle = try FileHandle(forReadingFrom: file)
                defer { try? handle.close() }
                var bytes = Data()
                while let chunk = try handle.read(upToCount: 65_536), !chunk.isEmpty {
                    try Task.checkCancellation()
                    try access.check()
                    bytes.append(chunk)
                    if bytes.count > limit { break }
                }
                guard !bytes.isEmpty, bytes.count <= limit else {
                    throw StudioError.message(tr("Wähle eine Datei mit bis zu 40 MB.", "Choose a file up to 40 MB."))
                }
                return bytes
            }
        }
        if let error { throw error }
        guard let result else { throw CocoaError(.fileReadUnknown) }
        return try result.get()
    }

    static func stage(_ url: URL, access: StudioAccess) throws -> URL {
        let bytes = try read(url, access: access)
        try access.check()
        let dir = URL.temporaryDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: false)
        let destination = dir.appendingPathComponent(url.lastPathComponent)
        guard destination.deletingLastPathComponent().standardizedFileURL.path == dir.standardizedFileURL.path else {
            throw CocoaError(.fileReadInvalidFileName)
        }
        try bytes.write(to: destination, options: [.atomic, .completeFileProtection])
        return destination
    }
}

private struct ImportOptions: View {
    enum Choice { case typed, profile, exercises }
    let url: URL
    let choose: (Choice) -> Void
    var body: some View {
        NavigationStack {
            List {
                Section(url.lastPathComponent) {
                    if url.pathExtension.lowercased() == "pdf" {
                        Button { choose(.typed) } label: { Label(tr("PDF in deiner Schrift", "PDF in your handwriting"), systemImage: "doc.text") }
                        Button { choose(.profile) } label: { Label(tr("Schriftprobe", "Handwriting sample"), systemImage: "signature") }
                    }
                    Button { choose(.exercises) } label: { Label(tr("Hausaufgaben lösen", "Solve homework"), systemImage: "function") }
                }
            }.navigationTitle(tr("Öffnen als", "Open as"))
                .toolbar { ToolbarItem(placement: .cancellationAction) { CloseButton() } }
        }.presentationDetents([.medium, .large])
    }
}
