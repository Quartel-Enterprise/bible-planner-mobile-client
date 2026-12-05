import Shared
import SwiftUI

/// The AI study chat: the thread with its streamed answers, the composer, and the conversation history in a sheet.
struct ChatView: View {
    let model: ChatScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ChatText(localization: localization)
        Group {
            if let state = model.state {
                ChatThreadView(model: model, state: state, strings: strings)
            } else {
                ChatSkeleton(label: strings.text("loading"))
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(ChatLayout.background)
        .inlineNavigationTitle()
        .toolbar { toolbarContent(strings: strings) }
        .sheet(isPresented: historyBinding) {
            if let history = model.state?.history {
                ChatHistoryView(model: model, history: history, strings: strings)
                    .environment(\.locale, localization.locale)
            }
        }
        .environment(\.locale, localization.locale)
    }

    @ToolbarContentBuilder
    private func toolbarContent(strings: ChatText) -> some ToolbarContent {
        ToolbarItem(placement: .leadingBar) {
            Button {
                model.navigateBack()
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        ToolbarItem(placement: .principal) {
            Text(strings.text("title"))
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
        }
        ToolbarItemGroup(placement: .trailingBar) {
            Button {
                model.send(ChatUiEventOnNewConversationClick.shared)
            } label: {
                Image(systemName: "square.and.pencil")
            }
            .accessibilityLabel(strings.text("new_conversation"))
            Button {
                model.send(ChatUiEventOnHistoryClick.shared)
            } label: {
                Image(systemName: "clock.arrow.circlepath")
            }
            .accessibilityLabel(strings.text("conversations"))
        }
    }

    private var historyBinding: Binding<Bool> {
        Binding(
            get: { model.state?.history.isOpen == true },
            set: { isShowing in
                // Only a swipe down closes the sheet by itself; picking a conversation closes it through the state.
                if !isShowing, model.state?.history.isOpen == true {
                    model.send(ChatUiEventOnHistoryDismiss.shared)
                }
            }
        )
    }
}

/// The thread between the context pill and the composer. It follows the end of the thread while an answer streams,
/// until the user drags it: reaching the end again takes hold again, so an answer being written never pulls the list
/// from under someone reading above.
private struct ChatThreadView: View {
    let model: ChatScreenModel
    let state: ChatUiState
    let strings: ChatText

    @State private var position = ScrollPosition(idType: String.self)
    @State private var isFollowing = true
    @State private var isAtEnd = true

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                ChatContextPill(contextLabel: state.contextLabel, strings: strings)
                ChatBubble(text: strings.welcome(contextLabel: state.contextLabel), isFromUser: false, isStreaming: false)
                ForEach(state.messages, id: \.id) { message in
                    if message.isFailed {
                        failureCard(.offline)
                    } else {
                        ChatBubble(text: message.text, isFromUser: message.isFromUser, isStreaming: message.isStreaming)
                    }
                }
                if let question = state.visiblePendingQuestion {
                    ChatBubble(text: question, isFromUser: true, isStreaming: false)
                }
                if state.isThinking {
                    ChatThinkingRow(strings: strings)
                }
                if let failure = state.failure, let kind = ChatFailureKind(failure) {
                    failureCard(kind)
                }
                if state.showInitialSuggestions {
                    ChatSuggestionList(suggestions: state.suggestions, strings: strings, onEvent: model.send)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            .frame(maxWidth: ChatLayout.contentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .scrollPosition($position)
        .defaultScrollAnchor(.bottom, for: .initialOffset)
        .scrollDismissesKeyboard(.interactively)
        .onScrollGeometryChange(for: ChatScrollMetrics.self, of: ChatScrollMetrics.init) { old, new in
            isAtEnd = new.isAtEnd
            if new.contentHeight != old.contentHeight, isFollowing, state.isAnswering {
                position.scrollTo(edge: .bottom)
            }
        }
        .onScrollPhaseChange { oldPhase, phase in
            switch phase {
            case .tracking, .interacting: isFollowing = false
            // Only a scroll the user drove decides; an animated scroll to the end that the streamed answer outgrew
            // must not release a thread the user never touched.
            case .idle where oldPhase != .animating: isFollowing = isAtEnd
            default: break
            }
        }
        .onChange(of: state.isAnswering) { _, isAnswering in
            if isAnswering { isFollowing = true }
        }
        .onChange(of: state.messages.first?.id) { oldId, _ in
            // The server's echo of a new conversation's first question opens no other conversation, and must not pull
            // back to the end a user who scrolled up while it is answered.
            if oldId == nil, state.isAnswering { return }
            // Another conversation opened: it starts at its end, like the thread the screen opened with.
            isFollowing = true
            position.scrollTo(edge: .bottom)
        }
        .onChange(of: model.scrollRequestCount) { _, _ in
            guard isFollowing else { return }
            withAnimation { position.scrollTo(edge: .bottom) }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            ChatComposer(model: model, state: state, strings: strings)
                .onGeometryChange(for: CGFloat.self) { proxy in
                    proxy.size.height + proxy.safeAreaInsets.bottom
                } action: { height in
                    model.reportComposerHeight(height)
                }
        }
    }

    private func failureCard(_ kind: ChatFailureKind) -> some View {
        ChatFailureCard(kind: kind, cooldownSeconds: Int(state.cooldownSeconds), strings: strings) {
            model.send(ChatUiEventOnRetryClick.shared)
        }
    }
}

/// What the thread needs of its scroll view: whether it shows the end, and the content's height, which grows as an
/// answer streams.
private struct ChatScrollMetrics: Equatable {
    /// How far from the end still counts as the end, so a rounding gap doesn't release the thread.
    private static let endTolerance: CGFloat = 24

    let contentHeight: CGFloat
    let isAtEnd: Bool

    init(_ geometry: ScrollGeometry) {
        contentHeight = geometry.contentSize.height
        let endOffset = geometry.contentSize.height + geometry.contentInsets.bottom - geometry.containerSize.height
        isAtEnd = geometry.contentOffset.y >= endOffset - Self.endTolerance
    }
}

enum ChatLayout {
    /// The thread and the composer stay readable on an iPad or a wide window instead of spanning it.
    static let contentMaxWidth: CGFloat = 680
    static let bubbleCornerRadius: CGFloat = 18
    /// The grouped background, which the assistant's bubbles and the cards stand out from.
    static var background: Color {
        Color(uiColor: .systemGroupedBackground)
    }
}

/// Which reading the chat knows about, or that it answers about any reading: a neutral pill at the top of the thread.
private struct ChatContextPill: View {
    let contextLabel: String?
    let strings: ChatText

    var body: some View {
        Label(strings.contextPill(contextLabel: contextLabel), systemImage: contextLabel != nil ? "bolt" : "book")
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(.fill.tertiary, in: Capsule())
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// The chat while its first state loads: the context pill, a few bubbles from either side and the field, labelled
/// once for VoiceOver.
private struct ChatSkeleton: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            SkeletonBlock(height: 30, cornerRadius: 15)
                .frame(width: 260)
            SkeletonBlock(height: 84, cornerRadius: ChatLayout.bubbleCornerRadius)
                .padding(.trailing, 40)
            SkeletonBlock(height: 44, cornerRadius: ChatLayout.bubbleCornerRadius)
                .frame(width: 220)
                .frame(maxWidth: .infinity, alignment: .trailing)
            SkeletonBlock(height: 132, cornerRadius: ChatLayout.bubbleCornerRadius)
                .padding(.trailing, 40)
            Spacer(minLength: 0)
            SkeletonBlock(height: 44, cornerRadius: 22)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
        .frame(maxWidth: ChatLayout.contentMaxWidth)
        .frame(maxWidth: .infinity)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}
