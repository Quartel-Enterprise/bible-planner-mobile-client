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
            SwiftUIScreenshotSlot.all.count * SwiftUIScreenshotLocale.allCases.count
                * SwiftUIScreenshotCapture.readingPlanShots.count
        )
        for file in files {
            let image = try XCTUnwrap(UIImage(contentsOfFile: file.path), "\(file.path) is not an image")
            let slotName = file.deletingLastPathComponent().deletingLastPathComponent().lastPathComponent
            let slot = try XCTUnwrap(SwiftUIScreenshotSlot.all.first { $0.directoryName == slotName })
            XCTAssertEqual(image.size.width * image.scale, slot.size.width * slot.scale, file.path)
            XCTAssertEqual(image.size.height * image.scale, slot.size.height * slot.scale, file.path)

            let attachment = XCTAttachment(image: image)
            attachment.name = "\(slotName)/\(file.deletingLastPathComponent().lastPathComponent)/\(file.lastPathComponent)"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    private func outputDirectory() -> URL {
        if let path = ProcessInfo.processInfo.environment["SWIFTUI_SCREENSHOTS_DIR"], !path.isEmpty {
            return URL(fileURLWithPath: path)
        }
        return FileManager.default.temporaryDirectory.appendingPathComponent("swiftui-screenshots")
    }
}
#endif
