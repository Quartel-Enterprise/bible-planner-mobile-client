import SwiftUI

/// Dims the text around a band a few lines tall, which follows the reader's eye; only the band's grip and close
/// button take touches, so the verses under the dimmed area stay tappable.
struct ReadingRulerOverlay: View {
    /// Where the band starts: just below the top of the text, which this overlay starts at (the navigation bar is
    /// above it), so the band never opens hidden under the bar.
    private static let initialBandOffset: CGFloat = 24
    private static let bandExtraHeight: CGFloat = 14
    private static let scrimOpacity = 0.45

    let lineHeight: CGFloat
    let lines: Int
    let strings: ReadText
    let onDismiss: () -> Void

    @State private var bandOffset = Self.initialBandOffset
    @State private var dragStartOffset: CGFloat?

    var body: some View {
        GeometryReader { proxy in
            let bandHeight = lineHeight * CGFloat(lines) + Self.bandExtraHeight
            let maxOffset = max(0, proxy.size.height - bandHeight)
            let offset = min(max(bandOffset, 0), maxOffset)
            ZStack(alignment: .top) {
                VStack(spacing: 0) {
                    scrim.frame(height: offset)
                    Color.clear.frame(height: bandHeight)
                    scrim
                }
                .allowsHitTesting(false)
                .accessibilityHidden(true)
                HStack {
                    grip(offset: offset, maxOffset: maxOffset)
                    Spacer()
                    dismissButton
                }
                .frame(height: bandHeight)
                .offset(y: offset)
            }
        }
    }

    private var scrim: some View {
        Color.black.opacity(Self.scrimOpacity)
    }

    private func grip(offset: CGFloat, maxOffset: CGFloat) -> some View {
        RoundedRectangle(cornerRadius: 7)
            .fill(Color.accentColor)
            .frame(width: 22, height: 26)
            .overlay {
                VStack(spacing: 3) {
                    Capsule().frame(width: 10, height: 1.5)
                    Capsule().frame(width: 10, height: 1.5)
                }
                .foregroundStyle(.white)
            }
            .shadow(radius: 2, y: 1)
            .frame(width: 44, height: 44)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let start = dragStartOffset ?? offset
                        dragStartOffset = start
                        bandOffset = min(max(start + value.translation.height, 0), maxOffset)
                    }
                    .onEnded { _ in
                        dragStartOffset = nil
                    }
            )
            .accessibilityElement()
            .accessibilityLabel(strings.text("reading_ruler"))
            .accessibilityHint(strings.text("reading_ruler_hint"))
            .accessibilityAdjustableAction { direction in
                switch direction {
                case .increment: bandOffset = max(offset - lineHeight, 0)
                case .decrement: bandOffset = min(offset + lineHeight, maxOffset)
                @unknown default: break
                }
            }
    }

    private var dismissButton: some View {
        Button(action: onDismiss) {
            Image(systemName: "xmark")
                .font(.system(size: 10, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: 20, height: 20)
                .background(Color.accentColor, in: Circle())
                .shadow(radius: 2, y: 1)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(strings.text("dismiss_ruler"))
    }
}
