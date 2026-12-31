import UIKit

extension InkFormula {
    func draw(on cg: CGContext, paper: InkPaper, unit: CGFloat, at point: CGPoint) {
        cg.saveGState()
        cg.translateBy(x: point.x, y: point.y)
        cg.scaleBy(x: unit, y: unit)
        cg.setLineWidth(4.5)
        for rule in rules where !rule.isEmpty {
            cg.move(to: rule[0])
            for p in rule.dropFirst() { cg.addLine(to: p) }
            cg.strokePath()
        }
        for piece in pieces {
            paper.draw(piece.line, at: piece.position, unit: piece.scale, on: cg)
        }
        cg.restoreGState()
    }
}

private func inkColor(_ rgb: Int) -> UIColor {
    UIColor(red: CGFloat(rgb >> 16) / 255, green: CGFloat((rgb >> 8) & 255) / 255,
            blue: CGFloat(rgb & 255) / 255, alpha: 1)
}

struct InkPaper {
    let rect: CGRect
    let original: Bool
    let margin: CGFloat
    let size: CGFloat
    let pitch: CGFloat
    let step: CGFloat
    let firstRule: CGFloat
    let style: PageStyle
    let ink: UIColor

    init(style: PageStyle, originalSize: CGSize? = nil) {
        self.style = style
        let paper = style.letterPaper ? CGSize(width: 612, height: 792) : CGSize(width: 595.27, height: 841.89)
        rect = CGRect(origin: .zero, size: originalSize ?? paper)
        original = originalSize != nil
        margin = original ? 0 : min(35, max(8, style.margin)) * 72 / 25.4
        size = min(32, max(10, style.size))
        pitch = size * 1.65
        if original {
            step = (style.paper == .lined ? 7 : 5) * 72 / 25.4
            firstRule = rect.midY.truncatingRemainder(dividingBy: step)
        } else {
            step = style.paper == .lined ? pitch : pitch / 2
            firstRule = margin + size.truncatingRemainder(dividingBy: step)
        }
        switch style.ink {
        case .black: ink = inkColor(0x1b2426)
        case .blue: ink = inkColor(0x204198)
        case .green: ink = inkColor(0x116558)
        case .red: ink = inkColor(0x8e2243)
        }
    }

    var ruled: Bool { style.followRuling && (style.paper == .lined || style.paper == .grid) }
    var available: CGFloat { rect.width - 2 * margin }

    func begin(_ renderer: UIGraphicsPDFRendererContext, number: Int, keepBlank: Bool = false) {
        renderer.beginPage(withBounds: rect, pageInfo: [:])
        let cg = renderer.cgContext
        let stationery = style.paper != .plain && !keepBlank
        let background: UIColor = original ? (stationery ? inkColor(0xfcfdff) : .white) : inkColor(0xfffefa)
        cg.setFillColor(background.cgColor)
        cg.fill(rect)
        if stationery {
            let dots = style.paper == .dots
            let guide = original ? inkColor(dots ? 0x9cb7d4 : 0xbcd3ec) : inkColor(0xccdcdf)
            let firstX = original ? rect.midX.truncatingRemainder(dividingBy: step) : margin
            let right = rect.width - margin, bottom = rect.height - margin
            cg.setStrokeColor(guide.cgColor)
            cg.setFillColor(guide.cgColor)
            cg.setLineWidth(original ? (style.paper == .lined ? 0.55 : 0.38) : 0.48)
            for y in stride(from: firstRule, through: bottom, by: step) {
                if dots {
                    for x in stride(from: firstX, through: right, by: step) {
                        cg.fillEllipse(in: CGRect(x: x - 0.75, y: y - 0.75, width: 1.5, height: 1.5))
                    }
                } else {
                    cg.move(to: CGPoint(x: margin, y: y))
                    cg.addLine(to: CGPoint(x: right, y: y))
                }
            }
            if style.paper == .grid {
                for x in stride(from: firstX, through: right, by: step) {
                    cg.move(to: CGPoint(x: x, y: margin))
                    cg.addLine(to: CGPoint(x: x, y: bottom))
                }
            }
            cg.strokePath()
        }
        if !original && style.pageNumbers {
            let attributes: [NSAttributedString.Key: Any] = [.font: UIFont.systemFont(ofSize: 9),
                                                              .foregroundColor: ink]
            let text = String(number) as NSString
            let width = text.size(withAttributes: attributes).width
            text.draw(at: CGPoint(x: rect.width - margin - width, y: rect.height - margin * 0.5 - 5),
                      withAttributes: attributes)
        }
        cg.setStrokeColor(ink.cgColor)
        cg.setFillColor(ink.cgColor)
        cg.setLineCap(.round)
        cg.setLineJoin(.round)
    }

    func draw(_ line: InkLine, at point: CGPoint, unit: CGFloat, fit: CGFloat = 1, on cg: CGContext) {
        cg.saveGState()
        cg.translateBy(x: point.x, y: point.y)
        cg.scaleBy(x: unit * fit, y: unit)
        var x: CGFloat = 0
        for index in line.marks.indices {
            let mark = line.marks[index]
            if index != line.marks.startIndex {
                let gap = mark.gap - line.compression * mark.reserve
                if mark.mayJoin && !mark.word {
                    join(line.marks[index - 1], mark, edge: x, gap: gap, stretch: line.stretch, on: cg)
                }
                x += gap
            }
            cg.saveGState()
            cg.translateBy(x: x - mark.left * line.stretch, y: 0)
            cg.scaleBy(x: line.stretch, y: 1)
            if mark.strokes.isEmpty {
                // Keep untrained, unsupported characters legible. The caller
                // also receives their exact strings in WrittenPDF.missing.
                let text = mark.label as NSString
                let font = UIFont.systemFont(ofSize: 114, weight: .light)
                let attrs: [NSAttributedString.Key: Any] = [.font: font, .foregroundColor: ink]
                let width = max(1, text.size(withAttributes: attrs).width)
                cg.scaleBy(x: mark.width / width, y: 1)
                text.draw(at: CGPoint(x: 0, y: -font.ascender), withAttributes: attrs)
            } else {
                let nib = InkMetrics.finePenWidth(mark.pen)
                cg.setLineWidth(nib)
                for stroke in mark.strokes { drawStroke(stroke, nib: nib, on: cg) }
            }
            cg.restoreGState()
            x += mark.width * line.stretch
        }
        cg.restoreGState()
    }

    /// Connect only nearby lower terminals actually present in personal
    /// strokes. Never infer a connecting line from an estimated letter.
    private func join(_ a: InkMark, _ b: InkMark, edge: CGFloat, gap: CGFloat,
                      stretch: CGFloat, on cg: CGContext) {
        guard a.mayJoin, !"osvx".contains(a.label), !"xz".contains(b.label) else { return }
        func terminals(_ mark: InkMark) -> [PenPoint] {
            mark.strokes.flatMap { stroke -> [PenPoint] in
                guard let first = stroke.first, let last = stroke.last,
                      hypot(first.x - last.x, first.y - last.y) > 2 else { return [] }
                return [first, last].filter { (-24...2).contains($0.y) }
            }
        }
        guard let start = terminals(a).max(by: { $0.x < $1.x }),
              let end = terminals(b).min(by: { $0.x < $1.x }),
              start.x - a.left > a.width * 0.7, end.x - b.left < b.width * 0.38 else { return }
        let x1 = edge - (a.width + a.left - start.x) * stretch
        let x2 = edge + gap + (end.x - b.left) * stretch
        guard (0...20).contains(x2 - x1), abs(start.y - end.y) <= 14 else { return }
        cg.setLineWidth(InkMetrics.finePenWidth(min(a.pen, b.pen)))
        cg.move(to: CGPoint(x: x1, y: start.y))
        cg.addQuadCurve(to: CGPoint(x: x2, y: end.y),
                        control: CGPoint(x: (x1 + x2) / 2, y: (start.y + end.y) / 2 + 1.5))
        cg.strokePath()
    }

    /// The local pressure changes the radius, leaving ink opacity constant.
    private func drawStroke(_ stroke: [PenPoint], nib: CGFloat, on cg: CGContext) {
        guard let first = stroke.first else { return }
        if stroke.count == 1 {
            cg.fillEllipse(in: CGRect(x: first.x - nib / 2, y: first.y - nib / 2, width: nib, height: nib))
            return
        }
        if !style.flow {
            cg.move(to: CGPoint(x: first.x, y: first.y))
            for p in stroke.dropFirst() { cg.addLine(to: CGPoint(x: p.x, y: p.y)) }
            cg.strokePath()
            return
        }
        var opposite: [CGPoint] = []
        opposite.reserveCapacity(stroke.count)
        let last = stroke.count - 1
        var caps: [CGRect] = []
        for (i, b) in stroke.enumerated() {
            let a = stroke[max(0, i - 1)], c = stroke[min(last, i + 1)]
            let dx = c.x - a.x, dy = c.y - a.y
            let length = max(0.001, hypot(dx, dy))
            let cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            let legs = hypot(b.x - a.x, b.y - a.y) * hypot(c.x - b.x, c.y - b.y)
            let bend = abs(cross) / max(0.001, legs)
            let t = CGFloat(i) / CGFloat(last)
            var factor = min(1.1, max(0.9, b.pressure)) + 0.065 * bend
            factor += 0.045 * sin(7 * t) - 0.105 * exp(-min(t, 1 - t) * 12)
            let radius = nib * 0.5 * min(1.16, max(0.82, factor))
            let x = dy / length * radius, y = -dx / length * radius
            let left = CGPoint(x: b.x + x, y: b.y + y)
            if i == 0 { cg.move(to: left) } else { cg.addLine(to: left) }
            opposite.append(CGPoint(x: b.x - x, y: b.y - y))
            if i == 0 || i == last {
                caps.append(CGRect(x: b.x - radius, y: b.y - radius, width: radius * 2, height: radius * 2))
            }
        }
        for p in opposite.reversed() { cg.addLine(to: p) }
        cg.closePath()
        cg.fillPath()
        for rect in caps { cg.fillEllipse(in: rect) }
    }
}
