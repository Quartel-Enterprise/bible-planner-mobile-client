import Shared
import SwiftUI

/// The app's versions by tab (the latest, the ones coming, the past ones), each with its changes, opening its GitHub
/// release when tapped.
struct ReleaseNotesView: View {
    let model: ReleaseNotesScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ReleaseNotesText(localization: localization)
        ReleaseNotesContentView(state: model.state, strings: strings, onEvent: model.send)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color(uiColor: .systemGroupedBackground))
            .navigationTitle(strings.text("title"))
            .largeNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .leadingBar) {
                    Button {
                        model.send(ReleaseNotesUiEventOnBackClicked.shared)
                    } label: {
                        Image(systemName: "chevron.backward")
                    }
                    .accessibilityLabel(strings.text("back"))
                }
                ToolbarItem(placement: .trailingBar) {
                    Button {
                        model.send(ReleaseNotesUiEventOnGithubAllReleasesClicked.shared)
                    } label: {
                        Image(systemName: "arrow.up.right.square")
                    }
                    .accessibilityLabel(strings.text("view_all_github"))
                }
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}

private struct ReleaseNotesContentView: View {
    /// Same cap as the Compose `ResponsiveColumn`, so cards don't stretch across an iPad.
    private let maxContentWidth: CGFloat = 800

    let state: (any ReleaseNotesUiState)?
    let strings: ReleaseNotesText
    let onEvent: (any ReleaseNotesUiEvent) -> Void

    var body: some View {
        if let success = state as? ReleaseNotesUiStateSuccess {
            ScrollView {
                LazyVStack(spacing: 16) {
                    tabPicker(success)
                    ForEach(success.toVisibleNotes(), id: \.note.version) { visible in
                        ReleaseNoteCard(note: visible, strings: strings) {
                            onEvent(ReleaseNotesUiEventOnGithubVersionClicked(version: visible.note.version))
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
                .frame(maxWidth: maxContentWidth)
                .frame(maxWidth: .infinity)
            }
        } else if state is ReleaseNotesUiStateError {
            ContentUnavailableView {
                Label(strings.text("title"), systemImage: "exclamationmark.triangle")
            } description: {
                Text(strings.text("error_loading"))
            }
        } else {
            SkeletonPage(label: strings.text("loading"), maxWidth: maxContentWidth, spacing: 16, verticalPadding: 8) {
                SkeletonBlock(height: 32)
                SkeletonBlock(height: 220, cornerRadius: GroupedCard.cornerRadius)
                SkeletonBlock(height: 160, cornerRadius: GroupedCard.cornerRadius)
            }
        }
    }

    @ViewBuilder
    private func tabPicker(_ state: ReleaseNotesUiStateSuccess) -> some View {
        let tabs = state.availableTabs
        // Same fallback as the Compose tab row: with no selected tab among them, the first one shows as selected.
        if let selectedTab = tabs.first(where: { $0 == state.currentTab }) ?? tabs.first {
            let selection = Binding<ReleaseNotesTab>(
                get: { selectedTab },
                set: { tab in onEvent(ReleaseNotesUiEventOnTabSelected(tab: tab)) }
            )
            Picker(strings.text("title"), selection: selection) {
                ForEach(tabs, id: \.self) { tab in
                    Text(strings.tabTitle(tab)).tag(tab)
                }
            }
            .pickerStyle(.segmented)
            .labelsHidden()
        }
    }
}
