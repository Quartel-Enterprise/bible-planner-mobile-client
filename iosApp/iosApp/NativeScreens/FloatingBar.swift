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
