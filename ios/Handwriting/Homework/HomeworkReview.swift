import SwiftUI

struct HomeworkReview: View {
    @State var sheet: HomeworkSheet
    let pages: [WorksheetPage]
    let reader: WorksheetImages
    let onComplete: (String) -> Void

    @State private var correction: HomeworkItem?
    @State private var withSteps = true
    @State private var onlyOpen = false

    private var openCount: Int { sheet.items.count - sheet.solved }

    var body: some View {
        List {
            Section {
                if openCount > 0 {
                    Toggle(tr("Nur offene Aufgaben (\(openCount))", "Only open tasks (\(openCount))"), isOn: $onlyOpen)
                }
                if sheet.solved > 0 {
                    Toggle(tr("Mit Lösungsweg", "Include steps"), isOn: $withSteps)
                }
            } header: {
                Text(tr("\(sheet.solved) von \(sheet.items.count) gelöst", "\(sheet.solved) of \(sheet.items.count) solved"))
                    .font(.headline).foregroundStyle(.primary).textCase(nil)
            } footer: {
                if sheet.items.contains(where: { $0.scanned || $0.conflict != nil }) {
                    Text(tr("Vergleiche Zahlen, Vorzeichen und Einheiten mit dem Original.",
                            "Compare numbers, signs and units with the original."))
                }
            }
            ForEach(sheet.items) { item in
                if !onlyOpen || item.solution == nil {
                    Section {
                        taskRow(item)
                    }
                }
            }
        }
        .navigationTitle(tr("Lösungen prüfen", "Review solutions"))
        .navigationBarTitleDisplayMode(.inline)
        .safeAreaInset(edge: .bottom) {
            if sheet.solved > 0 {
                Button {
                    onComplete(sheet.output(withSteps: withSteps))
                } label: {
                    Label(tr("In Handschrift übernehmen", "Use in handwriting"), systemImage: "pencil.line")
                }
                .buttonStyle(PrimaryButton())
                .padding(.horizontal).padding(.vertical, 8).background(.bar)
            } else {
                Text(tr("Keine Aufgabe sicher gelöst. Prüfe den erkannten Text oder passe das Blatt an.",
                        "No task could be solved reliably. Check the recognized text or adjust the worksheet."))
                    .font(.callout).padding().frame(maxWidth: .infinity).background(.bar)
            }
        }
        .sheet(item: $correction) { item in
            HomeworkCorrection(item: item, page: pages[item.page - 1], reader: reader, solver: sheet.solver) { text in
                if sheet.correct(id: item.id, question: text) {
                    if openCount == 0 { onlyOpen = false }
                    correction = nil
                }
            }
        }
    }

    private func taskRow(_ item: HomeworkItem) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .firstTextBaseline) {
                if !item.number.isEmpty {
                    Text(tr("Aufgabe \(item.number)", "Task \(item.number)")).font(.headline)
                }
                Spacer()
                Text(tr("Seite \(item.page)", "Page \(item.page)")).font(.caption).foregroundStyle(Color.hwMuted)
            }
            if !item.question.isEmpty {
                Text(verbatim: item.question).fixedSize(horizontal: false, vertical: true).textSelection(.enabled)
            }
            if let solution = item.solution {
                if withSteps && !solution.steps.isEmpty {
                    DisclosureGroup(tr("Lösungsweg", "Steps")) {
                        Text(verbatim: solution.steps.joined(separator: "\n"))
                            .font(.callout).padding(.top, 6)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
                Label(solution.answer, systemImage: "checkmark.circle.fill")
                    .font(.headline).foregroundStyle(Color.hwAccent)
            } else {
                Label(reason(item), systemImage: "exclamationmark.circle").font(.callout).foregroundStyle(Color.hwMuted)
            }
            Button(tr("Prüfen und korrigieren", "Check and correct")) { correction = item }
                .buttonStyle(.borderless).font(.callout.weight(.medium)).frame(minHeight: 36)
        }
        .padding(.vertical, 6)
    }

    private func reason(_ item: HomeworkItem) -> String {
        if item.conflict != nil {
            return tr("PDF-Text und Scan weichen ab. Prüfe das Original.", "The PDF text and scan differ. Check the original.")
        }
        if item.question.isEmpty { return tr("Kein Text erkannt.", "No text recognized.") }
        if item.question.range(of: "diagramm?|abbildung|skizze|figure|graph|picture|chart", options: [.caseInsensitive, .regularExpression]) != nil {
            return tr("Prüfe die Abbildung auf dem Blatt.", "Check the diagram on the worksheet.")
        }
        return tr("Offen. Prüfe die Eingabe oder löse die Aufgabe selbst.", "Unsolved. Check the text or solve this task yourself.")
    }
}

private struct HomeworkCorrection: View {
    let item: HomeworkItem
    let page: WorksheetPage
    let reader: WorksheetImages
    let solver: HomeworkSolver
    let save: (String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var question: String
    @State private var attempted = false

    init(item: HomeworkItem, page: WorksheetPage, reader: WorksheetImages,
         solver: HomeworkSolver, save: @escaping (String) -> Void) {
        self.item = item
        self.page = page
        self.reader = reader
        self.solver = solver
        self.save = save
        _question = State(initialValue: item.question)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    NavigationLink {
                        WorksheetZoom(page: page, reader: reader)
                            .navigationTitle(tr("Seite \(item.page)", "Page \(item.page)"))
                    } label: {
                        WorksheetPreview(page: page, reader: reader)
                            .frame(height: 220).frame(maxWidth: .infinity)
                            .overlay(alignment: .bottomTrailing) {
                                Image(systemName: "plus.magnifyingglass").padding(12)
                                    .background(.regularMaterial, in: Circle())
                            }
                    }.accessibilityLabel(tr("Original vergrößern", "Enlarge original"))
                    if let scan = item.conflict {
                        Text(tr("PDF-Text und Scan weichen ab. Übernimm die richtige Fassung oder korrigiere den Text.",
                                "The PDF text and scan differ. Choose the correct version or edit the text.")).font(.callout)
                        Button { question = item.question } label: {
                            Text(tr("PDF", "PDF") + " · " + item.question)
                        }
                        Button { question = scan } label: { Text(tr("Scan", "Scan") + " · " + scan) }
                    }
                    Text(tr("Aufgabe ohne Nummer", "Task without number")).font(.headline)
                    TextField(tr("Zum Beispiel 3/8 + 1/4", "For example 3/8 + 1/4"), text: $question, axis: .vertical)
                        .lineLimit(2...8).textFieldStyle(.roundedBorder)
                        .textInputAutocapitalization(.never).autocorrectionDisabled()
                        .onChange(of: question) { _, _ in attempted = false }
                    if question.utf16.count > 500 {
                        Text(tr("Bitte höchstens 500 Zeichen eingeben.", "Use up to 500 characters.")).font(.callout)
                    } else if attempted {
                        Text(tr("Diese Aufgabe kann ich lokal nicht sicher lösen. Prüfe Zahlen und Rechenzeichen.",
                                "I can’t solve this reliably offline. Check numbers and operators.")).font(.callout)
                    }
                    Button {
                        guard question.rangeOfCharacter(from: .controlCharacters.union(.newlines)) == nil,
                              solver.solve(question) != nil else {
                            attempted = true
                            return
                        }
                        save(question)
                    } label: {
                        Text(tr("Neu berechnen", "Recalculate"))
                    }.buttonStyle(PrimaryButton()).disabled(question.isEmpty || question.utf16.count > 500)
                }
                .frame(maxWidth: 620)
                .padding().frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(tr("Aufgabe prüfen", "Check task"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(tr("Abbrechen", "Cancel")) { dismiss() } }
            }
        }
        .tint(Color.hwAccent)
    }
}

private struct WorksheetZoom: View {
    let page: WorksheetPage
    let reader: WorksheetImages
    @State private var scale = 1.0

    var body: some View {
        GeometryReader { proxy in
            ScrollView([.horizontal, .vertical]) {
                WorksheetPreview(page: page, reader: reader)
                    .frame(width: proxy.size.width * scale, height: proxy.size.height * scale)
            }
        }
        .safeAreaInset(edge: .bottom) {
            HStack {
                Image(systemName: "minus.magnifyingglass")
                Slider(value: $scale, in: 1...4) { Text(tr("Vergrößerung", "Zoom")) }
                Image(systemName: "plus.magnifyingglass")
            }.padding().background(.bar)
        }
    }
}
