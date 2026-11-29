import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the chat's ViewModel for the screen's lifetime, follows its state and actions, and owns the text of the
/// composer and the history search.
@Observable
final class ChatScreenModel {
    private(set) var state: ChatUiState? = nil
    /// What the composer shows; see `syncInput`.
    private(set) var input = ""
    /// What the history search field shows.
    private(set) var historyQuery = ""
    /// Bumped by `ChatUiAction.ScrollToBottom`, so the thread scrolls to its end when it follows it.
    private(set) var scrollRequestCount = 0

    @ObservationIgnored private let connection: ViewModelConnection<ChatViewModel>
    @ObservationIgnored private let host: NativeBottomOverlayHost
    @ObservationIgnored private var reportedComposerHeight: CGFloat?
    @ObservationIgnored private let routeExit = RouteExit()
    /// Text sent to the ViewModel, so a state that arrives late never overwrites newer keystrokes.
    @ObservationIgnored private var inputEchoes = PendingEchoes()
    @ObservationIgnored private var queryEchoes = PendingEchoes()

    init(route: ChatNavRoute, host: NativeBottomOverlayHost) {
        self.host = host
        connection = ViewModelConnection { try NativeViewModels.shared.createChat(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in
                    if action is ChatUiActionScrollToBottom { self?.scrollRequestCount += 1 }
                },
            ]
        }
    }

    func send(_ event: any ChatUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// Leaves the chat once: a second tap on back while the screen slides away would pop the screen below it.
    func navigateBack() {
        routeExit.leave { NativeNavigator.shared.navigateBack() }
    }

    /// The composer's height in points, measured from the window's bottom edge, so the shared snackbars stay above it.
    func reportComposerHeight(_ height: CGFloat) {
        guard height != reportedComposerHeight else { return }
        reportedComposerHeight = height
        host.onHeightChange(heightPoints: Double(height))
    }

    func editInput(_ text: String) {
        guard text != input else { return }
        input = text
        inputEchoes.append(text)
        send(ChatUiEventOnInputChanged(text: text))
    }

    func editHistoryQuery(_ query: String) {
        guard query != historyQuery else { return }
        historyQuery = query
        queryEchoes.append(query)
        send(ChatUiEventOnHistoryQueryChanged(query: query))
    }

    /// Ends the screen: stops watching and clears the ViewModel, which saves a draft still waiting for its debounce.
    func clear() {
        connection.clear()
    }

    /// Both fields keep what the user types: values the ViewModel echoes back are skipped, and any other value (the
    /// input cleared by a send, a draft restored from another device) replaces the field's text.
    private func receive(_ state: ChatUiState) {
        self.state = state
        if let replacement = inputEchoes.replacement(for: state.input, fieldText: input) {
            input = replacement
        }
        if let replacement = queryEchoes.replacement(for: state.history.query, fieldText: historyQuery) {
            historyQuery = replacement
        }
    }
}

/// Hosts the SwiftUI chat in place of the shared Chat entry; Compose disposes it when the entry leaves the back stack.
final class SwiftUIChatScreen: NativeScreen {
    let viewController: UIViewController
    private let model: ChatScreenModel

    init(route: ChatNavRoute, host: NativeBottomOverlayHost) {
        let model = ChatScreenModel(route: route, host: host)
        self.model = model
        let hostingController = UIHostingController(rootView: ChatView(model: model))
        // A SwiftUI NavigationStack inside the Compose interop view gets a zero leading layout margin,
        // which pins the title to the screen edge; a UIKit navigation controller does not.
        viewController = UINavigationController(rootViewController: hostingController)
    }

    func dispose() {
        model.clear()
    }
}
