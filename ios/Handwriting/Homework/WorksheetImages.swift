import CoreImage
import ImageIO
import PDFKit
import UIKit
import UniformTypeIdentifiers
import Vision

struct WorksheetPage: Identifiable, Sendable {
    enum Source: Sendable {
        case photo(Data)
        case pdf(Data, Int)
    }

    struct Edits: Equatable, Sendable {
        var rotation = 0
        var left = 0.0, right = 0.0, top = 0.0, bottom = 0.0
        var straighten = false, brighten = false
        var cropped: Bool { left + right + top + bottom > 0 }
    }

    let id = UUID()
    let source: Source
    var edits = Edits()
    var included = true
    var isPDF: Bool {
        if case .pdf = source { return true }
        return false
    }
}

/// Serial processing keeps only the current page decoded. A PDF's bytes are
/// shared by all its pages. No original, temporary scan or OCR text is uploaded.
actor WorksheetImages {
    static let maxPhotos = 6
    private static let imageLimit = 16 * 1024 * 1024
    private lazy var context = CIContext(options: [.cacheIntermediates: false])

    private var invalidImage: StudioError {
        .message(tr("Wähle ein scharfes Bild bis 16 MB oder einen größeren Ausschnitt.",
                    "Choose a clear image up to 16 MB or a larger crop."))
    }
    private var invalidPDF: StudioError {
        .message(tr("Wähle eine lesbare PDF ohne Passwort mit bis zu 50 Seiten und 32 MB.",
                    "Choose an unlocked, readable PDF up to 50 pages and 32 MB."))
    }

    func open(_ urls: [URL]) throws -> [WorksheetPage] {
        guard (1...Self.maxPhotos).contains(urls.count) else { throw invalidImage }
        if urls.count == 1, let url = urls.first, url.pathExtension.lowercased() == "pdf" {
            let bytes = try read(url, limit: 32 * 1024 * 1024, error: invalidPDF)
            guard let doc = PDFDocument(data: bytes), !doc.isLocked, (1...50).contains(doc.pageCount) else { throw invalidPDF }
            return (0..<doc.pageCount).map { WorksheetPage(source: .pdf(bytes, $0)) }
        }
        return try urls.map { url in
            try Task.checkCancellation()
            return try autoreleasepool {
                try photo(read(url, limit: Self.imageLimit, error: invalidImage))
            }
        }
    }

    private func read(_ url: URL, limit: Int, error: StudioError) throws -> Data {
        guard url.isFileURL else { throw error }
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        var problem: NSError?
        var contents: Result<Data, Error>?
        NSFileCoordinator().coordinate(readingItemAt: url, options: [], error: &problem) { file in
            contents = Result {
                let handle = try FileHandle(forReadingFrom: file)
                defer { try? handle.close() }
                guard let data = try handle.read(upToCount: limit + 1), !data.isEmpty, data.count <= limit else { throw error }
                return data
            }
        }
        if let problem { throw problem }
        guard let contents else { throw error }
        return try contents.get()
    }

    func photo(_ bytes: Data) throws -> WorksheetPage {
        guard bytes.count <= Self.imageLimit,
              let source = CGImageSourceCreateWithData(bytes as CFData, nil),
              let identifier = CGImageSourceGetType(source),
              UTType(identifier as String)?.conforms(to: .image) == true else { throw invalidImage }
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceThumbnailMaxPixelSize: 2400
        ]
        guard let image = CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary),
              min(image.width, image.height) >= 128,
              let data = UIImage(cgImage: image).jpegData(compressionQuality: 0.94) else { throw invalidImage }
        return WorksheetPage(source: .photo(data))
    }

    func camera(_ image: UIImage) throws -> WorksheetPage {
        guard let data = image.jpegData(compressionQuality: 0.88) else { throw invalidImage }
        return try photo(data)
    }

    func preview(_ page: WorksheetPage) throws -> UIImage {
        try Task.checkCancellation()
        return try autoreleasepool {
            let source = try render(page, longSide: 1280)
            return UIImage(cgImage: source.image)
        }
    }

    func recognize(_ page: WorksheetPage, number: Int, english: Bool) throws -> HomeworkPageText {
        try Task.checkCancellation()
        return try autoreleasepool {
            let source = try render(page, longSide: 2400)
            let request = VNRecognizeTextRequest()
            request.recognitionLevel = .accurate
            request.usesLanguageCorrection = false
            request.recognitionLanguages = english ? ["en-US", "de-DE"] : ["de-DE", "en-US"]
            try Task.checkCancellation()
            do {
                try VNImageRequestHandler(cgImage: source.image, options: [:]).perform([request])
            } catch {
                if source.text.isEmpty {
                    throw StudioError.message(tr("Der Text konnte nicht gelesen werden. Prüfe den Ausschnitt und die Ausrichtung.",
                                                 "Could not read the text. Check the crop and orientation."))
                }
            }
            return HomeworkPageText(number: number, embedded: source.text, scan: Self.text(request.results ?? []))
        }
    }

    // Vision may recognize labels, operators and numbers separately. Rejoin
    // fragments only when their vertical centers are on the same baseline.
    private static func text(_ observations: [VNRecognizedTextObservation]) -> String {
        var lines: [[VNRecognizedTextObservation]] = []
        for box in observations.sorted(by: { $0.boundingBox.midY > $1.boundingBox.midY }) {
            if let previous = lines.last?.first?.boundingBox,
               abs(previous.midY - box.boundingBox.midY) < 0.45 * min(previous.height, box.boundingBox.height) {
                lines[lines.count - 1].append(box)
            } else {
                lines.append([box])
            }
        }
        return lines.map { line in
            line.sorted { $0.boundingBox.minX < $1.boundingBox.minX }
                .compactMap { $0.topCandidates(1).first?.string }.joined(separator: " ")
        }.joined(separator: "\n")
    }

    private func render(_ page: WorksheetPage, longSide: CGFloat) throws -> (image: CGImage, text: String) {
        let edits = page.edits
        var image: CIImage
        var embedded = ""
        switch page.source {
        case .photo(let data):
            guard let source = CIImage(data: data) else { throw invalidImage }
            image = source
        case .pdf(let data, let index):
            guard let document = PDFDocument(data: data), let pdf = document.page(at: index), let ref = pdf.pageRef else {
                throw invalidPDF
            }
            var dimensions = ref.getBoxRect(.cropBox).standardized.size
            if ref.rotationAngle % 180 != 0 { dimensions = CGSize(width: dimensions.height, height: dimensions.width) }
            let scale = longSide / max(dimensions.width, dimensions.height)
            guard scale.isFinite, min(dimensions.width, dimensions.height) * scale >= 100 else { throw invalidPDF }
            let bounds = CGRect(x: 0, y: 0, width: ceil(dimensions.width * scale), height: ceil(dimensions.height * scale))
            let format = UIGraphicsImageRendererFormat()
            format.scale = 1
            format.opaque = true
            let bitmap = UIGraphicsImageRenderer(size: bounds.size, format: format).image { renderer in
                let cg = renderer.cgContext
                cg.setFillColor(UIColor.white.cgColor)
                cg.fill(bounds)
                cg.translateBy(x: 0, y: bounds.height)
                cg.scaleBy(x: 1, y: -1)
                cg.concatenate(ref.getDrawingTransform(.cropBox, rect: bounds, rotate: 0, preserveAspectRatio: true))
                cg.drawPDFPage(ref)
            }
            guard let bitmap = bitmap.cgImage else { throw invalidPDF }
            image = CIImage(cgImage: bitmap)
            // Do not solve hidden or cropped-out content from the PDF text layer.
            if !edits.cropped && !edits.straighten { embedded = pdf.string ?? "" }
        }
        for _ in 0..<edits.rotation { image = image.oriented(.right) }
        if edits.straighten { image = try straighten(image) }
        let extent = image.extent
        let box = CGRect(x: extent.minX + CGFloat(edits.left) * extent.width,
                         y: extent.minY + CGFloat(edits.bottom) * extent.height,
                         width: extent.width * CGFloat(1 - edits.left - edits.right),
                         height: extent.height * CGFloat(1 - edits.top - edits.bottom))
        guard box.width.isFinite, box.height.isFinite, min(box.width, box.height) >= 80 else { throw invalidImage }
        image = image.cropped(to: box)
        if edits.brighten {
            image = image.applyingFilter("CIHighlightShadowAdjust", parameters: ["inputShadowAmount": 0.65])
                .applyingFilter("CIColorControls", parameters: [kCIInputContrastKey: 1.18, kCIInputBrightnessKey: 0.04])
        }
        let ratio = min(1, longSide / max(box.width, box.height))
        let scaled = image.transformed(by: CGAffineTransform(scaleX: ratio, y: ratio))
        guard let cg = context.createCGImage(scaled, from: scaled.extent) else { throw invalidImage }
        return (cg, embedded)
    }

    private func straighten(_ image: CIImage) throws -> CIImage {
        let request = VNDetectRectanglesRequest()
        request.maximumObservations = 1
        request.minimumConfidence = 0.7
        request.minimumSize = 0.42
        request.minimumAspectRatio = 0.3
        try VNImageRequestHandler(ciImage: image, options: [:]).perform([request])
        guard let paper = request.results?.first else {
            throw StudioError.message(tr("Keine Papierkanten erkannt. Schalte „Papier ausrichten“ aus oder nimm das ganze Blatt auf.",
                                         "No paper edges found. Turn off “Straighten paper” or capture the entire sheet."))
        }
        func pixel(_ point: CGPoint) -> CIVector {
            CIVector(x: image.extent.minX + point.x * image.extent.width,
                     y: image.extent.minY + point.y * image.extent.height)
        }
        return image.applyingFilter("CIPerspectiveCorrection", parameters: [
            "inputTopLeft": pixel(paper.topLeft), "inputTopRight": pixel(paper.topRight),
            "inputBottomLeft": pixel(paper.bottomLeft), "inputBottomRight": pixel(paper.bottomRight)
        ])
    }
}
