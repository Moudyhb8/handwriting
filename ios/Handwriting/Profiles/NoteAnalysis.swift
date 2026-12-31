import CoreGraphics
import Foundation
import Vision

extension ProfileRaster {
    var image: CGImage? {
        guard let provider = CGDataProvider(data: Data(pixels) as CFData) else { return nil }
        return CGImage(width: width, height: height, bitsPerComponent: 8, bitsPerPixel: 8, bytesPerRow: width,
                       space: CGColorSpaceCreateDeviceGray(), bitmapInfo: CGBitmapInfo(rawValue: 0),
                       provider: provider, decode: nil, shouldInterpolate: true, intent: .defaultIntent)
    }

    private func region(in box: CGRect) -> ProfileRaster? {
        let bounds = CGRect(x: 0, y: 0, width: width, height: height)
        let clipped = box.integral.intersection(bounds)
        guard !clipped.isNull, clipped.width > 4, clipped.height > 4 else { return nil }
        let scale = max(1, clipped.width / 1600, clipped.height / 500)
        let w = Int(clipped.width / scale), h = Int(clipped.height / scale)
        var values = [UInt8]()
        values.reserveCapacity(w * h)
        for y in 0..<h {
            let from = (Int(clipped.minY) + Int(CGFloat(y) * scale)) * width + Int(clipped.minX)
            for x in 0..<w { values.append(pixels[from + Int(CGFloat(x) * scale)]) }
        }
        return ProfileRaster(width: w, height: h, pixels: values)
    }

    static func notes(_ data: Data) throws -> [NoteStrip] {
        var strips = [NoteStrip]()
        try pages(data) { raster, page in
            var boxes = [(CGRect, String)]()
            if let image = raster.image {
                let request = VNRecognizeTextRequest()
                request.recognitionLevel = .accurate
                request.recognitionLanguages = ["de-DE", "en-US"]
                request.usesLanguageCorrection = false
                // Vision may not read cursive text. Ink segmentation below is also available
                // on devices where local recognition fails.
                try? VNImageRequestHandler(cgImage: image, options: [:]).perform([request])
                for observation in request.results ?? [] {
                    let text = observation.topCandidates(1).first?.string ?? ""
                    let b = VNImageRectForNormalizedRect(observation.boundingBox, raster.width, raster.height)
                    let rect = CGRect(x: b.minX, y: CGFloat(raster.height) - b.maxY, width: b.width, height: b.height)
                    boxes.append((rect.insetBy(dx: -8, dy: -max(6, rect.height * 0.13)), text))
                }
            }
            try Task.checkCancellation()
            for rect in raster.inkRows() {
                if !boxes.contains(where: { $0.0.intersects(rect) }) { boxes.append((rect, "")) }
            }
            var budget = 3_000_000
            for (box, text) in boxes.sorted(by: { $0.0.minY < $1.0.minY }).prefix(120) {
                guard let line = raster.region(in: box), line.pixels.count <= budget else { continue }
                budget -= line.pixels.count
                strips.append(NoteStrip(page: page, suggestion: String(text.prefix(128)), raster: line))
            }
        }
        guard !strips.isEmpty else {
            throw StudioError.message(tr("Keine Zeilen gefunden. Wähle eine PDF mit dunkler Handschrift auf hellem Papier.",
                                         "No lines found. Choose a PDF with dark handwriting on light paper."))
        }
        return strips
    }

    private func inkRows() -> [CGRect] {
        var rows = [CGRect]()
        var block = CGRect.null
        for y in 0..<height {
            var first = width, last = -1, count = 0
            for x in 0..<width where pixels[y * width + x] < 155 {
                first = min(first, x)
                last = x
                count += 1
            }
            if count > 2 && count < width * 3 / 4 {
                if !block.isNull && CGFloat(y) - block.maxY > 10 {
                    if block.height >= 8 { rows.append(block.insetBy(dx: -8, dy: -6)) }
                    block = .null
                }
                block = block.union(CGRect(x: first, y: y, width: last - first + 1, height: 1))
            }
        }
        if block.height >= 8 { rows.append(block.insetBy(dx: -8, dy: -6)) }
        return rows
    }
}
