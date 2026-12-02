// The capture and the Kotlin fixtures exist in Debug builds only.
#if DEBUG
import XCTest
@testable import BiblePlanner

/// Renders the SwiftUI screens on fixed Kotlin states at every App Store slot. CI passes the output folder in
/// SWIFTUI_SCREENSHOTS_DIR and uploads it; every image is also attached to the test result.
/// See docs/store-listing-screenshots.md.
@MainActor
final class SwiftUIScreenshotTests: XCTestCase {
    func testReadingPlan() async throws {
        let files = try await SwiftUIScreenshotCapture.captureReadingPlan(into: outputDirectory())

        XCTAssertEqual(
            files.count,
            SwiftUIScreenshotSlot.all.reduce(0) { $0 + 1 + $1.alsoWrittenTo.count }
                * SwiftUIScreenshotLocale.allCases.count * SwiftUIScreenshotCapture.readingPlanShots.count
        )
        for file in files {
            let image = try XCTUnwrap(UIImage(contentsOfFile: file.path), "\(file.path) is not an image")
            let slotName = file.deletingLastPathComponent().deletingLastPathComponent().lastPathComponent
            let slot = try XCTUnwrap(SwiftUIScreenshotSlot.all.first { $0.directoryName == slotName || $0.alsoWrittenTo.contains(slotName) })
            XCTAssertEqual(image.size.width * image.scale, slot.size.width * slot.scale, file.path)
            XCTAssertEqual(image.size.height * image.scale, slot.size.height * slot.scale, file.path)
            // A blank list or a lone spinner comes out in one or two colors; the plan's rows draw many more.
            XCTAssertGreaterThanOrEqual(distinctColorCount(in: image), 8, "\(file.path) looks blank")

            let attachment = XCTAttachment(image: image)
            attachment.name = "\(slotName)/\(file.deletingLastPathComponent().lastPathComponent)/\(file.lastPathComponent)"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    /// The colors of the image's lower half, where the weeks are, scaled down to 32 by 32 pixels.
    private func distinctColorCount(in image: UIImage) -> Int {
        guard let cgImage = image.cgImage else { return 0 }
        let side = 32
        var pixels = [UInt32](repeating: 0, count: side * side)
        let drawn = pixels.withUnsafeMutableBytes { buffer -> Bool in
            guard let context = CGContext(
                data: buffer.baseAddress,
                width: side,
                height: side,
                bitsPerComponent: 8,
                bytesPerRow: side * 4,
                space: CGColorSpaceCreateDeviceRGB(),
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            ) else { return false }
            let lowerHalf = CGRect(x: 0, y: 0, width: cgImage.width, height: cgImage.height / 2)
                .offsetBy(dx: 0, dy: CGFloat(cgImage.height) / 2)
            guard let cropped = cgImage.cropping(to: lowerHalf) else { return false }
            context.draw(cropped, in: CGRect(x: 0, y: 0, width: side, height: side))
            return true
        }
        return drawn ? Set(pixels).count : 0
    }

    private func outputDirectory() -> URL {
        if let path = ProcessInfo.processInfo.environment["SWIFTUI_SCREENSHOTS_DIR"], !path.isEmpty {
            return URL(fileURLWithPath: path)
        }
        return FileManager.default.temporaryDirectory.appendingPathComponent("swiftui-screenshots")
    }
}
#endif
