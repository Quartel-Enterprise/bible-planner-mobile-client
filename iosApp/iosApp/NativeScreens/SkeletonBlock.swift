import SwiftUI

/// A placeholder for content that is still loading: a filled shape of about the content's size, which pulses unless
/// Reduce Motion is on. Hidden from VoiceOver: the screen that shows it labels its loading state once.
struct SkeletonBlock: View {
    var height: CGFloat? = nil
    var cornerRadius: CGFloat = 8

    var body: some View {
        RoundedRectangle(cornerRadius: cornerRadius)
            .fill(.fill.tertiary)
            .frame(height: height)
            .skeletonPulse()
            .accessibilityHidden(true)
    }
}

/// A screen while its content loads: its skeleton blocks in a readable column on the grouped background, labelled once
/// for VoiceOver. The skeleton holds the loaded content's place, so a screen whose content pads differently or sits
/// on a sheet's own background says so.
struct SkeletonPage<Content: View>: View {
    let label: String
    let maxWidth: CGFloat
    let spacing: CGFloat
    var verticalPadding: CGFloat = 16
    /// False on a sheet, whose loaded content sits on the sheet's background.
    var hasGroupedBackground = true
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView {
            VStack(spacing: spacing) {
                content
            }
            .padding(.horizontal, 16)
            .padding(.vertical, verticalPadding)
            .frame(maxWidth: maxWidth)
            .frame(maxWidth: .infinity)
        }
        .scrollDisabled(true)
        .background(hasGroupedBackground ? Color(uiColor: .systemGroupedBackground) : Color.clear)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}

extension View {
    /// The slow pulse of a loading placeholder.
    func skeletonPulse() -> some View {
        modifier(SkeletonPulse())
    }
}

private struct SkeletonPulse: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isDimmed = false

    func body(content: Content) -> some View {
        content
            .opacity(isDimmed ? 0.45 : 1)
            .onAppear(perform: start)
            // A placeholder that leaves and comes back (a list row, a kept tab) starts its pulse again.
            .onDisappear(perform: stop)
            .onChange(of: reduceMotion) { _, reduceMotion in
                if reduceMotion {
                    stop()
                } else {
                    start()
                }
            }
    }

    private func start() {
        guard !reduceMotion else { return }
        withAnimation(.easeInOut(duration: 0.9).repeatForever(autoreverses: true)) {
            isDimmed = true
        }
    }

    private func stop() {
        // An animation that doesn't repeat replaces the one that does.
        withAnimation(.linear(duration: 0)) {
            isDimmed = false
        }
    }
}
