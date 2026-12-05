import SwiftUI

/// The close button a floating bar ends with (the root's snackbar, the reader's day completion banner, the background
/// study card): a small xmark
/// with a 44 point target.
struct FloatingBarCloseButton: View {
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "xmark")
                .font(.footnote.weight(.semibold))
                .foregroundStyle(.secondary)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

extension View {
    /// The rounded material a floating bar sits on over the screen, with a soft shadow and a hairline border.
    func floatingBarBackground(cornerRadius: CGFloat) -> some View {
        floatingBarBackground(in: RoundedRectangle(cornerRadius: cornerRadius))
    }

    /// The fade controls float over at the bottom of scrolling content, in place of a bar: clear at its top and `color`
    /// from `opaqueFrom` down to the screen's edge. It takes the taps beside the controls, as a bar would, so they
    /// don't reach content hidden under it.
    func bottomFadeBackground(_ color: Color, opaqueFrom location: CGFloat = 1) -> some View {
        background {
            LinearGradient(
                stops: [.init(color: color.opacity(0), location: 0), .init(color: color, location: location)],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea(edges: .bottom)
        }
    }

    /// The floating bars' material in any shape, such as the capsule of a floating control before Liquid Glass.
    func floatingBarBackground<S: InsettableShape>(in shape: S) -> some View {
        background(
            shape
                .fill(.regularMaterial)
                .shadow(color: .black.opacity(0.18), radius: 10, y: 4)
        )
        .overlay(shape.strokeBorder(Color(uiColor: .separator).opacity(0.5), lineWidth: 0.5))
    }
}

extension View {
    /// The hairline a chip is outlined with, in any shape, which is also the shape that takes its taps: a row of
    /// chips never competes with the cards around it.
    func hairlineOutline<S: InsettableShape>(in shape: S) -> some View {
        overlay(shape.strokeBorder(Color(uiColor: .separator)))
            .contentShape(shape)
    }
}
