import CoreText
import Shared
import SwiftUI

/// The verse card, drawn as the shared composer draws it: the preset, custom or photo background, the passage in the
/// chosen font, its reference, and the streak and watermark footer. One view serves the preview and the image the
/// composer renders, so the shared image matches what the user approved.
struct ShareCardView: View {
    /// The card's width in the composer, and in the rendered image before the screen's scale.
    static let width: CGFloat = 242
    private static let aspectRatio: CGFloat = 0.59
    private static let cornerRadius: CGFloat = 22
    private static let padding: CGFloat = 26
    private static let quoteFontSize: CGFloat = 16
    private static let minQuoteFontSize: CGFloat = 7
    private static let quoteFontStep: CGFloat = 0.5
    private static let quoteLineHeightRatio: CGFloat = 1.62
    private static let quoteMarkRatio: CGFloat = 2.8
    private static let quoteMarkLineHeightRatio: CGFloat = 0.7
    private static let referenceFontSize: CGFloat = 10.5
    private static let referenceLetterSpacing: CGFloat = 1.6
    private static let footerFontSize: CGFloat = 12
    private static let logoSize: CGFloat = 22
    private static let streakIconSize: CGFloat = 14
    /// The slant Compose synthesises for an italic of a font that ships only its regular face.
    private static let italicSkew: CGFloat = 0.2

    let state: ShareVerseUiState
    /// The photo background, decoded by the composer once for the card and its swatch.
    let photo: PlatformImage?
    let logo: PlatformImage?
    /// The chosen font's PostScript name once registered; a serif stands in until then.
    let fontPostScriptName: String?
    let strings: VerseText

    var body: some View {
        let colors = NativeShareCard.shared.getColors(background: state.background)
        let textColor = Color(kotlinArgb: colors.textArgb)
        let subtitleColor = Color(kotlinArgb: colors.subtitleArgb)
        VStack(alignment: .leading, spacing: 0) {
            VStack(alignment: .leading, spacing: 16) {
                // The mark sits on a line shorter than itself, as the design draws it.
                Text(verbatim: "\u{201C}")
                    .font(face(size: Self.quoteFontSize * Self.quoteMarkRatio, isItalic: false))
                    .foregroundStyle(subtitleColor)
                    .frame(
                        height: Self.quoteFontSize * Self.quoteMarkRatio * Self.quoteMarkLineHeightRatio,
                        alignment: .top
                    )
                // The largest size whose lines fit, stepping down as Compose's step-based auto size does; the line
                // height stays proportional to each size, so a smaller size also shortens the block.
                ViewThatFits(in: .vertical) {
                    ForEach(Self.quoteFontSizes, id: \.self) { size in
                        quote(size: size)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    quote(size: Self.minQuoteFontSize)
                        .truncationMode(.tail)
                }
                .foregroundStyle(textColor)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                Text(verbatim: "\(state.reference.uppercased()) · \(state.versionAbbreviation)")
                    .font(.system(size: Self.referenceFontSize, weight: .bold))
                    .kerning(Self.referenceLetterSpacing)
                    .foregroundStyle(subtitleColor)
            }
            .frame(maxHeight: .infinity, alignment: .top)
            footer(textColor: textColor)
        }
        .padding(Self.padding)
        .frame(width: Self.width, height: Self.width / Self.aspectRatio)
        .background { background(colors) }
        .clipShape(RoundedRectangle(cornerRadius: Self.cornerRadius))
        .environment(\.locale, strings.locale)
    }

    @ViewBuilder
    private func background(_ colors: ShareCardColors) -> some View {
        let start = Color(kotlinArgb: colors.startArgb)
        let end = Color(kotlinArgb: colors.endArgb)
        if state.background is ShareCardBackgroundUiModelPhoto {
            ZStack {
                if let photo {
                    Color.clear.overlay {
                        Image(platformImage: photo)
                            .resizable()
                            .scaledToFill()
                    }
                    .clipped()
                }
                // A scrim, so the white text reads on any picture.
                LinearGradient(colors: [start, end], startPoint: .top, endPoint: .bottom)
            }
        } else {
            LinearGradient(colors: [start, end], startPoint: .topLeading, endPoint: .bottomTrailing)
        }
    }

    @ViewBuilder
    private func footer(textColor: Color) -> some View {
        let isStreakShown = state.isStreakShown && state.streakDays > 0
        if state.isWatermarkShown || isStreakShown {
            VStack(alignment: .leading, spacing: 10) {
                if isStreakShown {
                    HStack(spacing: 4) {
                        Image(systemName: "flame.fill")
                            .font(.system(size: Self.streakIconSize))
                        Text(strings.format("share_streak_days", Int(state.streakDays)))
                            .font(.system(size: Self.footerFontSize, weight: .semibold))
                    }
                }
                if state.isWatermarkShown {
                    HStack(spacing: 8) {
                        if let logo {
                            Image(platformImage: logo)
                                .resizable()
                                .frame(width: Self.logoSize, height: Self.logoSize)
                                .clipShape(RoundedRectangle(cornerRadius: 6))
                        }
                        Text(strings.text("app_name"))
                            .font(.system(size: Self.footerFontSize, weight: .semibold))
                    }
                }
            }
            .foregroundStyle(textColor)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 16)
            .accessibilityElement(children: .combine)
        }
    }

    /// The quote's sizes from the largest down, in Compose's half-point steps.
    private static let quoteFontSizes: [CGFloat] = stride(
        from: quoteFontSize,
        through: minQuoteFontSize,
        by: -quoteFontStep
    ).map { $0 }

    private func quote(size: CGFloat) -> some View {
        Text(state.quote)
            .font(face(size: size, isItalic: true))
            .lineSpacing(max(size * Self.quoteLineHeightRatio - naturalLineHeight(size: size), 0))
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    /// The font's own line height, which `lineSpacing` adds to, so each line ends up `quoteLineHeightRatio` tall.
    private func naturalLineHeight(size: CGFloat) -> CGFloat {
        if let fontPostScriptName, let font = PlatformFont(name: fontPostScriptName, size: size) {
            return font.lineHeight
        }
        let serif = PlatformFont.systemFont(ofSize: size).fontDescriptor.withDesign(.serif)
        // AppKit may not build a font from a descriptor, which UIKit always does.
        let serifFont: PlatformFont? = serif.flatMap { PlatformFont(descriptor: $0, size: size) }
        return serifFont?.lineHeight ?? PlatformFont.systemFont(ofSize: size).lineHeight
    }

    /// The card's font at a fixed size, so the image doesn't follow Dynamic Type. Each share card font ships one
    /// regular file, so its italic is slanted here as Compose synthesises it.
    private func face(size: CGFloat, isItalic: Bool) -> Font {
        guard let fontPostScriptName else {
            let serif = Font.system(size: size, design: .serif)
            return isItalic ? serif.italic() : serif
        }
        guard isItalic else { return .custom(fontPostScriptName, fixedSize: size) }
        var skew = CGAffineTransform(a: 1, b: 0, c: Self.italicSkew, d: 1, tx: 0, ty: 0)
        return Font(CTFontCreateWithName(fontPostScriptName as CFString, size, &skew))
    }
}

/// The share card fonts, by `ShareCardFont` name, with the name a font tile reads out.
enum ShareCardFontKind: String {
    case lora = "LORA"
    case playfair = "PLAYFAIR"
    case dmSerif = "DM_SERIF"
    case garamond = "GARAMOND"
    case caveat = "CAVEAT"
    case montserrat = "MONTSERRAT"

    /// The typeface's own name, the same in every language.
    var displayName: String {
        switch self {
        case .lora: "Lora"
        case .playfair: "Playfair Display"
        case .dmSerif: "DM Serif Display"
        case .garamond: "EB Garamond"
        case .caveat: "Caveat"
        case .montserrat: "Montserrat"
        }
    }
}
