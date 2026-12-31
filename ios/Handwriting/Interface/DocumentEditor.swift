import SwiftUI
import CoreTransferable
import UniformTypeIdentifiers

private struct SharePDF: Transferable {
    let bytes: Data
    let name: String
    let access: StudioAccess
    static var transferRepresentation: some TransferRepresentation {
        DataRepresentation(exportedContentType: .pdf) { (item: SharePDF) in
            try item.access.check()
            return item.bytes
        }
            .suggestedFileName { item in item.name + ".pdf" }
    }
}

private struct RenderRequest: Equatable, Sendable {
    let book: Notebook
    let revision: Date?
    let retry: Int
}

private struct RenderPreview: Sendable {
    let document: WrittenPDF
    let request: RenderRequest
    let own: Int
    let total: Int
    let estimates: [String]
    let needsLetters: Bool

    init(document: WrittenPDF, request: RenderRequest, profile: InkProfile) {
        self.document = document
        self.request = request
        total = document.coverage.total
        own = document.coverage.own
        estimates = document.coverage.estimates.sorted()
        needsLetters = !profile.textReady && document.needsLetters
    }
}

struct DocumentEditor: View {
    private enum Sheet: String, Identifiable {
        case style, sample, text, details
        var id: String { rawValue }
    }
    let source: Data?
    @EnvironmentObject private var studio: Studio
    @Environment(\.dismiss) private var dismiss
    @State private var book: Notebook
    @State private var preview: RenderPreview?
    @State private var failure: String?
    @State private var saveError: String?
    @State private var message: String?
    @State private var exporting = false
    @State private var sheet: Sheet?
    @State private var showSampleAfterStyle = false
    @State private var accepted = false
    @State private var retry = 0
    @State private var savingProfile = false
    @State private var profileError: String?
    @State private var confirmDiscard = false
    @State private var committing = false

    init(workspace: Workspace) {
        source = workspace.source
        _book = State(initialValue: workspace.book)
    }

    private var profile: InkProfile? {
        studio.archive.profiles.first(where: { $0.id == book.profileID }) ?? studio.archive.active
    }
    private var request: RenderRequest { RenderRequest(book: book, revision: profile?.updated, retry: retry) }
    private var current: RenderPreview? { preview?.request == request ? preview : nil }
    private var canExport: Bool {
        guard studio.access.valid, let current, profile?.ready == true else { return false }
        let doc = current.document
        return !current.needsLetters && doc.missing.isEmpty && !doc.overflow && ((doc.unchanged.isEmpty && doc.omitted.isEmpty) || accepted)
    }
    private var filename: String {
        book.title.replacingOccurrences(of: "/", with: "-").replacingOccurrences(of: ":", with: "-")
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                if let failure {
                    ContentUnavailableView {
                        Label(tr("Vorschau nicht möglich", "Preview unavailable"), systemImage: "doc.badge.ellipsis")
                    } description: { Text(failure) } actions: {
                        Button(tr("Erneut versuchen", "Try again")) { retry += 1 }
                    }
                } else if let current {
                    PDFPreview(data: current.document.data)
                        .accessibilityLabel(tr("Papiervorschau", "Paper preview"))
                        .accessibilityIdentifier("editor.preview")
                } else {
                    ProgressView(tr("Handschrift wird erzeugt", "Rendering handwriting"))
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                controls
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .navigationTitle(book.title).navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(tr("Fertig", "Done")) {
                        if saveError != nil || (current == nil && failure == nil) { confirmDiscard = true }
                        else { dismiss() }
                    }.disabled(committing)
                }
                ToolbarItemGroup(placement: .primaryAction) {
                    if !book.style.original || source == nil {
                        Button { sheet = .text } label: { Image(systemName: "square.and.pencil") }
                            .accessibilityLabel(tr("Text bearbeiten", "Edit text"))
                    }
                    if let current {
                        ShareLink(item: SharePDF(bytes: current.document.data, name: filename, access: studio.access),
                                  preview: SharePreview(filename)) { Image(systemName: "square.and.arrow.up") }
                            .accessibilityLabel(tr("Teilen", "Share")).disabled(!canExport)
                    }
                }
            }
        }
        .confirmationDialog(tr("Ohne Sichern schließen?", "Close without saving?"),
                            isPresented: $confirmDiscard, titleVisibility: .visible) {
            Button(tr("Schließen", "Close"), role: .destructive) { dismiss() }
        }
        .task(id: request) { await render(request) }
        .sheet(item: $sheet, onDismiss: {
            if showSampleAfterStyle { showSampleAfterStyle = false; sheet = .sample }
        }) { item in
            switch item {
            case .style:
                StyleView(book: book, selected: profile, profiles: studio.archive.profiles) { updated, setup in
                    book = updated
                    showSampleAfterStyle = setup
                    sheet = nil
                }
            case .sample:
                ProfileSetup(initial: profile, missing: (preview?.document.missing ?? []) + (preview?.estimates ?? [])) { updated in
                    savingProfile = true
                    Task {
                        defer { savingProfile = false }
                        do {
                            try await studio.save(.profile(updated))
                            book.profileID = updated.id
                            sheet = nil
                        } catch { profileError = error.localizedDescription }
                    }
                }.disabled(savingProfile).interactiveDismissDisabled(savingProfile).problem($profileError)
            case .text:
                TextCorrection(original: book.text.isEmpty ? preview?.document.text ?? "" : book.text) { value in
                    book.text = value
                    sheet = nil
                }
            case .details:
                if let current { details(current) }
            }
        }
        .fileExporter(isPresented: $exporting, document: current.map { PDFFile($0.document.data, access: studio.access) },
                       contentType: .pdf, defaultFilename: filename) { result in
            switch result {
            case .success: message = tr("PDF gespeichert", "PDF saved")
            case .failure(let error): message = error.localizedDescription
            }
        }.problem($message)
    }

    private var controls: some View {
        ViewThatFits(in: .vertical) {
            panel
            ScrollView { panel }.frame(maxHeight: 275)
        }.background(Color.card)
    }

    private var panel: some View {
        VStack(spacing: 8) {
            if let current {
                warnings(current)
                if let saveError {
                    Text(saveError).font(.footnote).foregroundStyle(.red)
                    Button(tr("Erneut sichern", "Retry saving")) { retry += 1 }
                }
            }
            HStack {
                Button { sheet = .style } label: {
                    Label(tr("Stil ändern", "Change style"), systemImage: "slider.horizontal.3")
                }.frame(minHeight: 44).accessibilityIdentifier("editor.style")
                Spacer()
                if let count = current?.document.pageCount {
                    let unit = count == 1 ? tr("Seite", "page") : tr("Seiten", "pages")
                    Button { sheet = .details } label: { Label("\(count) \(unit)", systemImage: "info.circle") }
                        .frame(minHeight: 44).accessibilityLabel(tr("Details anzeigen", "Show details"))
                }
            }.font(.subheadline.bold())
            Button { if canExport { exporting = true } } label: {
                Label(tr("PDF speichern", "Save PDF"), systemImage: "arrow.down.doc")
            }.buttonStyle(PrimaryButton()).disabled(!canExport).accessibilityIdentifier("editor.export")
        }.padding(.horizontal, 18).padding(.vertical, 10).frame(maxWidth: 700)
            .frame(maxWidth: .infinity)
    }

    @ViewBuilder private func warnings(_ result: RenderPreview) -> some View {
        let doc = result.document
        if doc.overflow {
            Text(tr("Der Text braucht mehr Platz.", "The text needs more room.")).foregroundStyle(.red)
            if book.style.original && book.style.scale > 0.45 {
                let smaller = max(45, Int((book.style.scale * 100).rounded()) - 5)
                Button(tr("Auf \(smaller) % verkleinern", "Reduce to \(smaller)%")) { book.style.scale = CGFloat(smaller) / 100 }
            } else if !book.style.original && book.style.size > 10 {
                Button(tr("Schrift verkleinern", "Reduce font size")) { book.style.size -= 1 }
            } else { Text(tr("Passe das Layout unter „Stil ändern“ an.", "Adjust the layout under “Change style”.")) }
        } else if profile?.ready != true || result.needsLetters {
            Text(result.needsLetters
                 ? tr("Für Fließtext brauchst du eine Handschrift mit Buchstaben.", "Choose handwriting with letters for body text.")
                 : tr("Zum Speichern brauchst du eine Handschrift.", "Choose a handwriting profile to save."))
                .font(.subheadline)
            sampleButton
        } else if !doc.missing.isEmpty {
            let missing = doc.missing.prefix(8).joined(separator: " ")
            Text(tr("In deiner Schrift fehlen noch Zeichen", "Missing characters") + " · " + missing)
            if doc.missing.contains(where: ProfileAlphabet.valid) { sampleButton }
            else { Text(tr("Ersetze diese Zeichen im Text.", "Replace these characters in the text.")) }
        } else if !doc.omitted.isEmpty && !accepted {
            let pages = doc.omitted.prefix(8).map(String.init).joined(separator: ", ")
            Toggle(tr("Seiten ohne Text weglassen", "Omit pages without text") + " · " + pages, isOn: $accepted)
                .font(.subheadline)
        } else if !doc.unchanged.isEmpty && !accepted {
            let pages = doc.unchanged.prefix(8).map(String.init).joined(separator: ", ")
            Toggle(tr("Diese Seiten unverändert übernehmen", "Keep these pages unchanged") + " · " + pages, isOn: $accepted)
                .font(.subheadline)
        } else if result.own * 2 < result.total {
            Text(tr("Nur \(result.own) von \(result.total) Zeichen stammen aus deinen Proben.",
                    "Only \(result.own) of \(result.total) characters come from your samples."))
                .font(.footnote).foregroundStyle(Color.hwMuted)
            sampleButton
        } else if !result.estimates.isEmpty {
            Text(tr("Einige Zeichen sind deiner Schrift angenähert.", "Some characters are approximations of your handwriting."))
                .font(.footnote).foregroundStyle(Color.hwMuted)
        }
    }

    private var sampleButton: some View {
        Button(profile == nil ? tr("Handschrift einrichten", "Set up handwriting") :
               tr("Schriftprobe ergänzen", "Add handwriting sample")) { sheet = .sample }
            .frame(minHeight: 44)
    }

    private func details(_ result: RenderPreview) -> some View {
        NavigationStack {
            List {
                Text(tr("\(result.own) von \(result.total) Zeichen aus deinen Proben",
                        "\(result.own) of \(result.total) characters from your samples"))
                if !result.estimates.isEmpty {
                    Text(tr("Angenähert", "Estimated") + " · " + result.estimates.joined(separator: " "))
                }
                if !result.document.missing.isEmpty {
                    Text(tr("Fehlend", "Missing") + " · " + result.document.missing.joined(separator: " "))
                }
                if !result.document.omitted.isEmpty {
                    Text(tr("Ausgelassene Seiten", "Omitted pages") + " · " + result.document.omitted.map(String.init).joined(separator: ", "))
                }
                if !result.document.unchanged.isEmpty {
                    Text(tr("Unveränderte Seiten", "Unchanged pages") + " · " +
                         result.document.unchanged.map(String.init).joined(separator: ", "))
                }
                if book.hasOriginal {
                    Text(tr("Prüfe Beschriftungen, Tabellen und Formeln. Text in Bildern bleibt im Originalformat unverändert.",
                            "Check labels, tables and formulas. Text in images stays unchanged in the original layout."))
                }
                if book.solution { Text(tr("Prüfe Rechenwege und Ergebnisse.", "Check the steps and results.")) }
                if !result.estimates.isEmpty {
                    Button(tr("Schriftprobe ergänzen", "Add handwriting sample")) {
                        showSampleAfterStyle = true
                        sheet = nil
                    }
                }
            }.navigationTitle(tr("Details", "Details")).navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .cancellationAction) { CloseButton() } }
        }.presentationDetents([.medium, .large])
    }

    @MainActor private func render(_ request: RenderRequest) async {
        let access = studio.access
        guard access.valid else { return }
        let picked = profile ?? InkProfile(name: "Handwriting")
        let input = source
        failure = nil
        saveError = nil
        accepted = false
        let worker = Task.detached(priority: .userInitiated) {
            let doc = try WritingEngine.render(access: access, pdf: input, text: request.book.text, profile: picked, style: request.book.style)
            try Task.checkCancellation()
            return RenderPreview(document: doc, request: request, profile: picked)
        }
        do {
            let ready = try await withTaskCancellationHandler(operation: { try await worker.value }, onCancel: { worker.cancel() })
            try Task.checkCancellation()
            guard access.valid, self.request == request else { return }
            preview = ready
            committing = true
            defer { committing = false }
            do { try await studio.save(.store(request.book, input)) }
            catch {
                if !Task.isCancelled {
                    saveError = tr("Nicht in der Bibliothek gesichert. Prüfe den freien Speicher.",
                                   "Could not save to your library. Check available storage.")
                }
            }
        } catch is CancellationError { return }
        catch { if !Task.isCancelled { failure = error.localizedDescription } }
    }
}

private struct TextCorrection: View {
    @State private var value: String
    let apply: (String) -> Void
    init(original: String, apply: @escaping (String) -> Void) {
        _value = State(initialValue: original)
        self.apply = apply
    }
    var body: some View {
        NavigationStack {
            TextEditor(text: $value).padding().autocorrectionDisabled().accessibilityLabel(tr("Text", "Text"))
                .navigationTitle(tr("Text bearbeiten", "Edit text")).navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { CloseButton() }
                    ToolbarItem(placement: .confirmationAction) {
                        Button(tr("Fertig", "Done")) { apply(value) }
                            .disabled(value.utf16.count > 50_000 || value.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    }
                }
        }
    }
}
