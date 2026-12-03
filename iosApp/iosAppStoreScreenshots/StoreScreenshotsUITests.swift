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
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
        let locales = try readTable("\(tables)/locales.tsv").filter { row in
            onlyLocales.isEmpty || onlyLocales.contains(row[0])
        }
        // The file names asked for (the README's image takes the plan's two), or every screen when empty.
        let onlyScreens = (environment["STORE_SCREENSHOTS_SCREENS"] ?? "")
            .split(separator: ",")
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
        let screens = try readTable("\(tables)/screens.tsv").filter { row in
            onlyScreens.isEmpty || onlyScreens.contains(row[2])
        }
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
        tap(tab, in: app, for: "\(fileName) in \(tag)")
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

    /// What `screens.tsv` says to tap before the capture, found by position since the titles are in the capture's
    /// language: a tab of the tab bar, or a tab of the study's segmented control.
    private func tap(_ tab: String, in app: XCUIApplication, for capture: String) {
        switch tab {
        case "-":
            return
        case "books":
            // The tabs are Plans, Books and Profile, in every language.
            let booksTab = app.tabBars.buttons.element(boundBy: 1)
            XCTAssertTrue(booksTab.waitForExistence(timeout: 30), "No Books tab for \(capture)")
            booksTab.tap()
        case "context", "questions":
            // The study's tabs are Summary, Context and Questions. The seeded study opens by itself once it loads.
            // Found by their identifier (DayStudyView), so the iPad's other pane, the plan's own picker included,
            // can't answer instead.
            let studyTabs = app.segmentedControls["dayStudyTabs"]
            XCTAssertTrue(studyTabs.waitForExistence(timeout: 30), "No study tabs for \(capture)")
            studyTabs.buttons.element(boundBy: tab == "context" ? 1 : 2).tap()
            if tab == "questions" {
                // The first question's card, open so the tab shows an answer.
                let firstQuestion = app.buttons["dayStudyQuestion-0"]
                XCTAssertTrue(firstQuestion.waitForExistence(timeout: 10), "No question to open for \(capture)")
                firstQuestion.tap()
            }
        default:
            XCTFail("screens.tsv names an unknown tab, \(tab), for \(capture)")
        }
    }

    /// The rows of a tab-separated table, without its `#` comment lines.
    private func readTable(_ path: String) throws -> [[String]] {
        try String(contentsOfFile: path, encoding: .utf8)
            .split(separator: "\n")
            .filter { !$0.hasPrefix("#") && !$0.trimmingCharacters(in: .whitespaces).isEmpty }
            .map { $0.split(separator: "\t", omittingEmptySubsequences: false).map(String.init) }
    }
}
