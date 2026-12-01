import Observation
import Shared
import SwiftUI
import UIKit

/// The root's snackbar: shows the messages every screen sends to `AppSnackbarController` one at a time, each for a few
/// seconds, as the Compose root's `SnackbarHost` does. It tells the root whether its view is hosted and how tall it is,
/// so the root gives the view only that room and the screens below keep their taps.
@Observable
final class NativeRootSnackbarModel {
    struct Shown: Equatable {
        let id: Int
        let text: String
        let isDismissible: Bool
    }

    /// Material's short duration, which the Compose root uses for every message.
    private static let duration: Duration = .seconds(4)
    /// Longer with VoiceOver, which reads the message aloud first.
    private static let voiceOverDuration: Duration = .seconds(10)
    /// How long the bar takes to slide away before the next message or before the root drops its view.
    private static let exitDuration: Duration = .milliseconds(350)

    private(set) var shown: Shown?

    /// Whether the root hosts the view: while a message shows and while it slides away.
    @ObservationIgnored private(set) var isHosted = false
    /// The bar's height in points, kept while it slides away.
    @ObservationIgnored private(set) var height: CGFloat = 0
    /// Runs when `isHosted` or `height` changes, so the root lays the view out again.
    @ObservationIgnored var onLayoutChange: (() -> Void)?

    @ObservationIgnored private var queue: [NativeSnackbarMessage] = []
    @ObservationIgnored private var nextId = 0
    @ObservationIgnored private var timer: Task<Void, Never>?

    func enqueue(_ message: NativeSnackbarMessage) {
        queue.append(message)
        if !isHosted {
            showNext()
        }
    }

    func reportHeight(_ height: CGFloat) {
        guard height > 0, height != self.height else { return }
        self.height = height
        onLayoutChange?()
    }

    /// The close button or a swipe down: the bar leaves at once and the next message follows.
    func dismiss() {
        guard shown != nil else { return }
        timer?.cancel()
        hideCurrent()
    }

    func clear() {
        timer?.cancel()
        timer = nil
        queue = []
    }

    private func showNext() {
        guard !queue.isEmpty else {
            isHosted = false
            height = 0
            onLayoutChange?()
            return
        }
        let message = queue.removeFirst()
        nextId += 1
        isHosted = true
        onLayoutChange?()
        shown = Shown(id: nextId, text: message.text, isDismissible: message.isDismissible)
        AccessibilityNotification.Announcement(message.text).post()
        let duration = UIAccessibility.isVoiceOverRunning ? Self.voiceOverDuration : Self.duration
        timer = Task { @MainActor [weak self] in
            try? await Task.sleep(for: duration)
            guard !Task.isCancelled else { return }
            self?.hideCurrent()
        }
    }

    private func hideCurrent() {
        shown = nil
        timer = Task { @MainActor [weak self] in
            try? await Task.sleep(for: Self.exitDuration)
            guard !Task.isCancelled else { return }
            self?.showNext()
        }
    }
}

/// Draws the root's snackbar at the bottom of the room the root gives it: a short message on a material bar, with a
/// close button for the messages that offer one, which a swipe down dismisses too.
struct NativeRootSnackbarView: View {
    let model: NativeRootSnackbarModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        VStack(spacing: 0) {
            if let shown = model.shown {
                SnackbarBar(shown: shown, strings: NativeRootText(localization: localization), onDismiss: model.dismiss)
                    .fixedSize(horizontal: false, vertical: true)
                    .onGeometryChange(for: CGFloat.self) { proxy in
                        proxy.size.height
                    } action: { height in
                        model.reportHeight(height)
                    }
                    .id(shown.id)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
        .animation(.snappy, value: model.shown)
        .ignoresSafeArea()
        .onChange(of: model.shown?.id) { _, id in
            // A message read on another screen follows a language changed meanwhile.
            if id != nil {
                localization = NativeLocalization.current()
            }
        }
    }
}

private struct SnackbarBar: View {
    let shown: NativeRootSnackbarModel.Shown
    let strings: NativeRootText
    let onDismiss: () -> Void

    var body: some View {
        HStack(spacing: 4) {
            Text(shown.text)
                .font(.subheadline)
                .foregroundStyle(.primary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, 14)
            if shown.isDismissible {
                Button(action: onDismiss) {
                    Image(systemName: "xmark")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .frame(width: 44, height: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("snackbar_dismiss"))
            }
        }
        .padding(.leading, 16)
        .padding(.trailing, shown.isDismissible ? 4 : 16)
        .background(
            RoundedRectangle(cornerRadius: 14)
                .fill(.regularMaterial)
                .shadow(color: .black.opacity(0.18), radius: 10, y: 4)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .strokeBorder(Color(.separator).opacity(0.5), lineWidth: 0.5)
        )
        .gesture(
            DragGesture(minimumDistance: 12).onEnded { value in
                if value.translation.height > 20 {
                    onDismiss()
                }
            }
        )
        .accessibilityElement(children: .contain)
    }
}
