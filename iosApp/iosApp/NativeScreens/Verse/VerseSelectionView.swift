import Shared
import SwiftUI

/// The verse selection panel: highlight colors, the custom color picker, save, note, share and copy.
///
/// It is not modal, so the reader keeps taking taps that grow the selection: on narrow screens it covers only the
/// reader's bottom (Compose sizes its view to the height it reports), with a grabber to drag it away; on wide ones it
/// fills the pane beside the reader. Reads the in-app language once: the app language screen can't open while the
/// reader shows.
struct VerseSelectionView: View {
    let model: VerseSelectionScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = VerseText(localization: localization, bookNames: bookNames)
        Group {
            if let state = model.state {
                if model.isWide {
                    VerseSelectionWidePanel(state: state, strings: strings, onEvent: model.send)
                } else {
                    VerseSelectionNarrowPanel(
                        state: state,
                        strings: strings,
                        onEvent: model.send,
                        onHeightChange: model.reportPanelHeight
                    )
                }
            }
        }
        .environment(\.locale, localization.locale)
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let names = try? await NativeBookNames.shared.load() {
                bookNames = names
            }
        }
    }
}

/// The panel in the pane beside the reader: it fills the pane and scrolls when its content is taller.
private struct VerseSelectionWidePanel: View {
    let state: VerseSelectionUiState
    let strings: VerseText
    let onEvent: (any VerseSelectionUiEvent) -> Void

    var body: some View {
        ScrollView {
            VerseSelectionPanelContent(state: state, strings: strings, onEvent: onEvent, onClose: {
                onEvent(VerseSelectionUiEventOnClearSelectionClick.shared)
            })
        }
        .scrollBounceBehavior(.basedOnSize)
        .background(Color(uiColor: .systemBackground))
    }
}

/// The panel over the reader's bottom: it slides in, follows a drag on its grabber and slides away before closing.
private struct VerseSelectionNarrowPanel: View {
    private let cornerRadius: CGFloat = 28
    private let handleAreaHeight: CGFloat = 20
    private let dismissHeightFraction: CGFloat = 0.4
    private let dismissPredictedDistance: CGFloat = 240

    let state: VerseSelectionUiState
    let strings: VerseText
    let onEvent: (any VerseSelectionUiEvent) -> Void
    let onHeightChange: (CGFloat) -> Void

    @State private var contentHeight: CGFloat = 0
    @State private var dragOffset: CGFloat = 0
    @State private var isEntered = false
    @State private var isClosing = false

    var body: some View {
        GeometryReader { proxy in
            let bottomInset = proxy.safeAreaInsets.bottom
            let panelHeight = handleAreaHeight + contentHeight + bottomInset
            // Compose caps the view at 90% of the screen, so a tall panel shows less than its full height.
            let visibleHeight = min(panelHeight, proxy.size.height + bottomInset)
            VStack(spacing: 0) {
                grabber
                    .frame(height: handleAreaHeight)
                    .frame(maxWidth: .infinity)
                    .contentShape(Rectangle())
                    .gesture(dragGesture(panelHeight: visibleHeight))
                ScrollView {
                    VerseSelectionPanelContent(state: state, strings: strings, onEvent: onEvent, onClose: {
                        close(panelHeight: visibleHeight)
                    })
                    .onGeometryChange(for: CGFloat.self) { geometry in
                        geometry.size.height
                    } action: { height in
                        contentHeight = height
                    }
                }
                .scrollBounceBehavior(.basedOnSize)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .background(
                UnevenRoundedRectangle(topLeadingRadius: cornerRadius, topTrailingRadius: cornerRadius)
                    .fill(Color(uiColor: .systemBackground))
                    .shadow(color: .black.opacity(0.15), radius: 8, y: -2)
                    .ignoresSafeArea(edges: .bottom)
            )
            .offset(y: isEntered ? dragOffset : max(panelHeight, proxy.size.height))
            .onChange(of: contentHeight > 0 ? panelHeight : 0, initial: true) { _, height in
                guard height > 0 else { return }
                onHeightChange(height)
                guard !isEntered else { return }
                withAnimation(.snappy) {
                    isEntered = true
                }
            }
        }
    }

    private var grabber: some View {
        Capsule()
            .fill(Color(uiColor: .tertiaryLabel))
            .frame(width: 36, height: 5)
            .accessibilityHidden(true)
    }

    private func dragGesture(panelHeight: CGFloat) -> some Gesture {
        DragGesture()
            .onChanged { value in
                guard !isClosing else { return }
                dragOffset = max(0, value.translation.height)
            }
            .onEnded { value in
                guard !isClosing else { return }
                let isDismissed = value.translation.height > panelHeight * dismissHeightFraction ||
                    value.predictedEndTranslation.height > panelHeight + dismissPredictedDistance
                if isDismissed {
                    close(panelHeight: panelHeight)
                } else {
                    withAnimation(.snappy) {
                        dragOffset = 0
                    }
                }
            }
    }

    /// Slides the panel away first: the route pops only once it is out of sight, as the Compose panel does.
    private func close(panelHeight: CGFloat) {
        guard !isClosing else { return }
        isClosing = true
        withAnimation(.easeIn(duration: 0.2)) {
            dragOffset = panelHeight
        } completion: {
            onEvent(VerseSelectionUiEventOnClearSelectionClick.shared)
        }
    }
}

/// What both layouts show: the reference with a close button, the colors, the custom color picker and the actions.
private struct VerseSelectionPanelContent: View {
    let state: VerseSelectionUiState
    let strings: VerseText
    let onEvent: (any VerseSelectionUiEvent) -> Void
    let onClose: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            header
            HighlightPaletteView(state: state, strings: strings, onEvent: onEvent)
            if !state.customColors.isEmpty {
                Text(strings.text("custom_color_hint"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            if let picker = state.customColorPicker {
                CustomHighlightColorPicker(picker: picker, strings: strings, onEvent: onEvent)
            }
            SelectionActionsRow(state: state, strings: strings, onEvent: onEvent)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
    }

    /// The reference sits in the middle of the panel, not of the room the close button leaves.
    private var header: some View {
        ZStack {
            Text(strings.reference(state))
                .font(.subheadline.weight(.semibold))
                .multilineTextAlignment(.center)
                .padding(.horizontal, 44)
                .accessibilityAddTraits(.isHeader)
            HStack {
                Spacer()
                Button(action: onClose) {
                    Image(systemName: "xmark.circle.fill")
                        .font(.title2)
                        .symbolRenderingMode(.hierarchical)
                        .foregroundStyle(.secondary)
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("close"))
            }
        }
        .frame(maxWidth: .infinity)
    }
}
