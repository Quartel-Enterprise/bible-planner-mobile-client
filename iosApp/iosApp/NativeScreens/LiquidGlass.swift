import SwiftUI

// Liquid Glass arrived with iOS 26 and macOS 26, above the apps' deployment targets. Each helper here draws the
// system's glass where it exists and the material the screens used before it elsewhere, so a screen names the role
// (a floating control, the overflow menu's symbol) and never checks the system version itself.

extension View {
    /// A control that floats over the content, such as the reading plan's shortcut above the tab bar: a glass capsule
    /// with its label in the tint, since glass belongs to navigation and controls and its one filled button stays in
    /// the content. Before Liquid Glass it is a capsule of the regular material.
    @ViewBuilder
    func floatingGlassButtonStyle() -> some View {
        if #available(iOS 26.0, macOS 26.0, *) {
            buttonStyle(.glass)
                .buttonBorderShape(.capsule)
                .controlSize(.large)
        } else {
            buttonStyle(MaterialCapsuleButtonStyle())
        }
    }
}

/// The floating control before Liquid Glass: the floating bars' material, as a capsule at any text size.
private struct MaterialCapsuleButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .foregroundStyle(.tint)
            .padding(.horizontal, 18)
            .padding(.vertical, 10)
            .frame(minHeight: 48)
            .floatingBarBackground(in: Capsule())
            .contentShape(Capsule())
            .opacity(configuration.isPressed ? 0.6 : 1)
    }
}

extension View {
    /// The capsule a group of icon buttons floats on over the content, such as the reader's chapter controls: glass
    /// where it exists, the floating bars' material before it. The main action never goes inside: it stands beside
    /// the group.
    @ViewBuilder
    func glassControlGroup() -> some View {
        if #available(iOS 26.0, macOS 26.0, *) {
            glassEffect(.regular, in: .capsule)
        } else {
            floatingBarBackground(in: Capsule())
        }
    }

    /// A card that floats over the content, such as the reader's mini player: glass where it exists, the floating
    /// bars' material before it.
    @ViewBuilder
    func glassCard(cornerRadius: CGFloat) -> some View {
        if #available(iOS 26.0, macOS 26.0, *) {
            glassEffect(.regular, in: .rect(cornerRadius: cornerRadius))
        } else {
            floatingBarBackground(cornerRadius: cornerRadius)
        }
    }

    /// A secondary action that floats over the content beside a filled one, such as the reader's "Read" state: a
    /// glass capsule with its label in the tint, and a bordered capsule before Liquid Glass.
    @ViewBuilder
    func floatingSecondaryButtonStyle() -> some View {
        if #available(iOS 26.0, macOS 26.0, *) {
            buttonStyle(.glass)
        } else {
            buttonStyle(.bordered)
        }
    }
}

extension View {
    /// A bar button that stands above the neutral ones without competing with the screen's filled action, such as
    /// the reader's study button: glass with a light wash of the accent and its label in the tint, and a bordered
    /// button in the tint before Liquid Glass.
    @ViewBuilder
    func tintedGlassButtonStyle() -> some View {
        if #available(iOS 26.0, macOS 26.0, *) {
            buttonStyle(.glass)
                .tint(Color.accentColor.opacity(GlassTint.fallbackOpacity))
                .foregroundStyle(Color.accentColor)
        } else {
            buttonStyle(.bordered)
                .tint(.accentColor)
        }
    }

    /// A card that is a button and stands out in the content, the one exception to glass staying on navigation and
    /// controls: glass with a light wash of the accent, and the wash alone before Liquid Glass.
    @ViewBuilder
    func tintedGlassCard(cornerRadius: CGFloat) -> some View {
        if #available(iOS 26.0, macOS 26.0, *) {
            glassEffect(
                .regular.tint(Color.accentColor.opacity(GlassTint.cardOpacity)).interactive(),
                in: .rect(cornerRadius: cornerRadius)
            )
        } else {
            background(Color.accentColor.opacity(GlassTint.fallbackOpacity), in: RoundedRectangle(cornerRadius: cornerRadius))
        }
    }
}

private enum GlassTint {
    /// Light enough for the card's label to keep its contrast in both appearances.
    static let cardOpacity = 0.22
    static let fallbackOpacity = 0.16
}

/// Keeps the bar items after it apart from the ones before, each on its own glass; nothing before Liquid Glass, whose
/// bars draw no glass to share.
struct GlassToolbarSpacer: ToolbarContent {
    let placement: ToolbarItemPlacement

    var body: some ToolbarContent {
        if #available(iOS 26.0, macOS 26.0, *) {
            ToolbarSpacer(.fixed, placement: placement)
        }
    }
}

enum BarSymbol {
    /// The overflow menu's symbol in a navigation bar or toolbar. Liquid Glass draws each bar item on its own glass
    /// capsule, which the circled ellipsis would outline twice.
    static var more: String {
        if #available(iOS 26.0, macOS 26.0, *) {
            "ellipsis"
        } else {
            "ellipsis.circle"
        }
    }

    /// The filter menu's symbol in a bar: filled while a filter is on. Its circle is the only filled variant the
    /// symbol has, so with Liquid Glass it shows only then, and the capsule outlines the plain lines otherwise.
    static func filter(isActive: Bool) -> String {
        if isActive {
            return "line.3.horizontal.decrease.circle.fill"
        }
        if #available(iOS 26.0, macOS 26.0, *) {
            return "line.3.horizontal.decrease"
        }
        return "line.3.horizontal.decrease.circle"
    }
}

enum GroupedCard {
    /// The card's fill: the grouped list's own row color on iOS, and the faint fill of a Mac panel, whose list rows
    /// sit on the window's background with no card to borrow a color from.
    static var background: Color {
        #if os(iOS)
        Color(uiColor: .secondarySystemGroupedBackground)
        #else
        Color.primary.opacity(0.05)
        #endif
    }

    /// A row's own fill inside the card. Opaque on iOS, where a context menu lifts the row by itself; clear on the
    /// Mac, where the card's translucent fill would add up.
    static var rowBackground: Color {
        #if os(iOS)
        background
        #else
        .clear
        #endif
    }

    /// The corner radius of a card drawn by hand beside the system's grouped lists, so both look alike: Liquid Glass
    /// rounds a list's sections more than the systems before it.
    static var cornerRadius: CGFloat {
        #if os(iOS)
        if #available(iOS 26.0, *) {
            26
        } else {
            10
        }
        #else
        10
        #endif
    }
}
