#if os(iOS) && DEBUG
import Shared
import SwiftUI
import UIKit

/// An App Store screenshot size, named and sized as the Compose pipeline's `AppleScreenshotSlot`, so both write the
/// same folders. See docs/store-listing-screenshots.md.
struct SwiftUIScreenshotSlot {
    let directoryName: String
    /// Folders that take the same image: the Compose pipeline frames the 11" iPad with the 13" capture.
    var alsoWrittenTo: [String] = []
    let size: CGSize
    let scale: CGFloat
    let statusBarHeight: CGFloat
    let homeIndicatorHeight: CGFloat
    let idiom: UIUserInterfaceIdiom
    let horizontalSizeClass: UIUserInterfaceSizeClass

    static let all = [
        SwiftUIScreenshotSlot(
            directoryName: "iphone65",
            size: CGSize(width: 428, height: 926),
            scale: 3,
            statusBarHeight: 62,
            homeIndicatorHeight: 34,
            idiom: .phone,
            horizontalSizeClass: .compact
        ),
        SwiftUIScreenshotSlot(
            directoryName: "iphone67",
            size: CGSize(width: 430, height: 932),
            scale: 3,
            statusBarHeight: 62,
            homeIndicatorHeight: 34,
            idiom: .phone,
            horizontalSizeClass: .compact
        ),
        SwiftUIScreenshotSlot(
            directoryName: "ipad13",
            alsoWrittenTo: ["ipad11"],
            size: CGSize(width: 1024, height: 1366),
            scale: 2,
            statusBarHeight: 24,
            homeIndicatorHeight: 20,
            idiom: .pad,
            horizontalSizeClass: .regular
        ),
    ]
}

/// The store locales, as the Compose pipeline's `storeScreenshotLocales` names their folders.
enum SwiftUIScreenshotLocale: String, CaseIterable {
    case english = "en-US"
    case portuguese = "pt-BR"
    case spanish = "es"
}

/// The reading plan frozen on the Kotlin fixture: it renders that state and ignores every event.
@Observable
final class FixedReadingPlanModel: ReadingPlanModel {
    let state: (any ReadingPlanUiState)?
    var isShowingNoProgressAlert = false

    init(state: any ReadingPlanUiState) {
        self.state = state
    }

    func send(_ event: ReadingPlanUiEvent) {}
}

/// Renders the SwiftUI screens on fixed Kotlin states into App Store screenshots, from the screenshot test target.
///
/// `ImageRenderer` can't draw these screens: it renders SwiftUI alone, and the reading plan's `List` is a UIKit
/// collection view, which it leaves blank. So each screen goes into a window of the slot's size, as the app hosts
/// it, and the window's layer is drawn at the slot's scale.
@MainActor
enum SwiftUIScreenshotCapture {
    /// Lets the screen lay out, scroll to its week and load its book names before it is drawn.
    private static let settleDuration: Duration = .seconds(2)

    /// The reading plan's file names, one per color scheme, as the Compose captures name them.
    static let readingPlanShots: [(name: String, style: UIUserInterfaceStyle)] = [
        ("01_reading_plan", .dark),
        ("06_reading_plan_light", .light),
    ]

    /// Writes `<directory>/<slot>/<locale>/<name>.png` for every slot and locale, and returns the files.
    static func captureReadingPlan(into directory: URL) async throws -> [URL] {
        let state = ReadingPlanScreenshotFixtures.shared.createLoadedState()
        var files: [URL] = []
        // One language switch per locale: each one re-localizes every screen of the host app too.
        for locale in SwiftUIScreenshotLocale.allCases {
            try await withAppLanguage(locale.rawValue) {
                for slot in SwiftUIScreenshotSlot.all {
                    for (name, style) in readingPlanShots {
                        let model = FixedReadingPlanModel(state: state)
                        let image = try await render(ReadingPlanView(model: model), slot: slot, style: style)
                        for folder in [slot.directoryName] + slot.alsoWrittenTo {
                            let file = directory
                                .appendingPathComponent(folder)
                                .appendingPathComponent(locale.rawValue)
                                .appendingPathComponent("\(name).png")
                            try write(image, to: file)
                            files.append(file)
                        }
                    }
                }
            }
        }
        return files
    }

    /// The native screens read their strings from `AppleLanguages`, the key the app language screen writes.
    ///
    /// Restores the app's own value only: `object(forKey:)` would also return the system's, from the global domain,
    /// and writing that back would pin the app to it after the test.
    private static func withAppLanguage<T>(_ languageTag: String, _ body: () async throws -> T) async throws -> T {
        let defaults = UserDefaults.standard
        let previous = Bundle.main.bundleIdentifier
            .flatMap { defaults.persistentDomain(forName: $0) }?["AppleLanguages"]
        defaults.set([languageTag], forKey: "AppleLanguages")
        defer { defaults.set(previous, forKey: "AppleLanguages") }
        // A -AppleLanguages launch argument wins over the app's defaults, and would give every locale the same text.
        guard NativeLocalization.currentLanguageTag() == languageTag else {
            throw SwiftUIScreenshotError.languageNotApplied(languageTag)
        }
        return try await body()
    }

    private static func render(
        _ rootView: some View,
        slot: SwiftUIScreenshotSlot,
        style: UIUserInterfaceStyle
    ) async throws -> UIImage {
        guard let scene = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene }).first else {
            throw SwiftUIScreenshotError.noWindowScene
        }
        let window = UIWindow(windowScene: scene)
        // Off the host screen, so the simulator's own notch and home indicator give the window no insets: the
        // slot sets them below, whichever device CI runs on.
        window.frame = CGRect(origin: CGPoint(x: scene.screen.bounds.maxX + 100, y: 0), size: slot.size)
        window.overrideUserInterfaceStyle = style
        window.traitOverrides.horizontalSizeClass = slot.horizontalSizeClass
        window.traitOverrides.userInterfaceIdiom = slot.idiom
        window.traitOverrides.displayScale = slot.scale
        window.windowLevel = .alert + 1
        let page = makePageController(rootView: rootView, prefersLargeTitles: true)
        window.rootViewController = page
        window.isHidden = false
        defer { window.isHidden = true }

        window.layoutIfNeeded()
        page.additionalSafeAreaInsets.top = max(0, slot.statusBarHeight - window.safeAreaInsets.top)
        page.additionalSafeAreaInsets.bottom = max(0, slot.homeIndicatorHeight - window.safeAreaInsets.bottom)
        try await Task.sleep(for: settleDuration)
        window.layoutIfNeeded()

        let format = UIGraphicsImageRendererFormat()
        format.scale = slot.scale
        format.opaque = true
        return UIGraphicsImageRenderer(size: slot.size, format: format).image { context in
            window.layer.render(in: context.cgContext)
        }
    }

    private static func write(_ image: UIImage, to file: URL) throws {
        guard let data = image.pngData() else { throw SwiftUIScreenshotError.encodingFailed(file) }
        try FileManager.default.createDirectory(at: file.deletingLastPathComponent(), withIntermediateDirectories: true)
        try data.write(to: file)
    }
}

enum SwiftUIScreenshotError: Error {
    case noWindowScene
    case languageNotApplied(String)
    case encodingFailed(URL)
}
#endif
