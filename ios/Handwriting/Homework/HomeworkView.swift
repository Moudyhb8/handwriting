import AVFoundation
import PhotosUI
import SwiftUI
import UniformTypeIdentifiers

struct HomeworkView: View {
    let incoming: [URL]
    let onComplete: (Notebook) -> Void
    @EnvironmentObject private var account: AccountModel
    @State private var resultsOnly = false
    @State private var sending = false
    @State private var english = tr("de", "en") == "en"

    @Environment(\.dismiss) private var dismiss
    @State private var reader = WorksheetImages()
    @State private var pages: [WorksheetPage] = []
    @State private var current = 0
    @State private var showPDF = false
    @State private var showPhotos = false
    @State private var photos: [PhotosPickerItem] = []
    @State private var showCamera = false
    @State private var adjust = false
    @State private var examples = false
    @State private var imported = false
    @State private var progress = ""
    @State private var failure: String?
    @State private var work: Task<Void, Never>?

    private var selectedCount: Int { pages.filter(\.included).count }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if pages.indices.contains(current) {
                        pageControls(pages[current])
                        Picker(tr("Antwort", "Answer"), selection: $resultsOnly) {
                            Text(tr("Mit Lösungsweg", "Show working")).tag(false)
                            Text(tr("Nur Ergebnisse", "Results only")).tag(true)
                        }.pickerStyle(.segmented)
                        Picker(tr("Antwortsprache","Answer language"), selection: $english) {
                            Text("Deutsch").tag(false)
                            Text("English").tag(true)
                        }
                    } else {
                        sources
                    }
                    if let failure {
                        Label(failure, systemImage: "exclamationmark.triangle")
                            .font(.callout).foregroundStyle(.primary)
                    }
                }
                .frame(maxWidth: 620)
                .padding()
                .frame(maxWidth: .infinity)
                .disabled(work != nil)
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .safeAreaInset(edge: .bottom) {
                if work != nil {
                    HStack(spacing: 12) {
                        ProgressView()
                        Text(progress).font(.callout)
                        Spacer()
                        Button(tr("Abbrechen", "Cancel")) { work?.cancel() }
                    }.padding().background(.bar)
                } else if !pages.isEmpty {
                    Button { sending = true } label: {
                        Label(tr("Aufgaben lösen", "Solve homework"), systemImage: "text.viewfinder")
                    }
                    .buttonStyle(PrimaryButton()).disabled(selectedCount == 0)
                    .padding(.horizontal).padding(.vertical, 8).background(.bar)
                }
            }
            .navigationTitle(tr("Aufgaben lösen", "Solve homework"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(tr("Schließen", "Close")) { work?.cancel(); dismiss() }
                }
            }
            .confirmationDialog(tr("Auswahl an OpenAI senden?", "Send selection to OpenAI?"),
                                isPresented: $sending, titleVisibility: .visible) {
                Button(tr("Senden und lösen", "Send and solve"), action: solve)
                Button(tr("Abbrechen", "Cancel"), role: .cancel) {}
            } message: {
                Text(tr("\(selectedCount) ausgewählte Seiten werden als Bilder an OpenAI gesendet. Entferne persönliche Daten vorher. Die Anfrage verbraucht Kontingent.",
                        "\(selectedCount) selected pages will be sent as images to OpenAI. Remove personal data first. This request uses quota."))
            }
            .onAppear {
                guard !imported else { return }
                imported = true
                if !incoming.isEmpty { open(incoming) }
            }
        }
        .tint(Color.hwAccent)
        .interactiveDismissDisabled(work != nil)
        .fileImporter(isPresented: $showPDF, allowedContentTypes: [.pdf]) { result in
            switch result {
            case .success(let url): open([url])
            case .failure(let error): failure = error.localizedDescription
            }
        }
        .photosPicker(isPresented: $showPhotos, selection: $photos,
                      maxSelectionCount: max(1, WorksheetImages.maxPhotos - pages.count),
                      selectionBehavior: .ordered, matching: .images)
        .onChange(of: photos) { _, selected in
            guard !selected.isEmpty else { return }
            photos = []
            load {
                var added: [WorksheetPage] = []
                for item in selected {
                    try Task.checkCancellation()
                    guard let data = try await item.loadTransferable(type: Data.self) else {
                        throw StudioError.message(tr("Dieses Foto ist nicht verfügbar.", "This photo is unavailable."))
                    }
                    added.append(try await reader.photo(data))
                }
                return added
            }
        }
        .fullScreenCover(isPresented: $showCamera) {
            WorksheetCamera { image in
                showCamera = false
                if let image { load { [reader] in [try await reader.camera(image)] } }
            }.ignoresSafeArea()
        }
    }

    private var sources: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(tr("Aufgabenblatt wählen", "Choose a worksheet")).font(.title2.bold())
            Text(tr("Eine PDF oder bis zu sechs Bilder, auch Screenshots. Prüfe die Seiten vor dem Senden.",
                    "One PDF or up to six images, including screenshots. Review the pages before sending."))
                .foregroundStyle(Color.hwMuted)
            Button { showPDF = true } label: {
                Label(tr("PDF wählen", "Choose PDF"), systemImage: "doc")
            }.buttonStyle(PrimaryButton())
            imageButtons
            DisclosureGroup(tr("Was kann ich berechnen?", "What can I solve?"), isExpanded: $examples) {
                Text(tr("Zum Beispiel Brüche, Prozent, Wurzeln, lineare Gleichungen, 2×2-Systeme, Mittelwert und Median. Unklare Aufgaben bleiben offen.",
                        "Examples include fractions, percentages, roots, linear equations, 2×2 systems, mean and median. Unclear tasks stay open."))
                    .font(.callout).foregroundStyle(Color.hwMuted).padding(.top, 8)
            }.padding(.top, 8)
        }
    }

    @ViewBuilder private var imageButtons: some View {
        Button { showPhotos = true } label: {
            Label(tr("Bilder auswählen", "Choose images"), systemImage: "photo.on.rectangle")
        }.buttonStyle(SecondaryButton())
        if UIImagePickerController.isSourceTypeAvailable(.camera) {
            Button(action: takePhoto) {
                Label(tr("Foto aufnehmen", "Take photo"), systemImage: "camera")
            }.buttonStyle(SecondaryButton())
        }
    }

    @ViewBuilder
    private func pageControls(_ page: WorksheetPage) -> some View {
        HStack {
            Button { current -= 1 } label: { Image(systemName: "chevron.left").frame(width: 44, height: 44) }
                .disabled(current == 0).accessibilityLabel(tr("Vorherige Seite", "Previous page"))
            Spacer()
            Menu {
                ForEach(pages.indices, id: \.self) { i in
                    Button { current = i } label: {
                        Label(tr("Seite \(i + 1)", "Page \(i + 1)"), systemImage: pages[i].included ? "checkmark.circle.fill" : "circle")
                    }
                }
            } label: {
                Label(tr("Seite \(current + 1) von \(pages.count)", "Page \(current + 1) of \(pages.count)"), systemImage: "chevron.down")
                    .font(.headline)
            }
            Spacer()
            Button { current += 1 } label: { Image(systemName: "chevron.right").frame(width: 44, height: 44) }
                .disabled(current + 1 >= pages.count).accessibilityLabel(tr("Nächste Seite", "Next page"))
        }
        WorksheetPreview(page: page, reader: reader)
            .frame(height: adjust ? 230 : 340)
            .frame(maxWidth: .infinity)
            .background(Color.card, in: RoundedRectangle(cornerRadius: 16))

        HStack {
            Button(adjust ? tr("Fertig", "Done") : tr("Anpassen", "Adjust")) { adjust.toggle() }
            Spacer()
            Button {
                pages[current].edits.rotation = (page.edits.rotation + 1) % 4
                let old = page.edits
                pages[current].edits.left = old.bottom
                pages[current].edits.top = old.left
                pages[current].edits.right = old.top
                pages[current].edits.bottom = old.right
            } label: {
                Image(systemName: "rotate.right").frame(width: 44, height: 44)
            }.accessibilityLabel(tr("Drehen", "Rotate"))
            if !page.isPDF {
                Button(role: .destructive) {
                    pages.remove(at: current)
                    current = max(0, min(pages.count - 1, current))
                    if pages.isEmpty { adjust = false }
                    failure = nil
                } label: { Image(systemName: "trash").frame(width: 44, height: 44) }
                    .accessibilityLabel(tr("Seite entfernen", "Remove page"))
            }
        }
        if adjust {
            WorksheetAdjustments(edits: Binding(get: { page.edits }, set: { updated in
                if let i = pages.firstIndex(where: { $0.id == page.id }) { pages[i].edits = updated }
            }))
            if !page.isPDF && pages.count > 1 {
                HStack {
                    Button(tr("Nach vorn", "Move earlier")) { pages.swapAt(current, current - 1); current -= 1 }
                        .disabled(current == 0)
                    Spacer()
                    Button(tr("Nach hinten", "Move later")) { pages.swapAt(current, current + 1); current += 1 }
                        .disabled(current + 1 >= pages.count)
                }
            }
        } else if page.isPDF {
            if pages.count > 1 {
                Toggle(tr("Diese Seite einlesen", "Include this page"), isOn: Binding(
                    get: { page.included }, set: { pages[current].included = $0 }
                ))
                HStack {
                    Text(tr("\(selectedCount) ausgewählt", "\(selectedCount) selected")).foregroundStyle(Color.hwMuted)
                    Spacer()
                    Button(selectedCount == pages.count ? tr("Nur diese", "Only this one") : tr("Alle", "Select all")) {
                        let all = selectedCount == pages.count
                        for i in pages.indices { pages[i].included = !all || current == i }
                    }
                }.font(.callout)
            }
            Button(tr("Andere PDF oder Bilder", "Choose another PDF or images")) {
                pages = []
                current = 0
                failure = nil
            }
        } else if pages.count < WorksheetImages.maxPhotos {
            DisclosureGroup(tr("Seite hinzufügen", "Add page")) {
                VStack(spacing: 10) { imageButtons }.padding(.top, 10)
            }
        }
    }

    private func takePhoto() {
        failure = nil
        progress = tr("Kamera öffnen …", "Opening camera…")
        work = Task { @MainActor in
            defer { work = nil }
            let granted = await AVCaptureDevice.requestAccess(for: .video)
            guard !Task.isCancelled else { return }
            if granted { showCamera = true }
            else {
                failure = tr("Erlaube den Kamerazugriff in den Einstellungen oder wähle ein Bild.",
                             "Allow camera access in Settings or choose an image.")
            }
        }
    }

    private func open(_ urls: [URL]) { load { [reader] in try await reader.open(urls) } }

    private func load(_ operation: @escaping () async throws -> [WorksheetPage]) {
        guard work == nil else { return }
        progress = tr("Blatt wird vorbereitet …", "Preparing worksheet…")
        failure = nil
        work = Task { @MainActor in
            defer { work = nil }
            do {
                let added = try await operation()
                try Task.checkCancellation()
                guard pages.isEmpty || added.allSatisfy({ !$0.isPDF }) && pages.count + added.count <= WorksheetImages.maxPhotos else {
                    throw StudioError.message(tr("Bitte höchstens sechs Bilder pro Aufgabenblatt wählen.", "Select up to six images per worksheet."))
                }
                current = pages.count
                pages += added
                adjust = false
            } catch {
                if !Task.isCancelled { failure = error.localizedDescription }
            }
        }
    }

    private func solve() {
        guard work == nil, selectedCount > 0 else { return }
        guard let login = account.access, login.valid else { return }
        let operation = UUID()
        failure = nil
        work = Task { @MainActor in
            defer { work = nil }
            do {
                var images = [Int: Data]()
                for (i, page) in pages.enumerated() where page.included {
                    progress = tr("Seite \(images.count + 1) von \(selectedCount)", "Page \(images.count + 1) of \(selectedCount)")
                    let bitmap = try await reader.preview(page)
                    guard i < 6, let jpeg = bitmap.jpegData(compressionQuality: 0.85),
                          jpeg.count <= 900_000 else { throw HomeworkSheet.Failure.tooLarge }
                    images[i + 1] = jpeg
                }
                try Task.checkCancellation()
                progress = tr("Aufgaben werden gelöst …", "Solving worksheet…")
                let book = try await account.solve(images, english: english, resultsOnly: resultsOnly,
                                                   operation: operation, login: login)
                try Task.checkCancellation()
                guard account.access === login, login.valid else { return }
                onComplete(book)
            } catch AccountFailure.rate {
                failure = tr("Kontingent erreicht. Bitte später prüfen.", "Usage limit reached. Check again later.")
            } catch HomeworkSheet.Failure.tooLarge {
                failure = tr("Wähle bis zu sechs kleinere Seiten.", "Select up to six smaller pages.")
            } catch {
                if !Task.isCancelled {
                    failure = tr("Keine bestätigte Lösung. Deine Auswahl bleibt erhalten.",
                                 "No confirmed solution. Your selection is still here.")
                }
            }
        }
    }
}

private struct WorksheetAdjustments: View {
    @Binding var edits: WorksheetPage.Edits

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(tr("Ausschnitt", "Crop")).font(.headline)
            margin(tr("Links", "Left"), $edits.left)
            margin(tr("Rechts", "Right"), $edits.right)
            margin(tr("Oben", "Top"), $edits.top)
            margin(tr("Unten", "Bottom"), $edits.bottom)
            Toggle(tr("Papier ausrichten", "Straighten paper"), isOn: $edits.straighten)
            Toggle(tr("Schatten aufhellen", "Lift shadows"), isOn: $edits.brighten)
            Button(tr("Zurücksetzen", "Reset")) { edits = .init() }
        }
    }

    private func margin(_ name: String, _ amount: Binding<Double>) -> some View {
        HStack {
            Text(name).font(.callout).frame(minWidth: 64, alignment: .leading)
            Slider(value: amount, in: 0...0.45, step: 0.01) { Text(name) }
                .accessibilityValue(amount.wrappedValue.formatted(.percent))
            Text(amount.wrappedValue, format: .percent).font(.caption.monospacedDigit()).foregroundStyle(Color.hwMuted)
        }
    }
}

struct WorksheetPreview: View {
    let page: WorksheetPage
    let reader: WorksheetImages
    @State private var image: UIImage?
    @State private var displayedPage: UUID?
    @State private var error: String?

    private struct Key: Equatable {
        let id: UUID
        let edits: WorksheetPage.Edits
    }

    var body: some View {
        Group {
            if let error {
                Text(error).font(.callout).multilineTextAlignment(.center).padding()
            } else if let image {
                Image(uiImage: image).resizable().scaledToFit().accessibilityLabel(tr("Vorschau", "Preview"))
            } else {
                ProgressView()
            }
        }
        .task(id: Key(id: page.id, edits: page.edits)) {
            do {
                error = nil
                if displayedPage != page.id {
                    image = nil
                    displayedPage = page.id
                }
                try await Task.sleep(for: .milliseconds(100))
                let result = try await reader.preview(page)
                try Task.checkCancellation()
                image = result
            } catch let problem {
                if !Task.isCancelled { error = problem.localizedDescription }
            }
        }
    }
}

private struct WorksheetCamera: UIViewControllerRepresentable {
    let picked: (UIImage?) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(picked) }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let camera = UIImagePickerController()
        camera.sourceType = .camera
        camera.mediaTypes = [UTType.image.identifier]
        camera.delegate = context.coordinator
        return camera
    }

    func updateUIViewController(_ controller: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let picked: (UIImage?) -> Void
        init(_ picked: @escaping (UIImage?) -> Void) { self.picked = picked }
        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) { picked(nil) }
        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            picked(info[.originalImage] as? UIImage)
        }
    }
}
