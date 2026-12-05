import Shared
import SwiftUI

/// Maps the reader's state to text in the in-app language.
struct ReadText: Equatable, LocalizedStringTable {
    static let table = "Read"

    let localization: NativeLocalization
    /// Book names by `BookId` name, loaded from the shared Compose resources through `NativeBookNames`.
    let bookNames: [String: String]

    func bookName(_ bookId: BookId) -> String {
        bookNames[bookId.name] ?? ""
    }

    /// A chapter's reference, such as "Genesis 3".
    func chapterTitle(bookId: BookId, chapterNumber: Int32) -> String {
        format("chapter_title", bookName(bookId), Int(chapterNumber))
    }

    func chapterTitle(_ suggestion: ReadNavigationSuggestionModel) -> String {
        chapterTitle(bookId: suggestion.bookId, chapterNumber: suggestion.chapterNumber)
    }

    /// The Bible versions entry of the reader's menu, with the version being read once it is known.
    func versionsMenuTitle(_ abbreviation: String?) -> String {
        guard let abbreviation else { return text("manage_bible_versions") }
        return format("manage_bible_versions_with_abbreviation", abbreviation)
    }

    func megabytes(_ bytes: Int64) -> String {
        bytes.formatted(.byteCount(style: .file).locale(locale))
    }

    /// A download's progress, a 0...1 fraction, as a whole percentage.
    func percent(_ progress: Float) -> String {
        Double(progress).formatted(.percent.precision(.fractionLength(0)).locale(locale))
    }
}

/// The reader's text size and faces, from the appearance settings scaled by Dynamic Type.
struct ReadTextStyle: Equatable {
    /// The shared reader spaces lines at 1.75 times the text size.
    private static let lineHeightRatio: CGFloat = 1.75

    let fontSize: CGFloat
    /// The closest system design, while the reader font loads or when it can't be registered.
    let design: Font.Design
    let faces: ReaderFaces
    /// The space SwiftUI adds between lines to reach `lineHeight`; measured once here, since every verse row reads it
    /// on each render and measuring builds a `PlatformFont`.
    let lineSpacing: CGFloat

    init(fontSize: CGFloat, design: Font.Design, faces: ReaderFaces) {
        self.fontSize = fontSize
        self.design = design
        self.faces = faces
        let font = faces.textPostScriptName.flatMap { PlatformFont(name: $0, size: fontSize) }
            ?? PlatformFont.systemFont(ofSize: fontSize)
        lineSpacing = max(0, fontSize * Self.lineHeightRatio - font.lineHeight)
    }

    var lineHeight: CGFloat {
        fontSize * Self.lineHeightRatio
    }

    /// The reader font; fixed size, since `fontSize` already follows Dynamic Type.
    func font(scale: CGFloat = 1) -> Font {
        guard let name = faces.textPostScriptName else { return .system(size: fontSize * scale, design: design) }
        return .custom(name, fixedSize: fontSize * scale)
    }

    /// The serif the shared reader draws verse and chapter numbers with.
    static func displayFont(size: CGFloat, weight: Font.Weight = .regular, faces: ReaderFaces) -> Font {
        guard let name = faces.displayPostScriptName else { return .system(size: size, weight: weight, design: .serif) }
        return .custom(name, fixedSize: size).weight(weight)
    }
}

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 */

/// The reader fonts, whose closest system design stands in until `ReaderFontRegistry` has registered the file.
enum ReaderFontKind: String {
    case lora = "LORA"
    case literata = "LITERATA"
    case garamond = "GARAMOND"
    case crimson = "CRIMSON"
    case bitter = "BITTER"
    case system = "SYSTEM"
    case nunito = "NUNITO"
    case atkinson = "ATKINSON"
    case dyslexic = "DYSLEXIC"

    init(name: String) {
        self = ReaderFontKind(rawValue: name) ?? .system
    }

    var design: Font.Design {
        switch self {
        case .lora, .literata, .garamond, .crimson, .bitter: .serif
        case .nunito: .rounded
        case .system, .atkinson, .dyslexic: .default
        }
    }
}

/// The highlight palette, with the colors and opacities of the shared `HighlightColorExtensions`.
enum PresetHighlightKind: String {
    case teal = "TEAL"
    case green = "GREEN"
    case yellow = "YELLOW"
    case pink = "PINK"
    case orange = "ORANGE"
    case purple = "PURPLE"

    private var rgb: UInt32 {
        switch self {
        case .teal: 0x26C6DA
        case .green: 0x66BB6A
        case .yellow: 0xE0CC30
        case .pink: 0xEC6FA8
        case .orange: 0xFF9E5E
        case .purple: 0xB388F5
        }
    }

    private var backgroundOpacity: Double {
        switch self {
        case .teal, .green, .pink: 0.30
        case .yellow: 0.35
        case .orange, .purple: 0.32
        }
    }

    var background: Color {
        color(opacity: backgroundOpacity)
    }

    /// The opaque color a color filter's swatch shows.
    var swatch: Color {
        color(opacity: 1)
    }

    private func color(opacity: Double) -> Color {
        Color(
            .sRGB,
            red: Double((rgb >> 16) & 0xFF) / 255,
            green: Double((rgb >> 8) & 0xFF) / 255,
            blue: Double(rgb & 0xFF) / 255,
            opacity: opacity
        )
    }
}

enum ReadHighlight {
    private static let customSaturation = 0.8
    private static let customOpacity = 0.35

    /// The marker color behind a highlighted verse's words.
    static func background(_ color: (any HighlightColor)?) -> Color? {
        if let preset = color as? HighlightColorPreset {
            return PresetHighlightKind(rawValue: preset.preset.name)?.background
        }
        return custom(color, opacity: customOpacity)
    }

    /// The opaque color of a highlight, as its swatch shows it in a color filter or the verse selection panel.
    static func swatch(_ color: any HighlightColor) -> Color {
        if let preset = color as? HighlightColorPreset {
            return PresetHighlightKind(rawValue: preset.preset.name)?.swatch ?? .secondary
        }
        return custom(color, opacity: 1) ?? .secondary
    }

    private static func custom(_ color: (any HighlightColor)?, opacity: Double) -> Color? {
        guard let custom = color as? HighlightColorCustom else { return nil }
        return hsl(
            hue: Double(custom.hue),
            saturation: customSaturation,
            lightness: Double(custom.lightness) / 100,
            opacity: opacity
        )
    }

    /// A custom color's swatch from its hue (0 to 360) and lightness (0 to 100), as the color picker previews it.
    static func customSwatch(hue: Int, lightness: Int) -> Color {
        hsl(hue: Double(hue), saturation: customSaturation, lightness: Double(lightness) / 100, opacity: 1)
    }

    /// Compose's `Color.hsl`, which a custom highlight stores its color as.
    private static func hsl(hue: Double, saturation: Double, lightness: Double, opacity: Double) -> Color {
        let chroma = (1 - abs(2 * lightness - 1)) * saturation
        let sector = (hue.truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360) / 60
        let second = chroma * (1 - abs(sector.truncatingRemainder(dividingBy: 2) - 1))
        let rgb: (red: Double, green: Double, blue: Double)
        switch Int(sector) {
        case 0: rgb = (chroma, second, 0)
        case 1: rgb = (second, chroma, 0)
        case 2: rgb = (0, chroma, second)
        case 3: rgb = (0, second, chroma)
        case 4: rgb = (second, 0, chroma)
        default: rgb = (chroma, 0, second)
        }
        let match = lightness - chroma / 2
        return Color(.sRGB, red: rgb.red + match, green: rgb.green + match, blue: rgb.blue + match, opacity: opacity)
    }
}
