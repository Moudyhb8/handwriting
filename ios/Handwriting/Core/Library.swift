import Foundation

struct Notebook: Identifiable, Codable, Equatable, Sendable {
    var id = UUID()
    var title: String
    var modified = Date()
    var profileID: UUID?
    var style = PageStyle()
    var hasOriginal = false
    var text = ""
    var solution = false
    var profileRevision: Int?
    var solutionStructure: Data?
    var structuredText: String?

    enum Order { case recent, oldest, title }

    static func filtered(_ entries: [Notebook], search: String = "", order: Order = .recent) -> [Notebook] {
        let term = search.trimmingCharacters(in: .whitespacesAndNewlines)
        return entries.filter { term.isEmpty || $0.title.localizedCaseInsensitiveContains(term) }.sorted {
            if order == .title {
                let relation = $0.title.localizedStandardCompare($1.title)
                if relation != .orderedSame { return relation == .orderedAscending }
            }
            if $0.modified == $1.modified { return $0.id.uuidString < $1.id.uuidString }
            return order == .oldest ? $0.modified < $1.modified : $0.modified > $1.modified
        }
    }
}

struct Archive: Codable, Sendable {
    var revision = 0
    var name = ""
    var profiles: [InkProfile] = []
    var activeID: UUID?
    var notebooks: [Notebook] = []
    // Optional so an index written before account separation still decodes.
    var legacyImported: Bool?
    var active: InkProfile? { profiles.first { $0.id == activeID } }
    var recent: [Notebook] { Notebook.filtered(notebooks) }
}

enum LibraryChange: Sendable {
    case name(String), profile(InkProfile), select(UUID), removeProfile(UUID)
    case store(Notebook, Data?), rename(UUID, String), duplicate(UUID, String), remove(UUID)
}

// Keep PDF bytes outside the index. Only generated IDs ever become file paths.
// A damaged index must never be treated as an empty library on the next save.
actor Library {
    // Several scenes may open the same account. Serialize disk transactions across
    // those actors and read the current index before each change.
    private static let transactions = NSLock()
    private let access: StudioAccess
    private let folder: URL
    private let legacyRoot: URL?
    private var manifest: URL { folder.appendingPathComponent("library.json") }
    private func source(_ id: UUID) -> URL { folder.appendingPathComponent(id.uuidString + ".pdf") }

    #if DEBUG || os(Linux)
    // Test fixtures reproduce the old on-disk layout. A release must always use
    // the account-scoped factory, including after a future change to the app UI.
    init(access: StudioAccess, folder: URL) {
        self.access = access
        self.folder = folder
        self.legacyRoot = nil
    }
    #endif

    static func personal(access: StudioAccess, root: URL) -> Library {
        Library(access: access, personalRoot: root)
    }

    private init(access: StudioAccess, personalRoot root: URL) {
        self.access = access
        self.legacyRoot = root
        self.folder = root.appendingPathComponent("Accounts", isDirectory: true)
            .appendingPathComponent(access.owner.uuidString, isDirectory: true)
    }

    func open() throws -> Archive {
        try Self.transactions.withLock { try load(cleanup: true) }
    }

    private func load(cleanup: Bool = false) throws -> Archive {
        try access.check()
        let files = FileManager.default
        try files.createDirectory(at: folder, withIntermediateDirectories: true)
        #if os(iOS)
        var location = folder
        var flags = URLResourceValues()
        flags.isExcludedFromBackup = true
        try location.setResourceValues(flags)
        #endif
        let archive: Archive
        do {
            archive = try JSONDecoder().decode(Archive.self, from: Data(contentsOf: manifest))
        } catch CocoaError.fileReadNoSuchFile {
            return Archive()
        }
        try access.check()
        guard cleanup else { return archive }
        let expected = Set(archive.notebooks.filter(\.hasOriginal).map { $0.id })
        for url in try files.contentsOfDirectory(at: folder, includingPropertiesForKeys: nil)
            where url.pathExtension == "pdf" {
            try access.check()
            if let id = UUID(uuidString: url.deletingPathExtension().lastPathComponent), !expected.contains(id) {
                try files.removeItem(at: url)
            }
        }
        return archive
    }

    func read(_ entry: Notebook) throws -> Data? {
        try Self.transactions.withLock {
            try access.check()
            guard entry.hasOriginal,
                  try load().notebooks.contains(where: { $0.id == entry.id && $0.hasOriginal })
            else { return nil }
            let data = try Data(contentsOf: source(entry.id), options: .mappedIfSafe)
            try access.check()
            return data
        }
    }

    private func write(_ data: Data, to url: URL) throws {
        try access.check()
        #if os(iOS)
        try data.write(to: url, options: [.atomic, .completeFileProtection])
        #else
        try data.write(to: url, options: .atomic)
        #endif
    }

    // The pre-account library belongs to no authenticated identity. Before consent
    // only its existence may be disclosed, never names, document IDs or contents.
    func legacyAvailable() throws -> Bool {
        try Self.transactions.withLock {
            let current = try load()
            return try eligibleRoot(for: current) != nil
        }
    }

    private func eligibleRoot(for current: Archive) throws -> URL? {
        try access.check()
        guard let root = legacyRoot, current.legacyImported != true,
              FileManager.default.fileExists(atPath: root.appendingPathComponent("library.json").path)
        else { return nil }
        do {
            let owner = try Data(contentsOf: root.appendingPathComponent(".legacy-owner"))
            return owner == Data(access.owner.uuidString.utf8) ? root : nil
        } catch CocoaError.fileReadNoSuchFile {
            return root
        }
    }

    private func reserveLegacy(at root: URL) throws {
        let files = FileManager.default
        let owner = root.appendingPathComponent(".legacy-owner")
        let identity = Data(access.owner.uuidString.utf8)
        if !files.fileExists(atPath: owner.path) {
            // Publish a complete, protected marker only if the destination does not
            // exist. A failed transfer stays reserved for the same account on retry.
            let pending = root.appendingPathComponent(".legacy-" + UUID().uuidString)
            try write(identity, to: pending)
            defer { try? files.removeItem(at: pending) }
            try access.check()
            try files.linkItem(at: pending, to: owner)
        }
        guard try Data(contentsOf: owner) == identity else { throw AccountFailure.storage }
    }

    /// Call only after explicit confirmation for the current signed-in account.
    func adoptLegacy() throws -> Archive {
        try Self.transactions.withLock {
            var next = try load()
            guard let root = try eligibleRoot(for: next) else { throw AccountFailure.storage }
            try reserveLegacy(at: root)
            try access.check()
            let bytes = try Data(contentsOf: root.appendingPathComponent("library.json"))
            let old = try JSONDecoder().decode(Archive.self, from: bytes)
            guard Set(old.profiles.map(\.id)).count == old.profiles.count,
                  Set(old.notebooks.map(\.id)).count == old.notebooks.count
            else { throw AccountFailure.storage }

            var profiles = [UUID: UUID]()
            var used = Set(next.profiles.map(\.id))
            for var profile in old.profiles {
                let id = profile.id
                if used.contains(id) { profile.id = UUID() }
                used.insert(profile.id)
                profiles[id] = profile.id
                next.profiles.append(profile)
            }
            if next.activeID == nil { next.activeID = old.activeID.flatMap { profiles[$0] } }
            if next.name.isEmpty { next.name = old.name }

            let files = FileManager.default
            var copied = [URL]()
            var books = Set(next.notebooks.map(\.id))
            do {
                for var book in old.notebooks {
                    try access.check()
                    let id = book.id
                    if books.contains(id) || files.fileExists(atPath: source(id).path) { book.id = UUID() }
                    books.insert(book.id)
                    book.profileID = book.profileID.flatMap { profiles[$0] }
                    if book.hasOriginal {
                        let pdf = root.appendingPathComponent(id.uuidString + ".pdf")
                        let data = try Data(contentsOf: pdf, options: .mappedIfSafe)
                        guard !data.isEmpty else { throw AccountFailure.storage }
                        let destination = source(book.id)
                        try write(data, to: destination)
                        copied.append(destination)
                    }
                    next.notebooks.append(book)
                }
                // This atomic write publishes all copied data and the completion flag
                // together. The original, unscoped library is never modified.
                next.legacyImported = true
                next.revision += 1
                try write(JSONEncoder().encode(next), to: manifest)
            } catch {
                for url in copied { try? files.removeItem(at: url) }
                throw error
            }
            try access.check()
            return next
        }
    }

    func apply(_ change: LibraryChange) throws -> Archive {
        try Self.transactions.withLock { try commit(change) }
    }

    private func commit(_ change: LibraryChange) throws -> Archive {
        var next = try load()
        var added: URL?
        var removed: URL?
        let absent = StudioError.message(tr("Eintrag nicht mehr verfügbar.", "Item no longer available."))
        func title(_ text: String, _ limit: Int = 100) throws -> String {
            let value = text.trimmingCharacters(in: .whitespacesAndNewlines)
            guard (1...limit).contains(value.count), value.rangeOfCharacter(from: .controlCharacters) == nil else {
                throw StudioError.message(tr("Bitte gib einen gültigen Namen ein.", "Enter a valid name."))
            }
            return value
        }
        switch change {
        case .name(let name):
            next.name = name.isEmpty ? "" : try title(name, 30)
        case .profile(var profile):
            profile.name = try title(profile.name, 60)
            profile.updated = Date()
            next.profiles.removeAll { $0.id == profile.id }
            next.profiles.insert(profile, at: 0)
            next.activeID = profile.id
        case .select(let id):
            guard next.profiles.contains(where: { $0.id == id }) else { throw absent }
            next.activeID = id
        case .removeProfile(let id):
            next.profiles.removeAll { $0.id == id }
            if next.activeID == id { next.activeID = next.profiles.first?.id }
            for i in next.notebooks.indices where next.notebooks[i].profileID == id {
                next.notebooks[i].profileID = nil
            }
        case .store(var book, let data):
            book.title = try title(book.title)
            book.modified = Date()
            if let old = next.notebooks.first(where: { $0.id == book.id }) {
                guard old.hasOriginal == book.hasOriginal else { throw absent }
            } else if book.hasOriginal {
                guard let data, !data.isEmpty else { throw absent }
                try write(data, to: source(book.id))
                added = source(book.id)
            }
            next.notebooks.removeAll { $0.id == book.id }
            next.notebooks.append(book)
        case .rename(let id, let name):
            guard let i = next.notebooks.firstIndex(where: { $0.id == id }) else { throw absent }
            next.notebooks[i].title = try title(name)
            next.notebooks[i].modified = Date()
        case .duplicate(let id, let name):
            guard var copy = next.notebooks.first(where: { $0.id == id }) else { throw absent }
            copy.title = try title(name)
            copy.id = UUID()
            copy.modified = Date()
            if copy.hasOriginal {
                let data = try Data(contentsOf: source(id), options: .mappedIfSafe)
                try write(data, to: source(copy.id))
                added = source(copy.id)
            }
            next.notebooks.append(copy)
        case .remove(let id):
            if next.notebooks.contains(where: { $0.id == id && $0.hasOriginal }) { removed = source(id) }
            next.notebooks.removeAll { $0.id == id }
        }
        next.revision += 1
        do {
            try write(JSONEncoder().encode(next), to: manifest)
        } catch {
            if let added { try? FileManager.default.removeItem(at: added) }
            throw error
        }
        // A crash between publishing the index and unlinking is recovered at next launch.
        if let removed { try? FileManager.default.removeItem(at: removed) }
        return next
    }
}
