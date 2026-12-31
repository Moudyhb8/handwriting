import SwiftUI

struct StyleView: View {
    @State private var draft: Notebook
    let profiles: [InkProfile]
    let finish: (Notebook, Bool) -> Void
    init(book: Notebook, selected: InkProfile?, profiles: [InkProfile], finish: @escaping (Notebook, Bool) -> Void) {
        var current = book
        current.profileID = selected?.id
        _draft = State(initialValue: current)
        self.profiles = profiles
        self.finish = finish
    }
    private var selected: InkProfile? { profiles.first { $0.id == draft.profileID } }
    var body: some View {
        NavigationStack {
            Form {
                Section(tr("Handschrift", "Handwriting")) {
                    if let selected {
                        if profiles.count > 1 {
                            Picker(tr("Profil", "Profile"), selection: $draft.profileID) {
                                ForEach(profiles) { Text($0.name).tag(Optional($0.id)) }
                            }
                        } else { Text(selected.name) }
                        SampleCard(profile: selected, style: draft.style)
                    }
                    Button(selected == nil ? tr("Einrichten", "Set up") : tr("Schriftprobe ergänzen", "Add handwriting sample")) {
                        finish(draft, true)
                    }
                }
                paper
                Section(tr("Tintenfarbe", "Ink color")) {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 65))]) {
                        ForEach(PageStyle.Ink.allCases, id: \.self) { ink in
                            Button { draft.style.ink = ink } label: {
                                VStack {
                                    Circle().fill(ink.color).frame(width: 38, height: 38)
                                        .overlay {
                                            if ink == draft.style.ink {
                                                Image(systemName: "checkmark").bold().foregroundStyle(.white)
                                            }
                                        }
                                    Text(ink.title).font(.footnote)
                                }.frame(maxWidth: .infinity)
                            }.buttonStyle(.plain)
                                .accessibilityAddTraits(draft.style.ink == ink ? .isSelected : [])
                        }
                    }
                }
                if draft.style.original {
                    level(tr("Schrift im Original", "Writing scale"), $draft.style.scale, 0.45...1, step: 0.05, percentage: true)
                } else {
                    level(tr("Schriftgröße", "Font size"), $draft.style.size, 10...32, unit: "pt")
                }
                Section {
                    DisclosureGroup(tr("Schrift anpassen", "Adjust handwriting")) { advanced }
                }
            }.navigationTitle(tr("Stil ändern", "Change style")).navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { CloseButton() }
                    ToolbarItem(placement: .confirmationAction) {
                        Button(tr("Fertig", "Done")) { finish(draft, false) }
                    }
                }
        }
    }

    private var paper: some View {
        Section(tr("Papier", "Paper")) {
            if draft.hasOriginal {
                Picker(tr("Layout", "Layout"), selection: $draft.style.original) {
                    Text(tr("Originalformat", "Original layout")).tag(true)
                    Text(tr("Neues Papier", "New paper")).tag(false)
                }.pickerStyle(.menu)
                if !draft.style.original {
                    Text(tr("Nur Text, ohne Grafiken. Prüfe Tabellen, Spalten und Formeln.",
                            "Text only, without graphics. Check tables, columns and formulas."))
                        .font(.footnote).foregroundStyle(Color.hwMuted)
                }
            }
            Picker(tr("Muster", "Pattern"), selection: $draft.style.paper) {
                Text(draft.style.original ? tr("Original", "Original") : tr("Blanko", "Blank")).tag(PageStyle.Paper.plain)
                Text(tr("Liniert", "Lined")).tag(PageStyle.Paper.lined)
                Text(tr("Kariert", "Grid")).tag(PageStyle.Paper.grid)
                Text(tr("Punkte", "Dots")).tag(PageStyle.Paper.dots)
            }
            if draft.style.paper == .grid || draft.style.paper == .lined {
                Toggle(tr("Größer auf den Linien schreiben", "Write larger on the lines"), isOn: $draft.style.followRuling)
            }
            if !draft.style.original {
                Picker(tr("Seitenformat", "Page size"), selection: $draft.style.letterPaper) {
                    Text("A4").tag(false)
                    Text(tr("US-Briefformat", "US Letter")).tag(true)
                }
                level(tr("Seitenrand", "Margins"), $draft.style.margin, 8...35, unit: "mm")
                Toggle(tr("Seitenzahlen", "Page numbers"), isOn: $draft.style.pageNumbers)
            }
        }
    }

    @ViewBuilder private var advanced: some View {
        Toggle(tr("Jeden Buchstaben variieren", "Vary each letter"), isOn: $draft.style.vary)
        if draft.style.vary && (draft.style.tracking > 0 || draft.style.tilt) {
            Text(tr("Variation pausiert. Setze den Zusatzabstand auf 0 und schalte die Neigung aus.",
                    "Variation paused. Set extra spacing to 0 and turn off tilt.")).font(.footnote)
        }
        Stepper(tr("Zusätzlicher Buchstabenabstand", "Extra letter spacing") + " · \(draft.style.tracking) %",
                value: $draft.style.tracking, in: 0...8)
        Toggle(tr("Natürliche Bewegung", "Natural movement"), isOn: $draft.style.movement)
            .onChange(of: draft.style.movement) { _, value in if value { draft.style.tilt = false } }
        Toggle(tr("Strichstärke ausgleichen", "Balance stroke weight"), isOn: $draft.style.flow)
        Toggle(tr("Jeden Buchstaben neigen", "Tilt each letter"), isOn: $draft.style.tilt)
            .onChange(of: draft.style.tilt) { _, value in if value { draft.style.movement = false } }
        level(tr("Natürliche Variation", "Natural variation"), $draft.style.naturalness, 0...1, step: 0.05, percentage: true)
        Button(tr("Varianten neu mischen", "Shuffle variants"), systemImage: "shuffle") {
            draft.style.seed = Int64.random(in: 1...Int64(Int32.max))
        }
    }

    private func level(_ title: String, _ value: Binding<CGFloat>, _ range: ClosedRange<CGFloat>,
                       step: CGFloat = 1, unit: String = "%", percentage: Bool = false) -> some View {
        let amount = Int((value.wrappedValue * (percentage ? 100 : 1)).rounded())
        return VStack(alignment: .leading) {
            Text(title + " · \(amount) " + unit)
            Slider(value: value, in: range, step: step) { Text(title) }.accessibilityValue("\(amount) " + unit)
        }
    }
}

private extension PageStyle.Ink {
    var title: String {
        switch self {
        case .black: return tr("Schwarz", "Black")
        case .blue: return tr("Blau", "Blue")
        case .green: return tr("Grün", "Green")
        case .red: return tr("Rot", "Red")
        }
    }
    var color: Color {
        switch self {
        case .black: return Color(rgb: 0x1b2426)
        case .blue: return Color(rgb: 0x204198)
        case .green: return Color(rgb: 0x116558)
        case .red: return Color(rgb: 0x8e2243)
        }
    }
}
