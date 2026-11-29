import Shared
import SwiftUI

/// What a dialog route shows while its ViewModel works, in place of the alert that started it.
struct DialogProgress: Equatable {
    let message: String
    /// The work finished: a checkmark replaces the spinner for the moment before the route closes.
    var isDone = false
}

/// The content of a dialog route presented with `NativePresentationStyle.dialog`: clear, so the screens below stay in
/// sight under the system alert the screen attaches, and a progress card over a dimmed screen while the work runs.
struct DialogLayer: View {
    private let cardMaxWidth: CGFloat = 280

    let progress: DialogProgress?

    var body: some View {
        ZStack {
            if let progress {
                Color.black.opacity(0.25)
                    .ignoresSafeArea()
                VStack(spacing: 16) {
                    if progress.isDone {
                        Image(systemName: "checkmark.circle.fill")
                            .font(.system(size: 44))
                            .foregroundStyle(Color.accentColor)
                            .accessibilityHidden(true)
                    } else {
                        ProgressView()
                            .controlSize(.large)
                    }
                    Text(progress.message)
                        .multilineTextAlignment(.center)
                }
                .padding(24)
                .frame(maxWidth: cardMaxWidth)
                .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                .padding(32)
                .accessibilityElement(children: .combine)
                .transition(.opacity.combined(with: .scale(scale: 0.95)))
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .animation(.default, value: progress)
        .onChange(of: progress?.message) { _, message in
            guard let message else { return }
            AccessibilityNotification.Announcement(message).post()
        }
    }
}

/// Tracks whether the user already answered a dialog's alert, so the alert stays closed while its ViewModel works or
/// closes the route, instead of SwiftUI showing it again on the next render. A new state from the ViewModel (a
/// failure going back to the confirmation) opens it again.
struct AlertAnswer {
    private(set) var isAnswered = false

    mutating func answer() {
        isAnswered = true
    }

    mutating func reopen() {
        isAnswered = false
    }
}

extension View {
    /// The system alert of a dialog route, shown once its clear layer is on screen: UIKit drops an alert presented
    /// from a controller that is still being presented.
    func dialogAlert<Actions: View, Message: View>(
        _ title: String,
        isPresented: Binding<Bool>,
        @ViewBuilder actions: () -> Actions,
        @ViewBuilder message: () -> Message
    ) -> some View {
        modifier(DialogAlertModifier(title: title, isPresented: isPresented, actions: actions(), message: message()))
    }
}

private struct DialogAlertModifier<Actions: View, Message: View>: ViewModifier {
    let title: String
    @Binding var isPresented: Bool
    let actions: Actions
    let message: Message

    /// Set by `NativeSheetPresenter` when the layer's presentation completes.
    @Environment(NativePresentation.self) private var presentation

    func body(content: Content) -> some View {
        content
            .alert(
                title,
                isPresented: Binding(
                    get: { presentation.isOnScreen && isPresented },
                    // Only the user closes it while the layer is on screen; the layer going away closes it too,
                    // which isn't an answer.
                    set: { isShown in
                        guard isShown || presentation.isOnScreen else { return }
                        isPresented = isShown
                    }
                )
            ) {
                actions
            } message: {
                message
            }
    }
}

/// Leaves a route at most once: a second tap on Done, or a swipe, while the sheet already slides away would pop the
/// screen below it.
final class RouteExit {
    private var hasLeft = false
    /// A close was asked for, which shuts out a later swap: replacing the top after the close popped this route would
    /// replace the screen below.
    private var isClosing = false

    /// Leaves through `navigate` (a swap for another route, or a blind pop) at most once, and never after a close.
    func leave(_ navigate: () -> Void) {
        guard !hasLeft, !isClosing else { return }
        hasLeft = true
        navigate()
    }

    /// Closes a shared sheet that closes itself without telling its ViewModel: pops `route` only while it is on top.
    /// It doesn't latch, since a second close is already a no-op for `navigateBackFrom`, and a close that found
    /// another route on top (one opened in the same frame) must still work once that route is gone.
    func leave(from route: any NavRoute) {
        guard !hasLeft else { return }
        isClosing = true
        NativeNavigator.shared.navigateBackFrom(route: route)
    }
}
