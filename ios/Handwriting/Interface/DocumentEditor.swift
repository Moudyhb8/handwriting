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
        case style, sample, text, details, review, comparison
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
    @State private var output: Data?
    @State private var fileOperation = UUID()
    @State private var fetchSaved = false
    @State private var sheet: Sheet?
    @State private var showSampleAfterStyle = false
    @State private var accepted = false
    @State private var retry = 0
    @State private var savingProfile = false
    @State private var profileError: String?
    @State private var confirmDiscard = false
    @State private var committing = false
    @State private var previous: Notebook?
    @State private var changedBook: Notebook?
    @State private var basis: Int
    @State private var conflict=false
    @State private var alternate:Notebook?
    @State private var copyID=UUID()
    @State private var copyOperation=UUID()

    init(workspace: Workspace) {
        source = workspace.source
        _book = State(initialValue: workspace.book)
        _basis = State(initialValue: workspace.basis)
    }

    private var profile: InkProfile? {
        studio.archive.profiles.first(where: { $0.id == book.profileID }) ?? studio.archive.active
    }
    private var request: RenderRequest { RenderRequest(book: book, revision: profile?.updated, retry: retry) }
    private var current: RenderPreview? { preview?.request == request ? preview : nil }
    private var canExport: Bool {
        guard studio.access.valid, !conflict, saveError==nil, let current, profile?.ready == true else { return false }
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
            if fetchSaved {
                fetchSaved = false
                Task { await exportPDF(existing:true) }
            }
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
            case .comparison:
                NavigationStack {
                    List {
                        version(book, tr("Dieses Gerät","This device"))
                        if let alternate { version(alternate,tr("Anderes Gerät","Other device")) }
                        else { Text(tr("Auf dem anderen Gerät gelöscht.","Deleted on the other device.")) }
                    }
                    .navigationTitle(tr("Vergleichen","Compare"))
                    .toolbar {
                        ToolbarItem(placement:.cancellationAction) { CloseButton() }
                        ToolbarItem(placement:.confirmationAction) {
                            Button(tr("Als Kopie behalten","Keep as a copy")) {
                                sheet=nil
                                Task { await keepCopy() }
                            }.disabled(committing)
                        }
                    }
                }
            case .review:
                if let current, let profile {
                    SolutionReview(book:book,profile:profile,before:current.document.data,
                                   revision:basis) { updated in
                        basis=studio.revision(updated.id)
                        previous = book
                        changedBook = updated
                        book = updated
                        sheet = nil
                    }
                }
            }
        }
        .fileExporter(isPresented: $exporting, document: output.map { PDFFile($0, access: studio.access) },
                       contentType: .pdf, defaultFilename: filename) { result in
            output = nil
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
                    if conflict {
                        Button(tr("Vergleichen","Compare")) { Task { await compareVersions() } }.disabled(committing)
                        Button(tr("Als Kopie behalten","Keep as a copy")) { Task { await keepCopy() } }.disabled(committing)
                    } else { Button(tr("Erneut sichern", "Retry saving")) { retry += 1 } }
                }
            }
            if book.solution, book.solutionStructure != nil, book.structuredText == book.text {
                HStack {
                    Button(tr("Lösung anpassen", "Adjust solution")) { sheet = .review }
                        .disabled(current == nil || saveError != nil || profile == nil || committing || studio.revision(book.id)==0)
                    if let previous, changedBook == book {
                        Spacer()
                        Button(tr("Rückgängig","Undo")) {
                            committing = true
                            Task {
                                defer { committing = false }
                                do {
                                    try await studio.save(.store(previous,nil),expected:basis)
                                    basis=studio.revision(previous.id)
                                    book = previous
                                    self.previous = nil
                                    changedBook = nil
                                } catch { message = error.localizedDescription }
                            }
                        }.disabled(committing)
                    }
                }.frame(minHeight:44)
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
            Button { Task { await exportPDF(existing:false) } } label: {
                Label(tr("PDF speichern", "Save PDF"), systemImage: "arrow.down.doc")
            }.buttonStyle(PrimaryButton()).disabled(!canExport || committing || saveError != nil).accessibilityIdentifier("editor.export")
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
                if !book.hasOriginal && studio.revision(book.id)>0 {
                    Button(tr("Gespeicherte PDF laden","Download saved PDF")) {
                        fetchSaved = true
                        sheet = nil
                    }.disabled(committing)
                }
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

    @MainActor private func exportPDF(existing:Bool) async {
        guard !committing, studio.access.valid, let current, existing || (canExport && saveError == nil) else { return }
        let original=request
        committing=true
        defer { committing=false }
        do {
            let bytes: Data
            if book.hasOriginal { bytes=current.document.data }
            else {
                guard studio.revision(book.id)==basis else { throw SyncFailure.conflict }
                bytes=try await studio.transferPDF(book.id,upload:existing ? nil : current.document.data,operation:fileOperation)
                basis=studio.revision(book.id)
            }
            try studio.access.check()
            guard original == request else { throw SyncFailure.conflict }
            output=bytes
            fileOperation=UUID()
            exporting=true
        } catch SyncFailure.conflict {
            conflict=true
            saveError=SyncFailure.conflict.errorDescription
        } catch SyncFailure.unsupported {
            message=existing ? tr("Für diese Fassung ist keine geprüfte PDF verfügbar.","No verified PDF is available for this version.")
                             : tr("Die PDF konnte nicht im Konto gespeichert werden. Maximale Größe 16 MB.",
                                  "The PDF could not be saved to your account. Maximum size 16 MB.")
        } catch {
            message=tr("PDF nicht übertragen. Prüfe deine Verbindung und versuche es erneut.",
                       "PDF transfer failed. Check your connection and try again.")
        }
    }

    private func version(_ value:Notebook,_ label:String) -> some View {
        Section(label) {
            Text(value.title).bold()
            Text((value.style.letterPaper ? "Letter" : "A4") + " · \(Int(value.style.size)) pt")
            Text(tr("Rand","Margin") + " · \(Int(value.style.margin)) mm")
            Text(tr("Zeichenabstand","Letter spacing") + " · \(value.style.tracking)")
            if alternate?.text != book.text { Text(value.text) }
            else { Text(tr("Gleicher Text","Identical text")).foregroundStyle(.secondary) }
        }
    }

    @MainActor private func compareVersions() async {
        guard !committing, conflict else { return }
        committing=true
        defer { committing=false }
        do {
            alternate=try await studio.latestNote(book.id)
            try studio.access.check()
            sheet = .comparison
        } catch { message=error.localizedDescription }
    }

    @MainActor private func keepCopy() async {
        guard conflict, !committing, studio.access.valid else { return }
        committing=true
        defer { committing=false }
        do {
            let name=String(book.title.prefix(85))+tr(" – Kopie"," – Copy")
            let copy=try AccountNote.independent(book,id:copyID,title:name)
            try await studio.save(.store(copy,nil),expected:0,operation:copyOperation)
            try studio.access.check()
            basis=studio.revision(copy.id)
            book=copy
            previous=nil
            changedBook=nil
            saveError=nil
            conflict=false
            alternate=nil
            copyID=UUID()
            copyOperation=UUID()
            message=tr("Kopie im Konto gespeichert","Copy saved to your account")
        } catch { message=error.localizedDescription }
    }

    @MainActor private func render(_ request: RenderRequest) async {
        fileOperation=UUID()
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
            // Opening a downloaded revision or a just-saved proposal is a read.
            if var stored = studio.archive.notebooks.first(where: { $0.id == request.book.id }) {
                stored.modified = request.book.modified
                if stored == request.book && studio.revision(request.book.id)>0 {
                    basis=studio.revision(request.book.id)
                    conflict=false
                    return
                }
            }
            committing = true
            defer { committing = false }
            do {
                try await studio.save(.store(request.book, input),expected:basis)
                basis=studio.revision(request.book.id)
                conflict=false
            } catch SyncFailure.conflict {
                if !Task.isCancelled {
                    conflict=true
                    saveError=SyncFailure.conflict.errorDescription
                }
            } catch {
                if !Task.isCancelled {
                    saveError = (error as? SyncFailure)?.errorDescription ??
                        tr("Speichern fehlgeschlagen. Prüfe deine Verbindung und den Speicherplatz.",
                           "Saving failed. Check your connection and free space.")
                }
            }
        } catch is CancellationError { return }
        catch { if !Task.isCancelled { failure = error.localizedDescription } }
    }
}

private struct SolutionReview: View {
    @EnvironmentObject private var studio: Studio
    @Environment(\.dismiss) private var dismiss
    @Environment(\.horizontalSizeClass) private var width
    let book: Notebook
    let profile: InkProfile
    let before: Data
    let revision: Int
    let apply: (Notebook) -> Void
    @State private var selected: ReviewBlock?
    @State private var revise = false
    @State private var prompt = ""
    @State private var consent = false
    @State private var busy = false
    @State private var reply: ReviewReply?
    @State private var draft: Notebook?
    @State private var rendered: Data?
    @State private var problem: String?
    @State private var operation = UUID()
    @State private var nextRequest = Date.distantPast

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment:.leading,spacing:16) {
                    if let blocks = try? ReviewBlock.blocks(book) {
                        ScrollView(.horizontal,showsIndicators:false) {
                            HStack {
                                ForEach(blocks) { item in
                                    Button(item.label + ")") {
                                        selected = item
                                        reset()
                                    }.buttonStyle(.bordered).tint(selected == item ? Color.accentColor : Color.secondary)
                                    .disabled(item.answer.isEmpty)
                                    .frame(minHeight:44)
                                }
                            }
                        }
                    } else { Text(tr("Aufgabenstruktur prüfen.","Check the exercise structure.")) }
                    if let selected {
                        Text(selected.question)
                        Text(selected.answer).font(.headline)
                        if let reply {
                            Text(reply.reason)
                            if reply.kind == "explanation" && draft == nil {
                                Button(tr("In Lösung übernehmen","Include in solution")) {
                                    Task { await compare(reply,selected) }
                                }
                            }
                            if let rendered, let draft {
                                let layout = width == .regular ? AnyLayout(HStackLayout()) : AnyLayout(VStackLayout())
                                layout {
                                    VStack { Text(tr("Bisher","Current")); PDFPreview(data:before).frame(height:350) }
                                    VStack { Text(tr("Vorschlag","Proposed")); PDFPreview(data:rendered).frame(height:350) }
                                }
                                Button(tr("Übernehmen","Apply")) { Task { await accept(draft) } }
                                    .buttonStyle(PrimaryButton())
                            }
                            Button(tr("Weiter anpassen","Adjust again")) { reset() }
                        } else {
                            Picker(tr("Aktion","Action"),selection:$revise) {
                                Text(tr("Frage stellen","Ask a question")).tag(false)
                                Text(tr("Lösung ändern","Revise answer")).tag(true)
                            }.pickerStyle(.segmented)
                            .onChange(of:revise) { _,_ in consent=false; operation=UUID() }
                            TextField(tr("Deine Nachricht","Your message"),text:$prompt,axis:.vertical)
                                .lineLimit(2...5).textFieldStyle(.roundedBorder)
                                .onChange(of:prompt) { _,_ in consent=false; operation=UUID() }
                            Toggle(tr("Gewählte Aufgabe, Antwort und Nachricht an OpenAI senden. Das verbraucht Kontingent.",
                                      "Send this exercise, answer and message to OpenAI. This uses quota."),isOn:$consent)
                            TimelineView(.periodic(from: .now, by:1)) { time in
                                let wait = Int(ceil(nextRequest.timeIntervalSince(time.date)))
                                let title = revise ? tr("Vorschlag anfordern","Request proposal") : tr("Frage senden","Send question")
                                Button(wait > 0 ? tr("Weiter in \(wait) s","Continue in \(wait) s") : title) {
                                    Task { await submit(selected) }
                                }.buttonStyle(PrimaryButton()).disabled(!consent || wait>0 || prompt.utf16.count>600 ||
                                    prompt.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty)
                            }
                        }
                    } else { Text(tr("Wähle eine Teilaufgabe.","Choose an exercise.")) }
                    if busy { ProgressView() }
                }.frame(maxWidth:980).padding()
            }
            .navigationTitle(tr("Lösung anpassen","Adjust solution"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement:.cancellationAction) {
                Button(tr("Verwerfen","Discard")) { dismiss() }.disabled(busy)
            } }
            .disabled(busy)
        }.interactiveDismissDisabled(busy).problem($problem)
    }

    private func reset() {
        consent=false
        reply=nil
        draft=nil
        rendered=nil
        prompt=""
        operation=UUID()
    }

    @MainActor private func submit(_ block:ReviewBlock) async {
        guard !busy, consent, Date()>=nextRequest else { return }
        busy=true
        defer { busy=false }
        do {
            let item = try await studio.review(book,revision:revision,block:block,instruction:prompt,
                                               revise:revise,operation:operation,consent:consent)
            nextRequest=Date().addingTimeInterval(5.1)
            reply=item
            if item.kind == "proposal" { await compare(item,block) }
        } catch { problem=error.localizedDescription }
    }

    @MainActor private func compare(_ item:ReviewReply,_ block:ReviewBlock) async {
        busy=true
        defer { busy=false }
        do {
            let next=try item.preview(book,revision:revision,block:block)
            let permission=studio.access
            let pen=profile
            let result=try await Task.detached(priority:.userInitiated) {
                try WritingEngine.render(access:permission,pdf:nil,text:next.text,profile:pen,style:next.style)
            }.value
            try permission.check()
            guard !result.overflow else { throw SyncFailure.unsupported }
            rendered=result.data
            draft=next
        } catch { problem=error.localizedDescription }
    }

    @MainActor private func accept(_ next:Notebook) async {
        guard !busy, studio.revision(book.id)==revision else { return }
        busy=true
        defer { busy=false }
        do {
            try await studio.save(.store(next,nil),expected:revision)
            try studio.access.check()
            apply(next)
        } catch { problem=error.localizedDescription }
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
