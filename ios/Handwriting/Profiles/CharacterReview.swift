import SwiftUI

struct GlyphTile: View {
    let glyph: InkGlyph

    var body: some View {
        Canvas { context, size in
            let scale = min((size.width - 12) / max(30, glyph.width), (size.height - 12) / max(80, glyph.height))
            context.translateBy(x: (size.width - glyph.width * scale) / 2, y: (size.height - glyph.height * scale) / 2)
            context.scaleBy(x: scale, y: scale)
            drawSample(&context, paths: glyph.strokes, width: InkMetrics.finePenWidth(glyph.pen))
        }
        .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))
        .accessibilityHidden(true)
    }
}

private func drawSample(_ context: inout GraphicsContext, paths: [[PenPoint]], width: CGFloat) {
    for points in paths {
        guard let first = points.first else { continue }
        if points.count == 1 {
            context.fill(Path(ellipseIn: CGRect(x: first.x - width / 2, y: first.y - width / 2,
                                              width: width, height: width)), with: .color(.primary))
        } else {
            var path = Path()
            path.move(to: CGPoint(x: first.x, y: first.y))
            for p in points.dropFirst() { path.addLine(to: CGPoint(x: p.x, y: p.y)) }
            context.stroke(path, with: .color(.primary), style: StrokeStyle(lineWidth: width, lineCap: .round, lineJoin: .round))
        }
    }
}

struct SampleReview: View {
    @Binding var samples: [InkSample]
    let accept: ([InkSample]) -> Void
    @State private var uncertainOnly = false

    private var valid: Bool {
        samples.contains(where: \.included) && samples.allSatisfy {
            !$0.included || ($0.label.count == 1 && ProfileAlphabet.valid($0.label))
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 15) {
                Text(tr("Prüfe die Zuordnung. Tippe auf die Schrift, um ein Beispiel abzuwählen, oder ändere das Zeichen darunter.",
                        "Check each match. Tap a sample to exclude it or edit the character below it."))
                if samples.contains(where: \.uncertain) {
                    Toggle(tr("Nur unsichere Zeichen", "Only uncertain samples"), isOn: $uncertainOnly)
                    Text(tr("Unsichere Beispiele sind zunächst abgewählt.", "Uncertain samples start unselected."))
                        .font(.subheadline).foregroundStyle(Color.hwMuted)
                }
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 80), spacing: 12)], spacing: 16) {
                    ForEach($samples) { $sample in
                        if !uncertainOnly || sample.uncertain {
                            VStack {
                                Button { sample.included.toggle() } label: {
                                    GlyphTile(glyph: sample.glyph).frame(height: 76)
                                        .overlay(alignment: .topTrailing) {
                                            Image(systemName: sample.included ? "checkmark.circle.fill" : "circle")
                                                .foregroundStyle(sample.included ? Color.hwAccent : Color.hwMuted).padding(5)
                                        }
                                }
                                .buttonStyle(.plain)
                                .accessibilityLabel(tr("Beispiel ", "Sample ") + sample.label)
                                .accessibilityAddTraits(sample.included ? .isSelected : [])
                                TextField(tr("Zeichen", "Character"), text: $sample.label)
                                    .textFieldStyle(.roundedBorder)
                                    .multilineTextAlignment(.center)
                                    .textInputAutocapitalization(.never).autocorrectionDisabled()
                                    .foregroundStyle(sample.label.count == 1 && ProfileAlphabet.valid(sample.label) ?
                                                     Color.primary : Color.red)
                                    .onChange(of: sample.label) { _, value in sample.included = !value.isEmpty }
                            }
                        }
                    }
                }
            }.padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom) {
            Button(tr("Übernehmen", "Add to profile") + " · \(samples.filter(\.included).count)") {
                let accepted = samples.filter(\.included).map { sample -> InkSample in
                    guard sample.label != sample.originalLabel,
                          let fitted = ProfileGeometry.normalize(sample.glyph.strokes, for: sample.label) else { return sample }
                    return InkSample(sample.label, glyph: fitted)
                }
                accept(accepted)
            }.buttonStyle(PrimaryButton()).disabled(!valid).padding().background(.bar)
        }
        .navigationTitle(tr("Zeichen prüfen", "Review samples")).navigationBarTitleDisplayMode(.inline)
    }
}

struct FormLibrary: View {
    @Binding var profile: InkProfile
    let changed: () -> Void
    @State private var search = ""
    @State private var pending: (String, Int)?

    private var keys: [String] {
        profile.forms.keys.filter { search.isEmpty || $0.contains(search) }.sorted()
    }

    var body: some View {
        List {
            ForEach(keys, id: \.self) { key in
                let variants = profile.forms[key] ?? []
                Section(key) {
                    ForEach(variants.indices, id: \.self) { index in
                        HStack(spacing: 12) {
                            GlyphTile(glyph: variants[index]).frame(width: key.count > 1 ? 108 : 64, height: 56)
                            Text(variants[index].estimated ? tr("Geschätzt", "Estimated") :
                                 tr("Variante \(index + 1)", "Variant \(index + 1)"))
                            Spacer()
                            Button(role: .destructive) { pending = (key, index) } label: {
                                Image(systemName: "trash").frame(width: 44, height: 44)
                            }
                            .buttonStyle(.borderless)
                            .accessibilityLabel(tr("Beispiel löschen", "Delete sample"))
                            .disabled(profile.forms.count == 1 && variants.count == 1)
                        }
                    }
                }.textCase(nil)
            }
        }
        .searchable(text: $search, prompt: tr("Zeichen oder Wort", "Character or word"))
        .textInputAutocapitalization(.never)
        .navigationTitle(tr("Zeichen prüfen", "Review samples")).navigationBarTitleDisplayMode(.inline)
        .confirmationDialog(tr("Dieses Beispiel löschen?", "Delete this sample?"),
                            isPresented: Binding(get: { pending != nil }, set: { if !$0 { pending = nil } }),
                            titleVisibility: .visible, presenting: pending) { item in
            Button(tr("Löschen", "Delete"), role: .destructive) {
                guard var group = profile.forms[item.0], group.indices.contains(item.1) else { return }
                group.remove(at: item.1)
                profile.forms[item.0] = group.isEmpty ? nil : group
                changed()
            }
        }
    }
}

struct ProfilePad: View {
    let suggestions: [Character]
    let add: (InkSample) -> Bool
    let done: () -> Void
    @State private var label = ""
    @State private var paths = [[PenPoint]]()
    @State private var drawing = [PenPoint]()
    @State private var count = 0
    @FocusState private var editing: Bool

    private var valid: Bool {
        guard ProfileAlphabet.valid(label), !paths.isEmpty else { return false }
        return (label.count == 1 && ".·".contains(label)) || paths.contains { path in
            guard let start = path.first else { return false }
            return path.contains { hypot($0.x - start.x, $0.y - start.y) > 5 }
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text(tr("Welches Zeichen oder Wort schreibst du?", "Which character or word are you writing?"))
                TextField(tr("Zeichen oder Wort", "Character or word"), text: $label)
                    .focused($editing)
                    .font(.title2).textInputAutocapitalization(.never)
                    .textFieldStyle(.roundedBorder).autocorrectionDisabled()
                    .onChange(of: label) { _, value in label = String(value.prefix(24)) }
                if !suggestions.isEmpty {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack {
                            ForEach(suggestions, id: \.self) { ch in
                                Button(String(ch)) { label = String(ch); editing = false }
                                    .font(.title3).frame(width: 44, height: 44)
                                    .background(Color.hwAccent.opacity(label == String(ch) ? 0.18 : 0.05), in: Circle())
                            }
                        }
                    }
                }
                if !label.isEmpty && !ProfileAlphabet.valid(label) {
                    Text(tr("Gib ein einzelnes Zeichen oder ein Wort mit bis zu 24 Buchstaben ein.",
                            "Enter one character or a word of up to 24 letters.")).font(.subheadline)
                }
                Canvas { context, size in
                    for y in [size.height * 0.35, size.height * 0.73] {
                        var guide = Path()
                        guide.move(to: CGPoint(x: 0, y: y))
                        guide.addLine(to: CGPoint(x: size.width, y: y))
                        context.stroke(guide, with: .color(Color.hwAccent.opacity(0.30)), lineWidth: 1)
                    }
                    drawSample(&context, paths: paths + [drawing], width: 3)
                }.frame(height: 210)
                    .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                    .contentShape(Rectangle())
                    .accessibilityLabel(tr("Schreibfläche", "Writing area"))
                    .highPriorityGesture(DragGesture(minimumDistance: 0)
                        .onChanged { gesture in
                            editing = false
                            let p = PenPoint(x: gesture.location.x, y: gesture.location.y)
                            if let previous = drawing.last, hypot(p.x - previous.x, p.y - previous.y) < 1 { return }
                            if drawing.count < 1500 { drawing.append(p) }
                        }
                        .onEnded { _ in
                            if !drawing.isEmpty && paths.count < 64 { paths.append(drawing) }
                            drawing = []
                        })
                HStack {
                    Button { _ = paths.popLast() } label: {
                        Label(tr("Zurück", "Undo"), systemImage: "arrow.uturn.backward")
                    }
                    Spacer()
                    Button(tr("Neu schreiben", "Clear")) { paths = [] }
                }.disabled(paths.isEmpty).frame(minHeight: 44)
                Button(tr("Beispiel übernehmen", "Add sample")) {
                    if let glyph = ProfileGeometry.normalize(paths, for: label), add(InkSample(label, glyph: glyph)) {
                        paths = []
                        count += 1
                        label = suggestions.first(where: { String($0) != label }).map(String.init) ?? ""
                    }
                }.buttonStyle(PrimaryButton()).disabled(!valid)
                if count > 0 {
                    Button(tr("Fertig", "Done") + " · \(count)", action: done).buttonStyle(SecondaryButton())
                }
            }.padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .navigationTitle(tr("Direkt schreiben", "Write here"))
        .navigationBarTitleDisplayMode(.inline)
        .onAppear { if label.isEmpty { label = suggestions.first.map(String.init) ?? "" } }
    }
}
