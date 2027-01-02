import SwiftUI
import PDFKit
import UniformTypeIdentifiers

extension Color {
    init(rgb: Int) {
        self.init(red: Double(rgb >> 16 & 255) / 255, green: Double(rgb >> 8 & 255) / 255,
                  blue: Double(rgb & 255) / 255)
    }
    private static func inkColor(light: Int, dark: Int) -> Color {
        Color(uiColor: UIColor { traits in
            let rgb = traits.userInterfaceStyle == .dark ? dark : light
            return UIColor(red: CGFloat(rgb >> 16 & 255) / 255, green: CGFloat(rgb >> 8 & 255) / 255,
                           blue: CGFloat(rgb & 255) / 255, alpha: 1)
        })
    }

    static let hwPaper = inkColor(light: 0xf5f7fc, dark: 0x101524)
    static let card = inkColor(light: 0xffffff, dark: 0x1b2337)
    static let hwInk = inkColor(light: 0x17213b, dark: 0xf1f4ff)
    static let hwMuted = inkColor(light: 0x505c75, dark: 0xb9c4dc)
    static let hwAccent = inkColor(light: 0x3649c5, dark: 0xb5c2ff)
    static let hwTeal = inkColor(light: 0x086b65, dark: 0x85e2d6)
    static let hwBlue = Color(rgb: 0x3649c5)
    static let hwGradient = LinearGradient(colors: [.hwBlue, Color(rgb: 0x25359c)],
                                           startPoint: .topLeading, endPoint: .bottomTrailing)
}

struct PrimaryButton: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.headline).multilineTextAlignment(.center)
            .foregroundStyle(.white).padding(.horizontal, 12).padding(.vertical, 11)
            .frame(maxWidth: .infinity, minHeight: 56)
            .background(Color.hwGradient, in: RoundedRectangle(cornerRadius: 18))
            .contentShape(RoundedRectangle(cornerRadius: 18))
            .opacity(enabled ? (configuration.isPressed ? 0.78 : 1) : 0.48)
    }
}

struct SecondaryButton: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.headline).multilineTextAlignment(.center)
            .foregroundStyle(Color.hwAccent).padding(.horizontal, 12).padding(.vertical, 10)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(Color.card, in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Color.hwAccent.opacity(0.28)))
            .contentShape(RoundedRectangle(cornerRadius: 18))
            .opacity(enabled ? (configuration.isPressed ? 0.65 : 1) : 0.48)
    }
}

/// Keep the entire label, including its padding, inside the pressable area.
struct PaperButton: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    @Environment(\.colorSchemeContrast) private var contrast
    var prominent = false
    var outlined = false

    func makeBody(configuration: Configuration) -> some View {
        let shape = RoundedRectangle(cornerRadius: prominent ? 24 : 20, style: .continuous)
        configuration.label
            .multilineTextAlignment(.leading)
            .foregroundStyle(prominent ? .white : Color.hwInk)
            .padding(prominent ? 20 : 16)
            .frame(maxWidth: .infinity, minHeight: prominent ? 176 : 56, alignment: .leading)
            .background {
                if prominent { shape.fill(Color.hwGradient) }
                else { shape.fill(Color.card) }
            }
            .overlay {
                if configuration.isPressed { shape.fill(Color.hwInk.opacity(0.12)) }
                shape.strokeBorder(outlined ? Color.hwAccent : Color.hwInk.opacity(contrast == .increased ? 0.65 : 0.08))
            }
            .contentShape(shape)
            .opacity(enabled ? 1 : 0.48)
    }
}

/// Shared labels for the PDF routes and handwriting sources. Give the text all
/// available space at larger sizes instead of shrinking it between two icons.
struct PaperLabel: View {
    let symbol: String
    let title: String
    let detail: String
    var tint = Color.hwAccent
    @Environment(\.dynamicTypeSize) private var type

    var body: some View {
        HStack(spacing: 12) {
            if type < .xxLarge {
                Image(systemName: symbol).font(.title3.weight(.semibold)).foregroundStyle(tint)
                    .frame(width: 44, height: 44)
                    .background(tint.opacity(0.10), in: RoundedRectangle(cornerRadius: 14))
                    .accessibilityHidden(true)
            }
            VStack(alignment: .leading, spacing: 5) {
                Text(title).font(.title3.bold())
                Text(detail).font(.subheadline).foregroundStyle(Color.hwMuted)
            }.fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
            if !type.isAccessibilitySize {
                Image(systemName: "chevron.forward").font(.footnote.weight(.semibold))
                    .foregroundStyle(Color.hwMuted).accessibilityHidden(true)
            }
        }
    }
}

struct Brand: View {
    var compact = false
    var body: some View {
        HStack(spacing: 10) {
            Image("Mark").resizable().frame(width: 40, height: 40)
                .clipShape(RoundedRectangle(cornerRadius: 13)).accessibilityHidden(true)
            if !compact { Text("Handwriting").font(.title3.bold()).tracking(-0.65) }
        }.accessibilityElement(children: .ignore).accessibilityLabel("Handwriting")
    }
}

struct Stationery: View {
    var monogram = false

    var body: some View {
        Canvas { canvas, size in
            let k = min(size.width / 340, size.height / 256)
            canvas.translateBy(x: size.width / 2, y: size.height / 2)
            canvas.scaleBy(x: k, y: k)
            canvas.translateBy(x: -170, y: -128)
            let page = Path(roundedRect: CGRect(x: 52, y: 39, width: 228, height: 169), cornerRadius: 18)
            for (angle, color) in [(10.0, 0x859cf9), (-1.0, 0xc7d7ff), (-7.0, 0xffffff)] {
                var c = canvas
                c.translateBy(x: 166, y: 128)
                c.rotate(by: .degrees(angle))
                c.translateBy(x: -166, y: -128)
                c.drawLayer { layer in
                    layer.addFilter(.shadow(color: Color(rgb: 0x2e377e).opacity(0.13), radius: 7, y: 5))
                    layer.fill(page, with: .color(Color(rgb: color)))
                }
                if color == 0xffffff {
                    for i in 0...6 {
                        let y = CGFloat(70 + 19 * i)
                        c.stroke(Path { $0.move(to: CGPoint(x: 65, y: y))
                            $0.addLine(to: CGPoint(x: 266, y: y)) }, with: .color(Color(rgb: 0xdce6fa)))
                    }
                    let greeting = Text(monogram ? "Aa" : tr("Hallo!", "Hello!"))
                        .font(.custom("Caveat-Regular", fixedSize: monogram ? 96 : 68))
                        .foregroundColor(Color(rgb: 0x344ec4))
                    c.draw(greeting, at: CGPoint(x: monogram ? 101 : 79, y: 116), anchor: .leading)
                    c.stroke(Path { $0.move(to: CGPoint(x: 87, y: 165))
                        $0.addQuadCurve(to: CGPoint(x: 208, y: 163), control: CGPoint(x: 150, y: 150)) },
                             with: .color(Color(rgb: 0x344ec4)), style: StrokeStyle(lineWidth: 3.5, lineCap: .round))
                }
            }
            var pen = canvas
            pen.translateBy(x: 215, y: 196)
            pen.rotate(by: .degrees(34))
            for (w, y, color) in [(11, -28, 0xc8cee2), (3, -8, 0x252846)] {
                pen.fill(Path { $0.move(to: CGPoint(x: -w, y: y))
                    $0.addLine(to: CGPoint(x: 0, y: 1))
                    $0.addLine(to: CGPoint(x: w, y: y))
                    $0.closeSubpath() }, with: .color(Color(rgb: color)))
            }
            let barrel = Path(roundedRect: CGRect(x: -11, y: -190, width: 22, height: 165), cornerRadius: 9)
            let tones = [0x2e43aa, 0x819fff, 0x4a61e9, 0x2c3c9f].map { Color(rgb: $0) }
            pen.drawLayer { layer in
                layer.addFilter(.shadow(color: .black.opacity(0.22), radius: 5, x: 2, y: 3))
                layer.fill(barrel, with: .linearGradient(Gradient(colors: tones),
                                                        startPoint: CGPoint(x: -11, y: 0), endPoint: CGPoint(x: 11, y: 0)))
            }
            for band in [CGRect(x: -11, y: -155, width: 22, height: 4), CGRect(x: 2, y: -178, width: 4, height: 53)] {
                pen.fill(Path(roundedRect: band, cornerRadius: 2), with: .color(Color(rgb: 0xc9d3ff)))
            }
            for (x, y, r) in [(44, 33, 16), (24, 59, 7), (299, 202, 12)] {
                var star = Path()
                star.move(to: CGPoint(x: x, y: y - r))
                star.addQuadCurve(to: CGPoint(x: x + r, y: y), control: CGPoint(x: x + 2, y: y - 2))
                star.addQuadCurve(to: CGPoint(x: x, y: y + r), control: CGPoint(x: x + 2, y: y + 2))
                star.addQuadCurve(to: CGPoint(x: x - r, y: y), control: CGPoint(x: x - 2, y: y + 2))
                star.addQuadCurve(to: CGPoint(x: x, y: y - r), control: CGPoint(x: x - 2, y: y - 2))
                canvas.fill(star, with: .color(Color(rgb: 0x738aff)))
            }
        }.accessibilityHidden(true)
    }
}

struct PDFPreview: UIViewRepresentable {
    let data: Data
    var interactive = true
    final class Coordinator { var data: Data? }
    func makeCoordinator() -> Coordinator { Coordinator() }
    func makeUIView(context: Context) -> PDFView {
        let view = PDFView()
        view.backgroundColor = .clear
        view.displayMode = interactive ? .singlePageContinuous : .singlePage
        view.displayDirection = .vertical
        view.isUserInteractionEnabled = interactive
        view.displaysPageBreaks = interactive
        view.autoScales = true
        return view
    }
    func updateUIView(_ view: PDFView, context: Context) {
        guard context.coordinator.data != data else { return }
        context.coordinator.data = data
        let previous = view.currentPage.flatMap { view.document?.index(for: $0) } ?? 0
        view.document = PDFDocument(data: data)
        view.autoScales = true
        if let document = view.document, previous > 0, previous < document.pageCount,
           let page = document.page(at: previous) { view.go(to: page) }
    }
}

struct PDFFile: FileDocument {
    static var readableContentTypes: [UTType] { [.pdf] }
    let bytes: Data
    private let access: StudioAccess
    init(_ data: Data, access: StudioAccess) {
        bytes = data
        self.access = access
    }
    init(configuration: ReadConfiguration) throws {
        // Export only. Import goes through the verified studio and its scoped file reader.
        throw CocoaError(.fileReadUnsupportedScheme)
    }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        try access.check()
        return FileWrapper(regularFileWithContents: bytes)
    }
}

struct SampleCard: View {
    @EnvironmentObject private var studio: Studio
    let profile: InkProfile
    var style = PageStyle()
    var height: CGFloat = 86
    private struct Key: Equatable { let id: UUID; let revision: Date; let style: PageStyle }
    @State private var bytes: Data?
    var body: some View {
        Group {
            if let bytes { PDFPreview(data: bytes, interactive: false) }
            else { Text(profile.name).foregroundStyle(.black) }
        }.frame(maxWidth: .infinity).frame(height: height)
            .background(.white, in: RoundedRectangle(cornerRadius: 16))
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .accessibilityElement(children: .ignore).accessibilityLabel(profile.name)
            .task(id: Key(id: profile.id, revision: profile.updated, style: style)) {
                let profile = profile, style = style
                do { try await Task.sleep(for: .milliseconds(120)) } catch { return }
                let access = studio.access
                let result = await Task.detached { try? WritingEngine.sample(access: access, profile: profile, style: style) }.value
                if access.valid && !Task.isCancelled { bytes = result }
            }
    }
}

struct CloseButton: View {
    @Environment(\.dismiss) private var dismiss
    var body: some View { Button(tr("Schließen", "Close")) { dismiss() } }
}

extension View {
    func problem(_ message: Binding<String?>) -> some View {
        alert(tr("Hinweis", "Notice"), isPresented: Binding(get: { message.wrappedValue != nil },
              set: { if !$0 { message.wrappedValue = nil } })) {
            Button("OK") { message.wrappedValue = nil }
        } message: { Text(message.wrappedValue ?? "") }
    }
}
