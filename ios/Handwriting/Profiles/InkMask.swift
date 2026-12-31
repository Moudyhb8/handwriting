import Foundation

struct InkSample: Identifiable, Sendable {
    let id = UUID()
    let originalLabel: String
    var label: String
    let glyph: InkGlyph
    let uncertain: Bool
    var included: Bool

    init(_ label: String, glyph: InkGlyph, uncertain: Bool = false) {
        self.originalLabel = label
        self.label = label
        self.glyph = glyph
        self.uncertain = uncertain
        self.included = !uncertain
    }
}

// One byte per pixel, with paper = 0 and ink = 1. Bitmap data never enters the saved profile.
struct InkMask: Sendable {
    let width: Int
    let height: Int
    var pixels: [UInt8]

    init(width: Int, height: Int, pixels: [UInt8]) {
        self.width = width
        self.height = height
        self.pixels = pixels
    }

    func sample(_ label: String, template: Bool) -> InkSample? {
        guard let ch = label.first, ProfileAlphabet.valid(label),
              (3...1600).contains(width), (3...560).contains(height), pixels.count == width * height
        else { return nil }

        // Add a one-pixel white border so tracing can safely inspect all eight neighbours.
        let stride = width + 2
        let offsets = [-stride, 1-stride, 1, 1+stride, stride, stride-1, -1, -1-stride]
        var work = [UInt8](repeating: 0, count: stride * (height + 2))
        for y in 0..<height {
            let from = y * width, to = (y + 1) * stride + 1
            work[to..<(to + width)] = pixels[from..<(from + width)]
        }
        var area = 0, parts = 0, largest = 0
        var left = width, right = 0, top = height, bottom = 0
        var island = [Int]()
        let maxArea = width * height / 2
        for start in work.indices where work[start] == 1 {
            island.removeAll(keepingCapacity: true)
            work[start] = 2
            island.append(start)
            var cursor = 0
            while cursor < island.count {
                let i = island[cursor]
                for offset in offsets where work[i + offset] == 1 {
                    work[i + offset] = 2
                    island.append(i + offset)
                }
                cursor += 1
            }
            if island.count < 5 {
                for i in island { work[i] = 0 }
                continue
            }
            area += island.count
            parts += 1
            guard area <= maxArea, parts <= max(10, label.count * 5) else { return nil }
            largest = max(largest, island.count)
            for i in island {
                left = min(left, i % stride)
                right = max(right, i % stride)
                top = min(top, i / stride)
                bottom = max(bottom, i / stride)
            }
        }
        guard area >= 10 else { return nil }
        let edge = min(left, top, width + 1 - right, height + 1 - bottom) <= (template ? 4 : 1)
        let fragmented = parts > 1 && largest * 100 < area * 65 && !"ÄÖÜäöü:;!?%=+itfj÷±≤≥≠≈„“”\"".contains(ch)
        let small = (ch.isLetter || ch.isNumber) && (bottom - top < height / 10 || right - left > (bottom - top) * 3)
        let uncertain = edge || (template && (parts > 5 || area * 100 > width * height * 38 ||
            (right - left) * 10 > width * 9 || fragmented || small))
        let paths = Self.trace(&work, offsets: offsets, stride: stride)
        guard !paths.isEmpty, paths.count <= max(20, label.count * 10),
              let glyph = ProfileGeometry.normalize(paths, for: label)
        else { return nil }
        return InkSample(label, glyph: glyph, uncertain: uncertain)
    }

    // Zhang–Suen thinning preserves loops and junctions. Keep isolated dots even when their
    // neighbours disappear in the same pass (e.g. a two-by-two dot would otherwise vanish).
    private static func trace(_ ink: inout [UInt8], offsets: [Int], stride: Int) -> [[PenPoint]] {
        var active = ink.indices.filter { ink[$0] != 0 }
        for _ in 0..<64 {
            let before = active.count
            for pass in 0...1 {
                var remove = [Int]()
                for i in active {
                    let n = ink[i + offsets[0]], e = ink[i + offsets[2]]
                    let s = ink[i + offsets[4]], w = ink[i + offsets[6]]
                    if n & e & s & w != 0 { continue }
                    if pass == 0 {
                        if e & s & (n | w) != 0 { continue }
                    } else if n & w & (e | s) != 0 { continue }
                    var previous = ink[i + offsets[7]]
                    var count = 0, starts = 0
                    for offset in offsets {
                        let value = ink[i + offset]
                        if value != 0 {
                            count += 1
                            if previous == 0 { starts += 1 }
                        }
                        previous = value
                    }
                    if starts == 1 && (2...6).contains(count) { remove.append(i) }
                }
                for i in remove where offsets.contains(where: { ink[i + $0] != 0 }) { ink[i] = 0 }
                active.removeAll { ink[$0] == 0 }
            }
            if active.count == before { break }
        }
        guard active.count < 16_000 else { return [] }
        // Diagonal shortcuts across right-angle corners create false branches.
        var links = [UInt8](repeating: 0, count: ink.count)
        for i in active {
            for j in 0..<8 where ink[i + offsets[j]] != 0 {
                if j % 2 == 1 && (ink[i + offsets[j - 1]] != 0 || ink[i + offsets[(j + 1) % 8]] != 0) { continue }
                links[i] |= 1 << j
            }
        }
        func point(_ i: Int) -> PenPoint { PenPoint(x: CGFloat(i % stride), y: CGFloat(i / stride)) }
        var paths = active.filter { links[$0] == 0 }.map { [point($0)] }
        // Start with open paths, then consume cycles without dropping their closing edge.
        let starts = active.filter { links[$0].nonzeroBitCount != 2 } + active
        for start in starts {
            while links[start] != 0 {
                var i = start
                var path = [point(i)]
                repeat {
                    let j = links[i].trailingZeroBitCount
                    links[i] &= ~(1 << j)
                    i += offsets[j]
                    links[i] &= ~(1 << ((j + 4) % 8))
                    path.append(point(i))
                } while links[i].nonzeroBitCount == 1 && i != start
                paths.append(smooth(path))
            }
        }
        return paths
    }

    private static func smooth(_ path: [PenPoint]) -> [PenPoint] {
        guard path.count > 4 else { return path }
        var result = [path[0]]
        for i in stride(from: 1, to: path.count - 1, by: 2) {
            let a = path[i - 1], b = path[i], c = path[i + 1]
            result.append(PenPoint(x: (a.x + 2 * b.x + c.x) / 4, y: (a.y + 2 * b.y + c.y) / 4))
        }
        result.append(path[path.count - 1])
        return result
    }
}

enum ProfileGeometry {
    static func normalize(_ paths: [[PenPoint]], for label: String) -> InkGlyph? {
        let points = paths.flatMap { $0 }
        guard ProfileAlphabet.valid(label), let ch = label.first,
              let left = points.map(\.x).min(), let right = points.map(\.x).max(),
              let top = points.map(\.y).min(), let bottom = points.map(\.y).max()
        else { return nil }
        let w = max(right - left, 1), h = max(bottom - top, 1)
        var height: CGFloat, width: CGFloat, baseline: CGFloat
        var bodyTop = top, dotBand: CGFloat = 0
        if label.count > 1 {
            let base: CGFloat = label.contains(where: { $0.isUppercase || "bdfhijkltäöüß".contains($0) }) ? 100 : 74
            let full = base + (label.contains(where: { "gjpqy".contains($0) }) ? 30 : 0)
            let scale = min(full / h, CGFloat(label.count * 90 + 32) / w)
            width = w * scale
            height = h * scale
            baseline = height * base / full
        } else {
            let metrics = InkMetrics(ch)
            height = metrics.height
            baseline = metrics.baseline
            if "äöüÄÖÜij".contains(ch),
               let body = paths.max(by: { extent($0) < extent($1) }),
               let y = body.map(\.y).min(), y > top + 0.06 * h, y < top + 0.60 * h {
                bodyTop = y
                dotBand = "ÄÖÜ".contains(ch) ? 24 : (ch == "i" || ch == "j" ? 26 : 29)
            }
            let scale = (height - dotBand) / max(bottom - bodyTop, 1)
            width = min(125, InkMetrics.opticalWidth(ch, w * scale))
            if "-–—=".contains(ch) {
                width = ch == "—" ? 85 : 55
                height = min(ch == "=" ? 38 : 10, h / w * width)
                baseline = 38 + height / 2
            } else if ".·".contains(ch) {
                width = 8
                height = 8
                baseline = ch == "·" ? 42 : 8
            } else if ch == "+" || ch == "×" || ch == "÷" {
                width = 56
                height = min(58, max(32, h / w * width))
                baseline = 38 + height / 2
            }
        }
        let fitted = paths.map { path in
            path.map { point -> PenPoint in
                let y: CGFloat
                if point.y < bodyTop {
                    // Anchor the dots to the body rather than shrinking the entire letter.
                    y = min(dotBand * 0.54, (point.y - top) * (height - dotBand) / max(bottom - bodyTop, 1))
                } else {
                    y = dotBand + (point.y - bodyTop) / max(bottom - bodyTop, 1) * (height - dotBand)
                }
                let x = right == left ? width / 2 : (point.x - left) / w * width
                return PenPoint(x: x, y: y, pressure: point.pressure)
            }
        }
        return InkGlyph(strokes: fitted, width: width, height: height, baseline: baseline)
    }

    private static func extent(_ path: [PenPoint]) -> CGFloat {
        (path.map(\.y).max() ?? 0) - (path.map(\.y).min() ?? 0)
    }
}
