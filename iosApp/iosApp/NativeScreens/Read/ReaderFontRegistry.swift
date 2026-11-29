import CoreText
import Shared
import SwiftUI
import UIKit

/// Registers the reader and share card fonts with Core Text from the files in the shared Compose resources, once per
/// app run, and hands back each one's PostScript name. The files load on the main actor, as Kotlin suspend functions
/// called from Swift require, and Core Text registers them off it.
@MainActor
final class ReaderFontRegistry {
    static let shared = ReaderFontRegistry()

    /// The PostScript name of each font registered, by `ReaderFont` name or prefixed `ShareCardFont` name; a font that
    /// failed to load maps to nil.
    private var postScriptNames: [String: String?] = [:]

    /// The font's PostScript name, or nil for the system font or a file that failed to load.
    func postScriptName(for fontName: String) async -> String? {
        await postScriptName(key: fontName) { try await NativeReaderFonts.shared.load(fontName: fontName) }
    }

    /// A share card font's PostScript name, by `ShareCardFont` name, or nil for a file that failed to load.
    func shareCardPostScriptName(for fontName: String) async -> String? {
        await postScriptName(key: "share_card_\(fontName)") {
            try await NativeShareCard.shared.loadFont(fontName: fontName)
        }
    }

    private func postScriptName(key: String, load: () async throws -> Data?) async -> String? {
        if let cached = postScriptNames[key] {
            return cached
        }
        // Runs on the main actor, which Kotlin suspend functions called from Swift require.
        let data = try? await load()
        let name = await Task.detached(priority: .userInitiated) { data.flatMap(Self.register) }.value
        postScriptNames[key] = .some(name)
        return name
    }

    /// Parses and registers the font file, which takes a while for a large face, away from the main actor.
    private nonisolated static func register(_ data: Data) -> String? {
        guard let provider = CGDataProvider(data: data as CFData), let font = CGFont(provider) else { return nil }
        guard let name = font.postScriptName as String? else { return nil }
        var error: Unmanaged<CFError>?
        if !CTFontManagerRegisterGraphicsFont(font, &error) {
            let code = error.map { CFErrorGetCode($0.takeRetainedValue()) }
            // Another screen of this run registered it already, which still leaves it usable by name.
            guard code == CTFontManagerError.alreadyRegistered.rawValue else { return nil }
        }
        return name
    }
}

/// The reader's faces: the chosen reader font for the text, and Lora for the chapter numbers, as the shared reader
/// draws them; each falls back to the closest system design while it loads or when it can't be registered.
struct ReaderFaces: Equatable {
    var textPostScriptName: String?
    var displayPostScriptName: String?

    static let displayFontName = "LORA"
}
