import XCTest

/// Captures the App Store screenshots of the SwiftUI app (docs/store-listing-screenshots.md). For each language of
/// `locales.tsv` and screen of `screens.tsv`, it launches a Debug build seeded with the sample reading, waits for the
/// screen to settle and writes the whole screen to
/// `$STORE_SCREENSHOTS_OUTPUT/<module>/<slot>/<locale>/<fileName>.png`, where the framing reads it.
/// `scripts/store-screenshots/capture-ios.sh` runs it, once per simulator slot; anything else skips it.
final class StoreScreenshotsUITests: XCTestCase {
    /// Long enough for the seeded screen to load its rows and the tab switch to finish.
    private let settleSeconds: UInt32 = 4

    override func setUpWithError() throws {
        // A missing tab must not go on to photograph the wrong screen under the shot's file name.
        continueAfterFailure = false
    }

    func testCaptureStoreScreenshots() throws {
        let environment = ProcessInfo.processInfo.environment
        guard let output = environment["STORE_SCREENSHOTS_OUTPUT"],
              let tables = environment["STORE_SCREENSHOTS_TABLES"],
              let slot = environment["STORE_SCREENSHOTS_SLOT"] else {
            throw XCTSkip("Run through scripts/store-screenshots/capture-ios.sh")
        }
        // capture-ios.sh always passes the variable, empty when every language is wanted.
        let onlyLocales = (environment["STORE_SCREENSHOTS_LOCALES"] ?? "")
            .split(separator: ",")
            .map(String.init)
        let locales = try readTable("\(tables)/locales.tsv").filter { row in
            onlyLocales.isEmpty || onlyLocales.contains(row[0])
        }
        let screens = try readTable("\(tables)/screens.tsv")
        XCUIDevice.shared.orientation = .portrait

        for locale in locales {
            for screen in screens {
                try capture(screen: screen, locale: locale, slot: slot, output: output)
            }
        }
    }

    private func capture(screen: [String], locale: [String], slot: String, output: String) throws {
        let (code, module, fileName, theme, tab) = (screen[0], screen[1], screen[2], screen[3], screen[4])
        let (tag, appleLanguage, appleLocale) = (locale[0], locale[1], locale[2])
        let app = XCUIApplication()
        app.launchArguments = [
            "-StoreScreenshotsLanguage", tag,
            "-StoreScreenshotsTheme", theme,
            "-StoreScreenshotsScreen", code,
            "-AppleLanguages", "(\(appleLanguage))",
            "-AppleLocale", appleLocale,
        ]
        app.launch()
        if tab == "books" {
            // The tabs are Plans, Books and Profile, in every language.
            let booksTab = app.tabBars.buttons.element(boundBy: 1)
            XCTAssertTrue(booksTab.waitForExistence(timeout: 30), "No Books tab for \(fileName) in \(tag)")
            booksTab.tap()
        }
        sleep(settleSeconds)

        let directory = URL(fileURLWithPath: output)
            .appendingPathComponent(module)
            .appendingPathComponent(slot)
            .appendingPathComponent(tag)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let screenshot = XCUIScreen.main.screenshot()
        try screenshot.pngRepresentation.write(to: directory.appendingPathComponent("\(fileName).png"))

        let attachment = XCTAttachment(screenshot: screenshot)
        attachment.name = "\(module)/\(slot)/\(tag)/\(fileName)"
        attachment.lifetime = .keepAlways
        add(attachment)
        app.terminate()
    }

    /// The rows of a tab-separated table, without its `#` comment lines.
    private func readTable(_ path: String) throws -> [[String]] {
        try String(contentsOfFile: path, encoding: .utf8)
            .split(separator: "\n")
            .filter { !$0.hasPrefix("#") && !$0.trimmingCharacters(in: .whitespaces).isEmpty }
            .map { $0.split(separator: "\t", omittingEmptySubsequences: false).map(String.init) }
    }
}
