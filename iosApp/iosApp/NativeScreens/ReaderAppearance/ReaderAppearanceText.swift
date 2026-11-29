import Shared

/// Maps the reader appearance state to text in the in-app language.
struct ReaderAppearanceText: Equatable, LocalizedStringTable {
    static let table = "ReaderAppearance"

    let localization: NativeLocalization

    /// The font size as the slider sets it, in steps of half a point.
    func fontSizeValue(_ fontSize: Float) -> String {
        format("text_size_value", Double(fontSize).formatted(.number.precision(.fractionLength(0 ... 1)).locale(locale)))
    }

    func rulerLines(_ lines: Int) -> String {
        format("ruler_lines", lines)
    }

    func fontName(_ font: ReaderFontKind) -> String {
        switch font {
        case .lora: text("font_lora")
        case .literata: text("font_literata")
        case .garamond: text("font_garamond")
        case .crimson: text("font_crimson")
        case .bitter: text("font_bitter")
        case .system: text("font_system")
        case .nunito: text("font_nunito")
        case .atkinson: text("font_atkinson")
        case .dyslexic: text("font_dyslexic")
        }
    }
}
