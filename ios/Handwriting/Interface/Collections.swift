import SwiftUI

extension InkProfile {
    var readiness: String {
        if textReady { return tr("Handschrift bereit", "Handwriting ready") }
        if mathReady { return tr("Mathematik bereit", "Ready for math") }
        return tr("\(letterCount) von 8 Buchstaben erkannt", "\(letterCount) of 8 letters recognized")
    }
}

struct BookRow: View {
    let book: Notebook
    var body: some View {
        OptionRow(symbol: book.solution ? "function" : "doc.text", title: book.title,
                  detail: book.modified.formatted(date: .abbreviated, time: .shortened))
    }
}

struct DocumentsView: View {
    let open: (Notebook) -> Void
    @EnvironmentObject private var studio: Studio
    @State private var search = ""
    @State private var order: Notebook.Order = .recent
    @State private var selection: Notebook?
    @State private var name = ""
    @State private var editing = false
    @State private var copying = false
    @State private var removing = false
    @State private var message: String?
    var body: some View {
        let books = Notebook.filtered(studio.archive.notebooks, search: search, order: order)
        NavigationStack {
            List {
                ForEach(books) { book in
                    HStack {
                        Button { open(book) } label: { BookRow(book: book) }.buttonStyle(.plain)
                        Menu {
                            Button(tr("Umbenennen", "Rename"), systemImage: "pencil") { edit(book, copy: false) }
                            Button(tr("Duplizieren", "Duplicate"), systemImage: "doc.on.doc") { edit(book, copy: true) }
                            Button(tr("Löschen", "Delete"), systemImage: "trash", role: .destructive) {
                                selection = book
                                removing = true
                            }
                        } label: { Image(systemName: "ellipsis").frame(width: 44, height: 44) }
                            .accessibilityLabel(tr("Dokument verwalten", "Manage document"))
                    }
                }
            }
            .overlay {
                if books.isEmpty {
                    if search.isEmpty {
                        ContentUnavailableView(tr("Noch keine Dokumente", "No documents yet"), systemImage: "folder",
                                               description: Text(tr("Hier findest du deine bearbeiteten PDFs.", "Your edited PDFs will appear here.")))
                    } else { ContentUnavailableView.search(text: search) }
                }
            }
            .searchable(text: $search, prompt: tr("Dokument suchen", "Find document"))
            .navigationTitle(tr("Meine Dokumente", "My documents"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { CloseButton() }
                ToolbarItem(placement: .primaryAction) {
                    Menu {
                        Picker(tr("Sortieren", "Sort"), selection: $order) {
                            Text(tr("Zuletzt bearbeitet", "Recent first")).tag(Notebook.Order.recent)
                            Text(tr("Älteste zuerst", "Oldest first")).tag(Notebook.Order.oldest)
                            Text(tr("Titel", "Title")).tag(Notebook.Order.title)
                        }
                    } label: { Image(systemName: "arrow.up.arrow.down") }
                        .accessibilityLabel(tr("Sortieren", "Sort"))
                }
            }
        }
        .alert(copying ? tr("Duplizieren", "Duplicate") : tr("Umbenennen", "Rename"), isPresented: $editing) {
            TextField(tr("Titel", "Title"), text: $name)
            Button(tr("Abbrechen", "Cancel"), role: .cancel) {}
            Button(tr("Speichern", "Save")) {
                if let id = selection?.id { change(copying ? .duplicate(id, name) : .rename(id, name)) }
            }.disabled(name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || name.count > 100)
        }
        .confirmationDialog(tr("Auf allen Geräten löschen?", "Delete on all devices?"), isPresented: $removing, titleVisibility: .visible) {
            Button(tr("Löschen", "Delete"), role: .destructive) {
                if let id = selection?.id { change(.remove(id)) }
            }
        } message: { Text(selection?.title ?? "") }
        .problem($message)
    }
    private func edit(_ book: Notebook, copy: Bool) {
        selection = book
        copying = copy
        name = copy ? String(book.title.prefix(90)) + tr(" – Kopie", " – Copy") : book.title
        editing = true
    }
    private func change(_ update: LibraryChange) {
        Task {
            do { try await studio.save(update) } catch { message = error.localizedDescription }
        }
    }
}

private struct SetupRequest: Identifiable {
    let id = UUID()
    let profile: InkProfile?
}

struct ProfilesView: View {
    let choosePDF: () -> Void
    @EnvironmentObject private var studio: Studio
    @State private var setup: SetupRequest?
    @State private var inkLibrary = false
    @State private var editing = false
    @State private var name = ""
    @State private var remove = false
    @State private var message: String?
    @State private var setupError: String?
    @State private var saving = false
    var body: some View {
        NavigationStack {
            List {
                if let profile = studio.archive.active {
                    Section {
                        HStack {
                            VStack(alignment: .leading) {
                                Text(profile.name).font(.headline)
                                Text(profile.readiness).font(.subheadline).foregroundStyle(Color.hwMuted)
                            }
                            Spacer()
                            Menu {
                                Button(tr("Umbenennen", "Rename"), systemImage: "pencil") {
                                    name = profile.name
                                    editing = true
                                }
                                Button(tr("Löschen", "Delete"), systemImage: "trash", role: .destructive) { remove = true }
                            } label: { Image(systemName: "ellipsis.circle").frame(width: 44, height: 44) }
                                .accessibilityLabel(tr("Profil verwalten", "Manage profile"))
                        }
                        if profile.ready { SampleCard(profile: profile) }
                        if profile.ready {
                            Button(action: choosePDF) {
                                Label(tr("Getippte PDF wählen", "Choose typed PDF"), systemImage: "doc.text")
                            }.buttonStyle(PrimaryButton())
                        }
                        Button { setup = SetupRequest(profile: profile) } label: {
                            Label(tr("Schriftprobe ergänzen", "Add handwriting sample"), systemImage: "plus")
                        }
                        DisclosureGroup(tr("Erkennungsdetails", "Recognition details")) {
                            Text(tr("Echte Zeichen", "Real characters") + " · \(profile.realCharacters.count)")
                            Text(String(profile.realCharacters.sorted())).font(.body.monospaced()).textSelection(.enabled)
                            if !profile.mathReady {
                                Text(tr("Für Mathe brauchst du acht verschiedene Zeichen, davon zwei Rechenzeichen.",
                                        "For math, add eight different characters, including two operators."))
                            }
                        }
                    }
                }
                Section {
                    Button { inkLibrary = true } label: {
                        Label(tr("Schriften im Konto", "Saved handwriting"), systemImage: "ipad.and.iphone")
                    }.accessibilityIdentifier("profiles.inkLibrary")
                    ForEach(studio.archive.profiles.filter { $0.id != studio.archive.activeID }) { profile in
                        Button { change(.select(profile.id)) } label: {
                            OptionRow(symbol: "signature", title: profile.name, detail: profile.readiness)
                        }.buttonStyle(.plain)
                    }
                    Button { setup = SetupRequest(profile: nil) } label: {
                        Label(tr("Neue Handschrift", "New handwriting"), systemImage: "plus.circle")
                    }
                }
            }.navigationTitle(tr("Meine Handschrift", "My handwriting"))
                .toolbar { ToolbarItem(placement: .cancellationAction) { CloseButton() } }
        }
        .sheet(isPresented: $inkLibrary) { InkLibraryView() }
        .sheet(item: $setup) { request in
            ProfileSetup(initial: request.profile) { profile in
                saving = true
                Task {
                    defer { saving = false }
                    do { try await studio.save(.profile(profile)); setup = nil }
                    catch { setupError = error.localizedDescription }
                }
            }.disabled(saving).interactiveDismissDisabled(saving).problem($setupError)
        }
        .alert(tr("Umbenennen", "Rename"), isPresented: $editing) {
            TextField(tr("Profilname", "Profile name"), text: $name)
            Button(tr("Abbrechen", "Cancel"), role: .cancel) {}
            Button(tr("Speichern", "Save")) {
                if var profile = studio.archive.active {
                    profile.name = name
                    change(.profile(profile))
                }
            }.disabled(name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || name.count > 60)
        }
        .confirmationDialog(tr("Handschrift auf allen Geräten löschen?", "Delete handwriting on all devices?"),
                            isPresented: $remove, titleVisibility: .visible) {
            Button(tr("Löschen", "Delete"), role: .destructive) {
                if let id = studio.archive.activeID { change(.removeProfile(id)) }
            }
        } message: {
            Text(tr("Texte und Sicherungen im Konto bleiben erhalten.",
                    "Your texts and backups in your account will be kept."))
        }
        .problem($message)
    }
    private func change(_ change: LibraryChange) {
        Task {
            do { try await studio.save(change) } catch { message = error.localizedDescription }
        }
    }
}

@MainActor
struct InkLibraryView: View {
    @EnvironmentObject private var studio: Studio
    @EnvironmentObject private var account: AccountModel
    @State private var items: [SavedInk]?
    @State private var progress: String?
    @State private var notice: String?
    @State private var failure: String?
    @State private var needsSignIn = false
    @State private var pending: Change?

    // Keep the exact snapshot and recipient that the user is about to confirm.
    private enum Change {
        case save(InkProfile, String)
        case delete(SavedInk)

        var title: String {
            switch self {
            case .save: return tr("Handschrift im Konto sichern?", "Save handwriting to your account?")
            case .delete: return tr("Sicherung endgültig löschen?", "Delete this backup permanently?")
            }
        }

        var explanation: String {
            switch self {
            case .save(let profile, let email):
                return tr("„\(profile.name)“ für \(email) sichern? Supabase erhält den Profilnamen, die Schrifteinstellungen und Zeichenformen, auch gespeicherte Wörter. Dokumente, Fotos und PDFs bleiben auf dem Gerät. Spätere Änderungen werden nicht automatisch übertragen.",
                          "Save “\(profile.name)” for \(email)? Supabase will receive the profile name, writing settings and letter shapes, including saved words. Documents, photos and PDFs stay on this device. Later edits won’t sync automatically.")
            case .delete(let item):
                let date = item.createdAt.formatted(date: .abbreviated, time: .standard)
                return tr("„\(item.name)“ vom \(date) wird aus deinem Konto entfernt. Bereits geladene Kopien bleiben auf deinen Geräten.",
                          "“\(item.name)” from \(date) will be removed from your account. Copies already downloaded will stay on your devices.")
            }
        }
    }

    private var canUseLibrary: Bool {
        account.access === studio.access && studio.access.valid && account.user != nil
    }

    var body: some View {
        NavigationStack {
            List {
                if let email = account.user?.email {
                    Section {
                        Label(email, systemImage: "person.crop.circle").privacySensitive()
                        Text(tr("Sichere eine Handschrift für dein iPhone oder iPad. Jede Sicherung hält genau diesen Stand fest. Änderungen bleiben auf dem jeweiligen Gerät.",
                                "Save handwriting for your iPhone or iPad. Each backup keeps that version. Later edits stay on the device where you make them."))
                            .font(.subheadline).foregroundStyle(.secondary)
                    }
                    if let items {
                        localProfiles(email: email, full: items.count >= 20)
                        backups(items)
                    }
                }
            }
            .disabled(progress != nil || account.busy || !canUseLibrary)
            .navigationTitle(tr("Schriften im Konto", "Saved handwriting"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { CloseButton().disabled(progress != nil) }
                ToolbarItem(placement: .primaryAction) {
                    Button { Task { await reload() } } label: {
                        Label(tr("Aktualisieren", "Refresh"), systemImage: "arrow.clockwise")
                    }.disabled(progress != nil || account.busy || !canUseLibrary)
                        .accessibilityIdentifier("inkLibrary.refresh")
                }
            }
            .safeAreaInset(edge: .top) { status }
        }
        .interactiveDismissDisabled(progress != nil)
        .task { await reload() }
        .alert(pending?.title ?? "", isPresented: Binding(
            get: { pending != nil }, set: { if !$0 { pending = nil } }
        ), presenting: pending) { change in
            switch change {
            case .save(let profile, let email):
                Button(tr("Im Konto sichern", "Save to account")) { save(profile, email: email) }
            case .delete(let item):
                Button(tr("Endgültig löschen", "Delete permanently"), role: .destructive) { delete(item) }
            }
            Button(tr("Abbrechen", "Cancel"), role: .cancel) {}
        } message: { change in Text(change.explanation) }
    }

    @ViewBuilder private var status: some View {
        if let progress {
            ProgressView(progress).padding().frame(maxWidth: .infinity).background(.regularMaterial)
        } else if notice != nil || failure != nil {
            VStack(alignment: .leading, spacing: 8) {
                if let notice { Label(notice, systemImage: "checkmark.circle") }
                if let failure {
                    Label(failure, systemImage: "exclamationmark.triangle")
                    if needsSignIn {
                        Text(tr("Du findest die Abmeldung unter „Mein Profil“ → „Online-Konto“.",
                                "To sign out, open My profile → Online account."))
                    } else {
                        Button(tr("Liste erneut laden", "Reload list")) { Task { await reload() } }
                            .disabled(account.busy || !canUseLibrary)
                    }
                }
            }.font(.subheadline).padding().frame(maxWidth: .infinity, alignment: .leading)
                .background(.regularMaterial).accessibilityIdentifier("inkLibrary.status")
        }
    }

    private func backups(_ versions: [SavedInk]) -> some View {
        Section {
            if versions.isEmpty {
                Text(tr("Noch keine Sicherungen. Wenn du bereits auf einem anderen Gerät schreibst, sichere deine Handschrift dort mit diesem Konto.",
                        "No backups yet. If you already write on another device, save your handwriting there using this account."))
                    .foregroundStyle(.secondary).accessibilityIdentifier("inkLibrary.empty")
            }
            ForEach(versions) { item in
                VStack(alignment: .leading, spacing: 4) {
                    Text(item.name).font(.headline).privacySensitive()
                    Text(item.createdAt.formatted(date: .abbreviated, time: .standard))
                        .font(.subheadline).foregroundStyle(.secondary)
                    HStack {
                        Button { restore(item) } label: {
                            Label(tr("Als Kopie verwenden", "Use a copy"), systemImage: "arrow.down.circle")
                                .frame(minHeight: 44)
                        }.accessibilityIdentifier("inkLibrary.restore")
                        Spacer()
                        Button(role: .destructive) { pending = .delete(item) } label: {
                            Image(systemName: "trash").frame(width: 44, height: 44)
                        }.accessibilityLabel(tr("Sicherung löschen", "Delete backup"))
                            .accessibilityIdentifier("inkLibrary.delete")
                    }.buttonStyle(.borderless)
                }.accessibilityElement(children: .contain)
            }
        } header: {
            Text(tr("Im Konto", "In your account") + " · \(versions.count)/20")
        } footer: {
            if !versions.isEmpty {
                Text(tr("Eine geladene Kopie wird auf diesem Gerät ausgewählt. Deine bisherigen Handschriften bleiben erhalten.",
                        "A downloaded copy becomes active on this device. Your existing handwriting profiles are kept."))
            }
        }
    }

    private func localProfiles(email: String, full: Bool) -> some View {
        Section {
            if studio.archive.profiles.isEmpty {
                Text(tr("Richte auf der Startseite eine Handschrift ein oder lade eine Sicherung aus deinem Konto.",
                        "Set up handwriting on the home screen or download a backup from your account."))
                    .foregroundStyle(.secondary)
            } else if full {
                Text(tr("Alle 20 Plätze sind belegt. Lösche eine Sicherung, um Platz für eine weitere zu schaffen.",
                        "You have 20 backups. Delete one to make room for a new one."))
            } else {
                DisclosureGroup {
                    ForEach(studio.archive.profiles) { profile in
                        Button { pending = .save(profile, email) } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(profile.name).font(.headline)
                                Text(profile.updated.formatted(date: .abbreviated, time: .shortened))
                                    .font(.subheadline).foregroundStyle(.secondary)
                            }.frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                                .contentShape(Rectangle())
                        }.privacySensitive().accessibilityIdentifier("inkLibrary.save")
                    }
                } label: {
                    Label(tr("Handschrift sichern", "Back up handwriting"), systemImage: "arrow.up.circle")
                        .frame(minHeight: 44).accessibilityIdentifier("inkLibrary.chooseProfile")
                }
            }
        } header: {
            Text(tr("Auf diesem Gerät", "On this device"))
        }
    }

    private func reload() async {
        guard canUseLibrary, progress == nil else { return }
        progress = tr("Sicherungen laden …", "Loading backups…")
        notice = nil
        failure = nil
        defer { progress = nil }
        await fetchItems()
    }

    private func fetchItems() async {
        do {
            items = try await account.listInk(access: studio.access)
        } catch {
            showFailure(error)
        }
    }

    private func showFailure(_ error: Error) {
        // A timeout may happen after a write was accepted. Request a fresh list
        // before offering another backup, never retry a write automatically.
        items = nil
        needsSignIn = (error as? InkVaultFailure) == .expired
        failure = error.localizedDescription
    }

    private func save(_ profile: InkProfile, email: String) {
        guard account.user?.email == email else { return }
        perform(tr("Handschrift sichern …", "Saving handwriting…")) {
            try await account.saveInk(profile, access: studio.access)
            notice = tr("Handschrift im Konto gesichert.", "Handwriting saved to your account.")
            await fetchItems()
        }
    }

    private func delete(_ item: SavedInk) {
        perform(tr("Sicherung löschen …", "Deleting backup…")) {
            try await account.deleteInk(item, access: studio.access)
            items?.removeAll { $0.id == item.id }
            notice = tr("Sicherung aus dem Konto gelöscht.", "Backup deleted from your account.")
        }
    }

    private func restore(_ item: SavedInk) {
        perform(tr("Kopie laden …", "Downloading copy…")) {
            var profile = try await account.restoreInk(item, access: studio.access)
            try studio.access.check()
            let names = Set(studio.archive.profiles.map(\.name))
            let source = profile.name
            var number = 2
            while names.contains(profile.name) {
                let suffix = " (\(number))"
                var base = source
                while base.unicodeScalars.count + suffix.count > 60 { base.removeLast() }
                profile.name = base + suffix
                number += 1
            }
            try await studio.save(.profile(profile))
            notice = tr("„\(profile.name)“ ist jetzt auf diesem Gerät ausgewählt.",
                        "“\(profile.name)” is now active on this device.")
        }
    }

    private func perform(_ label: String, operation: @escaping @MainActor () async throws -> Void) {
        guard canUseLibrary, progress == nil else { return }
        progress = label
        failure = nil
        notice = nil
        Task { @MainActor in
            defer { progress = nil }
            do { try await operation() }
            catch { showFailure(error) }
        }
    }
}
