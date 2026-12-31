import SwiftUI

struct NoteReview: View {
    let strips: [NoteStrip]
    let add: ([InkSample]) -> Bool
    let done: () -> Void
    @State private var index = 0
    @State private var saved = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 15) {
                if strips.indices.contains(index) {
                    let strip = strips[index]
                    HStack {
                        Text(tr("Seite \(strip.page)", "Page \(strip.page)")).bold()
                        Spacer()
                        Text("\(index + 1) / \(strips.count)").foregroundStyle(Color.hwMuted)
                    }
                    ProgressView(value: Double(index + 1), total: Double(strips.count))
                    NoteSelection(strip: strip) { examples in
                        guard add(examples) else { return }
                        saved += 1
                        if index + 1 < strips.count { index += 1 } else { done() }
                    }.id(strip.id)
                    HStack {
                        Button(tr("Vorherige", "Previous")) { index -= 1 }.disabled(index == 0)
                        Spacer()
                        Button(tr("Überspringen", "Skip")) { index += 1 }.disabled(index + 1 == strips.count)
                    }.frame(minHeight: 44)
                }
            }.padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .navigationTitle(tr("Notizen prüfen", "Review notes"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button(tr("Fertig", "Done") + (saved > 0 ? " · \(saved)" : ""), action: done)
            }
        }
    }
}

private struct NoteSelection: View {
    let strip: NoteStrip
    let add: ([InkSample]) -> Void
    @State private var selection: NoteStrip.Selection
    @State private var confirmed = false
    @State private var analyzing = false
    @State private var examples = [InkSample]()
    @State private var vertical = false

    init(strip: NoteStrip, add: @escaping ([InkSample]) -> Void) {
        self.strip = strip
        self.add = add
        _selection = State(initialValue: NoteStrip.Selection(label: strip.suggestion))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            if let image = strip.raster.image {
                Image(decorative: image, scale: 1)
                    .resizable().scaledToFit()
                    .overlay { region }
                    .frame(maxWidth: .infinity, maxHeight: 160)
                    .padding(.vertical, 8)
                    .background(.white, in: RoundedRectangle(cornerRadius: 10))
                    .accessibilityLabel(tr("Ausschnitt der Notiz", "Selection from your note"))
            }
            crop
            TextField(tr("Was steht im Ausschnitt?", "Text in selection"), text: $selection.label, axis: .vertical)
                .textInputAutocapitalization(.never).autocorrectionDisabled().textFieldStyle(.roundedBorder)
                .onChange(of: selection.label) { _, value in selection.label = String(value.prefix(128)) }
            if analyzing {
                ProgressView().frame(maxWidth: .infinity)
            } else if examples.isEmpty {
                Text(tr("Grenze ein Wort oder Zeichen ein und gib den Text ein. Trenne Wörter mit Leerzeichen.",
                        "Select a word or character and type its text. Separate words with spaces."))
                    .font(.subheadline).foregroundStyle(Color.hwMuted)
            } else {
                Text(tr("Prüfe die Schrift. Tippe auf die Beispiele, die du übernehmen möchtest.",
                        "Review your handwriting. Tap the examples you want to add."))
                    .font(.subheadline).foregroundStyle(Color.hwMuted)
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 92))], spacing: 12) {
                    ForEach($examples) { $example in
                        Button {
                            example.included.toggle()
                            confirmed = false
                        } label: {
                            VStack {
                                GlyphTile(glyph: example.glyph).frame(height: 65)
                                HStack {
                                    Image(systemName: example.included ? "checkmark.circle.fill" : "circle")
                                        .foregroundStyle(Color.hwAccent)
                                    Text(example.label).lineLimit(1).minimumScaleFactor(0.65)
                                }
                            }.padding(5)
                        }.buttonStyle(.plain)
                        .accessibilityAddTraits(example.included ? .isSelected : [])
                    }
                }
                Toggle(tr("Text und Ausschnitt stimmen", "Text and selection match"), isOn: $confirmed)
                Button(tr("Auswahl übernehmen", "Add selection")) { add(examples.filter(\.included)) }
                    .buttonStyle(PrimaryButton()).disabled(!confirmed || !examples.contains(where: \.included))
            }
        }
        .onChange(of: selection) { _, _ in confirmed = false; examples = [] }
        .task(id: selection) {
            let input = selection, source = strip
            analyzing = true
            do {
                try await Task.sleep(nanoseconds: 180_000_000)
                let work = Task.detached(priority: .userInitiated) { source.samples(for: input) }
                let results = await withTaskCancellationHandler(operation: { await work.value }, onCancel: { work.cancel() })
                if !Task.isCancelled {
                    examples = results
                    analyzing = false
                }
            } catch { /* A later edit superseded the previous crop. */ }
        }
    }

    private var region: some View {
        GeometryReader { proxy in
            let w = proxy.size.width, h = proxy.size.height
            let box = CGRect(x: w * selection.left, y: h * selection.top,
                             width: w * (selection.right - selection.left), height: h * (selection.bottom - selection.top))
            Path { p in
                p.addRect(CGRect(origin: .zero, size: proxy.size))
                p.addRect(box)
            }.fill(.black.opacity(0.24), style: FillStyle(eoFill: true))
            Path(box).stroke(Color.hwAccent, lineWidth: 2)
        }
    }

    private var crop: some View {
        VStack(spacing: 0) {
            slider(tr("Links", "Left"), $selection.left, 0...max(0.001, selection.right - 0.02))
            slider(tr("Rechts", "Right"), $selection.right, min(0.999, selection.left + 0.02)...1)
            DisclosureGroup(tr("Höhe anpassen", "Adjust height"), isExpanded: $vertical) {
                slider(tr("Oben", "Top"), $selection.top, 0...max(0.001, selection.bottom - 0.02))
                slider(tr("Unten", "Bottom"), $selection.bottom, min(0.999, selection.top + 0.02)...1)
            }.padding(.vertical, 5)
        }
    }

    private func slider(_ label: String, _ value: Binding<Double>, _ bounds: ClosedRange<Double>) -> some View {
        HStack {
            Text(label).font(.subheadline).frame(minWidth: 58, alignment: .leading)
            Slider(value: value, in: bounds).accessibilityLabel(label)
        }.frame(minHeight: 42)
    }
}
