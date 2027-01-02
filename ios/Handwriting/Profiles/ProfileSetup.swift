import SwiftUI
import UniformTypeIdentifiers

private enum ProfileSource: Sendable {
    case template, notes, trace

    enum Output: Sendable {
        case template([InkSample]), notes([NoteStrip]), trace(InkProfile)
    }

    func read(_ url: URL) throws -> Output {
        guard url.isFileURL else { throw CocoaError(.fileReadUnsupportedScheme) }
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        let limit = self == .trace ? 1_048_576 : 32 * 1024 * 1024
        let file = try FileHandle(forReadingFrom: url)
        defer { try? file.close() }
        var data = Data()
        while let chunk = try file.read(upToCount: 65_536), !chunk.isEmpty {
            try Task.checkCancellation()
            guard data.count + chunk.count <= limit else {
                throw StudioError.message(self == .trace ? tr("Profil größer als 1 MB.", "Profile exceeds 1 MB.") :
                                            tr("PDF größer als 32 MB.", "PDF exceeds 32 MB."))
            }
            data.append(chunk)
        }
        switch self {
        case .template: return .template(try ProfileWorkbook.read(data))
        case .notes: return .notes(try ProfileRaster.notes(data))
        case .trace: return .trace(try TraceReader.decode(data))
        }
    }
}

struct ProfileSetup: View {
    @EnvironmentObject private var studio: Studio
    @Environment(\.dynamicTypeSize) private var type
    private enum Route: Hashable { case template, review, notes, examples, pad }
    private let missing: [String]
    private let incoming: URL?
    private let onSave: (InkProfile) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var draft: InkProfile
    @State private var route: [Route] = []
    @State private var source = ProfileSource.template
    @State private var book = ProfileWorkbook.full
    @State private var supplement = false
    @State private var picking = false
    @State private var export: PDFFile?
    @State private var exporting = false
    @State private var exported = false
    @State private var worksheet: Data?
    @State private var notes = [NoteStrip]()
    @State private var samples = [InkSample]()
    @State private var job: Task<Void, Never>?
    @State private var started = false
    @State private var chooseSource = false
    @State private var error: String?
    @State private var hasChanges = false
    @State private var cancelPrompt = false

    init(initial: InkProfile?, missing: [String] = [], incoming: URL? = nil, onSave: @escaping (InkProfile) -> Void) {
        self.missing = missing
        self.incoming = incoming
        self.onSave = onSave
        _draft = State(initialValue: initial ?? InkProfile(name: tr("Meine Handschrift", "My handwriting")))
    }

    var body: some View {
        NavigationStack(path: $route) {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    if draft.forms.isEmpty {
                        Text(tr("Handschrift hinterlegen", "Set up handwriting"))
                            .font(.title.bold()).foregroundStyle(Color.hwInk)
                            .accessibilityAddTraits(.isHeader)
                    } else { overview }
                    options
                }.padding(20).frame(maxWidth: 620).frame(maxWidth: .infinity)
            }
            .background(Color.hwPaper.ignoresSafeArea())
            .navigationTitle(draft.forms.isEmpty ? "" : tr("Meine Handschrift", "My handwriting"))
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(for: Route.self) { target in
                switch target {
                case .template: template
                case .review: SampleReview(samples: $samples) { chosen in
                    if add(chosen) { finishStep() }
                }
                case .notes: NoteReview(strips: notes, add: add, done: finishStep)
                case .pad: ProfilePad(suggestions: suggestions, add: { add([$0]) }, done: finishStep)
                case .examples:
                    FormLibrary(profile: $draft, changed: markChanged)
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(tr("Abbrechen", "Cancel")) {
                        if hasChanges { cancelPrompt = true } else { dismiss() }
                    }
                }
            }
        }
        .tint(.hwAccent)
        .interactiveDismissDisabled(hasChanges || job != nil)
        .confirmationDialog(tr("Änderungen verwerfen?", "Discard changes?"), isPresented: $cancelPrompt, titleVisibility: .visible) {
            Button(tr("Verwerfen", "Discard"), role: .destructive) { dismiss() }
        }
        .confirmationDialog(tr("Welche PDF hast du geöffnet?", "Which PDF did you open?"),
                            isPresented: $chooseSource, titleVisibility: .visible) {
            if let incoming {
                Button(tr("Ausgefüllte Vorlage", "Filled template")) { source = .template; load(incoming) }
                Button(tr("Eigene Notizen", "My notes")) { source = .notes; load(incoming) }
            }
        }
        .fileImporter(isPresented: $picking, allowedContentTypes: source == .trace ? [.json] : [.pdf]) { result in
            do { load(try result.get()) } catch { report(error) }
        }
        .fileExporter(isPresented: $exporting, document: export, contentType: .pdf, defaultFilename: book.name) { result in
            do { _ = try result.get(); exported = true } catch { report(error) }
            export = nil
        }
        .problem($error)
        .overlay {
            if job != nil {
                ZStack {
                    Color.black.opacity(0.24).ignoresSafeArea()
                    VStack(spacing: 18) {
                        ProgressView(tr("Schrift wird gelesen …", "Reading handwriting…"))
                        Button(tr("Abbrechen", "Cancel")) { job?.cancel(); job = nil }
                    }.padding(28).background(.regularMaterial, in: RoundedRectangle(cornerRadius: 18))
                }
            }
        }
        .onAppear {
            if !started, let incoming {
                started = true
                if incoming.pathExtension.lowercased() == "pdf" {
                    chooseSource = true
                } else {
                    source = .trace
                    load(incoming)
                }
            }
        }
        .onDisappear { job?.cancel() }
    }

    private var suggestions: [Character] {
        ProfileAlphabet.missing(real: draft.realCharacters, mathOnly: false, preferred: missing)
    }

    private var overview: some View {
        VStack(alignment: .leading, spacing: 15) {
            TextField(tr("Profilname", "Profile name"), text: Binding(get: { draft.name }, set: {
                draft.name = String($0.prefix(60))
                hasChanges = true
            }))
            .font(.title2.bold()).textFieldStyle(.roundedBorder)
            ProfileProgress(profile: draft)
            if draft.ready { SampleCard(profile: draft) }
            Text(tr("Deine bestätigten Schriftproben werden in deinem Konto gespeichert.",
                    "Your confirmed handwriting samples are saved to your account."))
                .font(.subheadline).foregroundStyle(Color.hwMuted)
            Button(draft.ready ? tr("Profil speichern", "Save profile") : tr("Später weitermachen", "Save for later")) {
                onSave(draft)
            }
            .buttonStyle(PrimaryButton())
            .accessibilityIdentifier("setup.save")
            .disabled(draft.name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            Button { route.append(.examples) } label: {
                Label(tr("Zeichen prüfen", "Review samples"), systemImage: "square.grid.3x3").frame(minHeight: 44)
            }
            Divider()
        }
    }

    private var options: some View {
        VStack(alignment: .leading, spacing: 16) {
            if !draft.forms.isEmpty {
                Text(tr("Schriftprobe ergänzen", "Add handwriting")).font(.title2.bold()).accessibilityAddTraits(.isHeader)
            }
            if let incoming, incoming.pathExtension.lowercased() == "pdf" {
                Button { chooseSource = true } label: {
                    Label(incoming.lastPathComponent, systemImage: "doc").lineLimit(1)
                }.buttonStyle(SecondaryButton())
            }
            Button { route.append(.template) } label: {
                VStack(alignment: .leading, spacing: 10) {
                    Text(tr("Empfohlen zum Start", "Recommended for beginners"))
                        .font(.subheadline.weight(.semibold)).foregroundStyle(Color.hwAccent)
                    PaperLabel(symbol: "square.grid.3x3", title: tr("Vorlage ausfüllen", "Fill in a template"),
                               detail: tr("Speichere die PDF, fülle die Felder mit deinem Stift aus und lade sie wieder hoch.",
                                          "Save the PDF, fill in the boxes with your pen, then upload it here."))
                }
            }.buttonStyle(PaperButton(outlined: true)).accessibilityIdentifier("setup.template")
            Button { choose(.notes) } label: {
                PaperLabel(symbol: "doc.text", title: tr("Eigene Mitschrift hochladen", "Upload my notes"),
                           detail: tr("Am schnellsten mit einer gut lesbaren PDF. Bis zu sechs Seiten.",
                                      "Fastest with a clear, handwritten PDF. Up to six pages."), tint: .hwTeal)
            }.buttonStyle(PaperButton()).accessibilityIdentifier("setup.notes")
            Label {
                VStack(alignment: .leading, spacing: 6) {
                    Text(tr("Nutze nur deine eigene Schrift. Lass Unterschriften und Angaben zu anderen Personen weg.",
                            "Use only your own handwriting. Leave out signatures and other people’s details."))
                    if draft.forms.isEmpty {
                        Text(tr("Deine Handschrift und Dokumente werden in deinem Konto gespeichert.",
                                "Your handwriting and documents are saved to your account."))
                    }
                }
            } icon: { Image(systemName: "lock") }
            .foregroundStyle(Color.hwMuted).font(.subheadline)
        }
    }

    private var templatePicker: some View {
        Picker(tr("Vorlage", "Template"), selection: $book) {
            Text(tr("Allgemein", "General")).tag(ProfileWorkbook.full)
            Text(tr("Mathematik", "Math")).tag(ProfileWorkbook.math)
        }
    }

    private var template: some View {
        let needed = ProfileAlphabet.missing(real: draft.realCharacters, mathOnly: book == .math, preferred: missing)
        return ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                if type >= .xxLarge { templatePicker.pickerStyle(.menu).frame(minHeight: 44) }
                else { templatePicker.pickerStyle(.segmented) }
                Text(book == .full ? tr("Zwei Seiten mit Buchstaben, Zahlen und Zeichen.", "Two pages of letters, digits and symbols.") :
                        tr("Eine Seite mit Zahlen und Rechenzeichen.", "One page of digits and math symbols."))
                if !draft.forms.isEmpty && !needed.isEmpty {
                    Toggle(tr("Nur fehlende Zeichen", "Missing characters only"), isOn: $supplement)
                    if supplement { Text(needed.map(String.init).joined(separator: "  ")).foregroundStyle(Color.hwMuted) }
                }
                if let worksheet {
                    PDFPreview(data: worksheet, interactive: false).frame(height: 185)
                        .accessibilityLabel(tr("A4-Vorlage", "A4 sheet"))
                }
                Text(tr("1. Vorlage ausfüllen", "1. Fill in the template"))
                    .font(.title3.bold()).accessibilityAddTraits(.isHeader)
                Button {
                    guard let worksheet, studio.access.valid else { return }
                    export = PDFFile(worksheet, access: studio.access)
                    exporting = true
                } label: {
                    Label(tr("Vorlage sichern", "Save template"), systemImage: exported ? "checkmark.circle" : "arrow.down.doc")
                }.buttonStyle(SecondaryButton()).disabled(worksheet == nil)
                Text(tr("Öffne die PDF in „Dateien“ und tippe auf „Markierungen“. Schreibe mit dunkler Tinte in die Felder und lass die Eckmarken frei.",
                        "Open the PDF in Files and tap Markup. Write inside the boxes in dark ink and leave the corner marks clear."))
                Text(book == .full ? tr("Acht verschiedene Buchstaben reichen zum Start.", "Start with eight different letters.") :
                        tr("Schreibe acht verschiedene Zeichen, davon zwei Rechenzeichen.",
                           "Write eight different characters, including two math symbols."))
                    .foregroundStyle(Color.hwMuted)
                Text(tr("2. Schrift prüfen", "2. Review your handwriting"))
                    .font(.title3.bold()).accessibilityAddTraits(.isHeader)
                Button(tr("Ausgefüllte PDF wählen", "Choose filled PDF")) { choose(.template) }
                    .buttonStyle(PrimaryButton())
                    .accessibilityIdentifier("setup.filled")
            }.padding(20).frame(maxWidth: 620).frame(maxWidth: .infinity)
        }.background(Color.hwPaper.ignoresSafeArea())
        .navigationTitle(tr("Vorlage", "Template"))
        .navigationBarTitleDisplayMode(.inline)
        .task(id: book.rawValue + (supplement ? String(needed) : "")) {
            exported = false
            worksheet = nil
            let current = book, included = supplement && !needed.isEmpty ? Set(needed) : nil
            let access = studio.access
            let data = await Task.detached { try? current.pdf(access: access, included: included) }.value
            if access.valid && !Task.isCancelled { worksheet = data }
        }
    }

    private func choose(_ kind: ProfileSource) {
        source = kind
        picking = true
    }

    private func load(_ url: URL) {
        guard studio.access.valid else { return }
        let kind = source
        job?.cancel()
        job = Task { @MainActor in
            let worker = Task.detached(priority: .userInitiated) { try kind.read(url) }
            defer { if !Task.isCancelled { job = nil } }
            do {
                let result = try await withTaskCancellationHandler(operation: { try await worker.value }, onCancel: { worker.cancel() })
                guard studio.access.valid, !Task.isCancelled else { return }
                switch result {
                case .template(let items):
                    samples = items
                    route.append(.review)
                case .notes(let lines):
                    notes = lines
                    route.append(.notes)
                case .trace(let profile):
                    if draft.forms.isEmpty { draft = profile }
                    else if draft.mergeExamples(from: profile) == 0 { noNewSamples(); return }
                    markChanged()
                }
            } catch { if !Task.isCancelled { report(error) } }
        }
    }

    private func markChanged() {
        hasChanges = true
        draft.updated = Date()
    }

    private func add(_ items: [InkSample]) -> Bool {
        var count = 0
        for item in items where item.included {
            if draft.addForm(item.glyph, for: item.label) { count += 1 }
        }
        guard count > 0 else { noNewSamples(); return false }
        markChanged()
        return true
    }

    private func noNewSamples() {
        error = tr("Keine neue Variante. Pro Zeichen sind fünf verschiedene Beispiele möglich.",
                   "No new variants. Each character can have up to five different examples.")
    }

    private func finishStep() {
        route.removeAll()
        notes = []
        samples = []
    }

    private func report(_ failure: Error) {
        let ns = failure as NSError
        if ns.domain != NSCocoaErrorDomain || ns.code != NSUserCancelledError { error = failure.localizedDescription }
    }
}

private struct ProfileProgress: View {
    let profile: InkProfile

    var body: some View {
        if profile.ready {
            Label(profile.textReady ? tr("Handschrift bereit", "Handwriting ready") : tr("Mathematik bereit", "Ready for math"),
                  systemImage: "checkmark.circle.fill").foregroundStyle(Color.hwAccent)
        } else {
            let math = profile.letterCount == 0 && !profile.realCharacters.isDisjoint(with: ProfileAlphabet.math)
            let count = math ? profile.realCharacters.intersection(ProfileAlphabet.math).count : profile.letterCount
            let needed = ProfileAlphabet.missing(real: profile.realCharacters, mathOnly: math)
            Text(math ? tr("Acht Zeichen, davon zwei Rechenzeichen", "Eight characters including two math symbols") :
                    tr("\(count) von 8 Buchstaben erkannt", "\(count) of 8 letters recognized"))
            ProgressView(value: Double(min(8, count)), total: 8)
            Text(tr("Zum Beispiel  ", "Try writing  ") + needed.prefix(max(2, 8 - count)).map(String.init).joined(separator: "  "))
                .foregroundStyle(Color.hwMuted)
        }
    }
}
