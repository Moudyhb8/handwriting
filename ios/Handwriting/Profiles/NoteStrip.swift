import Foundation

struct ProfileRaster: Sendable {
    let width: Int
    let height: Int
    let pixels: [UInt8]

    func grey(_ x: Int, _ y: Int) -> UInt8 {
        guard x >= 0, x < width, y >= 0, y < height else { return 255 }
        return pixels[y * width + x]
    }
}

struct NoteStrip: Identifiable, Sendable {
    let id = UUID()
    let page: Int
    let suggestion: String
    let raster: ProfileRaster

    struct Selection: Equatable, Sendable {
        var label: String
        var left = 0.0
        var right = 1.0
        var top = 0.0
        var bottom = 1.0
    }

    // Only propose individual letters when a white column separates the corresponding ink.
    // Connected writing remains available as a word. Cropping enables manual single letters.
    func samples(for selection: Selection) -> [InkSample] {
        let x0 = max(0, Int(selection.left * Double(raster.width)))
        let x1 = min(raster.width, Int(selection.right * Double(raster.width)))
        let y0 = max(0, Int(selection.top * Double(raster.height)))
        let y1 = min(raster.height, Int(selection.bottom * Double(raster.height)))
        let words = selection.label.split(whereSeparator: \.isWhitespace).map(String.init)
        guard !words.isEmpty, words.count <= 16, words.allSatisfy(ProfileAlphabet.valid),
              x1 - x0 >= 4, y1 - y0 >= 4 else { return [] }
        var histogram = [Int](repeating: 0, count: raster.width)
        for y in y0..<y1 {
            for x in x0..<x1 where raster.pixels[y * raster.width + x] < 155 {
                histogram[x] += 1
            }
        }
        var spaces = [Range<Int>]()
        var last: Int?
        for x in x0..<x1 where histogram[x] != 0 {
            if let last, x - last > 1 { spaces.append((last + 1)..<x) }
            last = x
        }
        guard spaces.count >= words.count - 1 else { return [] }
        let cuts = spaces.sorted { $0.count > $1.count }.prefix(words.count - 1).map { $0.lowerBound + $0.count / 2 }
        let bounds = [x0] + cuts.sorted() + [x1]
        func sample(_ range: Range<Int>, _ text: String) -> InkSample? {
            var bits = [UInt8]()
            bits.reserveCapacity(range.count * (y1 - y0))
            for y in y0..<y1 {
                for x in range { bits.append(raster.pixels[y * raster.width + x] < 155 ? 1 : 0) }
            }
            return InkMask(width: range.count, height: y1 - y0, pixels: bits).sample(text, template: false)
        }
        var results = [InkSample]()
        for (i, word) in words.enumerated() {
            if Task.isCancelled { return [] }
            let range = bounds[i]..<bounds[i + 1]
            guard let whole = sample(range, word) else { return [] }
            results.append(whole)
            guard word.count > 1 else { continue }
            let gaps = spaces.filter { $0.lowerBound > range.lowerBound && $0.upperBound < range.upperBound }
            guard gaps.count == word.count - 1 else { continue }
            let edges = [range.lowerBound] + gaps.map { $0.lowerBound + $0.count / 2 } + [range.upperBound]
            for (j, char) in word.enumerated() {
                if var letter = sample(edges[j]..<edges[j + 1], String(char)) {
                    letter.included = false
                    results.append(letter)
                }
            }
        }
        return results
    }
}
