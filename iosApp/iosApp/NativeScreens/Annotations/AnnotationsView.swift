import Shared
import SwiftUI

/// The annotations screen: every highlight, saved passage and note of the selected Bible version, grouped by day or
/// month, with search, filters and each one's actions.
struct AnnotationsView: View {
    let model: AnnotationsScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = AnnotationsText(localization: localization, bookNames: bookNames)
        AnnotationsContent(model: model, strings: strings)
            .environment(\.locale, localization.locale)
            .task {
                // Runs on the main actor, which Kotlin suspend functions called from Swift require.
                if let names = try? await NativeBookNames.shared.load() {
                    bookNames = names
                }
            }
    }
}

private struct AnnotationsContent: View {
    let model: AnnotationsScreenModel
    let strings: AnnotationsText

    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    /// The removal the user already answered, so the alert doesn't come back before the ViewModel closes it.
    @State private var answeredRemovalKey: String?

    var body: some View {
        Group {
            if let content = model.content {
                if content.totalCount == 0 {
                    AnnotationsEmptyView(otherVersions: content.otherVersions, strings: strings, onEvent: model.send)
                } else {
                    list(content: content)
                }
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .navigationTitle(strings.text("title"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { toolbarContent }
        .alert(removalTitle, isPresented: removalBinding, presenting: pendingRemoval) { item in
            Button(strings.text("remove"), role: .destructive) {
                answeredRemovalKey = item.key
                model.send(AnnotationsUiEventOnRemoveConfirm(item: item))
            }
            Button(strings.text("cancel"), role: .cancel) {
                answeredRemovalKey = item.key
                model.send(AnnotationsUiEventOnRemoveCancel.shared)
            }
        } message: { _ in
            Text(strings.text("remove_body"))
        }
        .onChange(of: model.state?.pendingRemoval == nil) { _, isClosed in
            if isClosed { answeredRemovalKey = nil }
        }
        .sheet(isPresented: rangePickerBinding) {
            if let content = model.content {
                AnnotationsRangePicker(
                    customRange: content.customRange,
                    todayIsoDate: content.today.description,
                    strings: strings,
                    onEvent: model.send
                )
            }
        }
    }

    private func list(content: AnnotationsContentUiModel) -> some View {
        List {
            AnnotationsFilterSection(content: content, strings: strings, onEvent: model.send)
            if content.shownCount == 0 {
                noResults
            } else {
                if !content.otherVersions.isEmpty {
                    Section {
                        OtherVersionRows(
                            otherVersions: content.otherVersions,
                            isEmptyState: false,
                            strings: strings,
                            onEvent: model.send
                        )
                    }
                }
                ForEach(Array(content.groups.enumerated()), id: \.offset) { _, group in
                    Section(strings.groupTitle(group.label)) {
                        ForEach(group.items, id: \.key) { item in
                            AnnotationRow(
                                item: item,
                                isWide: horizontalSizeClass == .regular,
                                strings: strings,
                                onEvent: model.send
                            )
                        }
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .searchable(
            text: Binding(get: { model.searchText }, set: model.editSearch),
            isPresented: searchPresentedBinding,
            placement: .navigationBarDrawer(displayMode: .always),
            prompt: Text(strings.text("search_hint"))
        )
    }

    private var noResults: some View {
        let query = model.searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        return ContentUnavailableView {
            Label(
                query.isEmpty ? strings.text("no_results_title") : strings.format("no_results_query", query),
                systemImage: query.isEmpty ? "line.3.horizontal.decrease.circle" : "magnifyingglass"
            )
        } description: {
            Text(strings.text(query.isEmpty ? "no_results_filters_hint" : "no_results_query_hint"))
        } actions: {
            Button(strings.text("no_results_clear")) {
                model.send(AnnotationsUiEventOnClearFiltersClick.shared)
            }
        }
        .listRowBackground(Color.clear)
    }

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button {
                model.send(AnnotationsUiEventOnBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        ToolbarItem(placement: .topBarTrailing) {
            if let shownCount = model.content?.shownCount, shownCount > 0 {
                Text(strings.itemCount(shownCount))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .contentTransition(.numericText())
            }
        }
    }

    // MARK: Bindings

    private var pendingRemoval: AnnotationItemUiModel? {
        guard let item = model.state?.pendingRemoval, item.key != answeredRemovalKey else { return nil }
        return item
    }

    private var removalTitle: String {
        guard let item = pendingRemoval else { return "" }
        return strings.format("remove_title", strings.reference(item.passage))
    }

    private var removalBinding: Binding<Bool> {
        Binding(
            get: { pendingRemoval != nil },
            set: { isShowing in
                // The alert's buttons answer it themselves; this only keeps it closed until the ViewModel catches up.
                if !isShowing, let item = pendingRemoval { answeredRemovalKey = item.key }
            }
        )
    }

    private var rangePickerBinding: Binding<Bool> {
        Binding(
            get: { model.state?.isCustomRangePickerOpen == true },
            set: { isShowing in
                // Only a swipe down closes the sheet by itself; its buttons send their own events.
                if !isShowing, model.state?.isCustomRangePickerOpen == true {
                    model.send(AnnotationsUiEventOnCustomRangeDismiss.shared)
                }
            }
        )
    }

    private var searchPresentedBinding: Binding<Bool> {
        Binding(
            get: { model.state?.isSearchOpen == true },
            set: { isPresented in
                let isOpen = model.state?.isSearchOpen == true
                if isPresented, !isOpen {
                    model.send(AnnotationsUiEventOnSearchClick.shared)
                } else if !isPresented, isOpen {
                    model.send(AnnotationsUiEventOnSearchCloseClick.shared)
                }
            }
        )
    }
}

/// Nothing marked in this version: what to do, and the other versions that have marks.
private struct AnnotationsEmptyView: View {
    let otherVersions: [OtherVersionAnnotationsUiModel]
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    var body: some View {
        let hasOtherVersions = !otherVersions.isEmpty
        ContentUnavailableView {
            Label(
                strings.text(hasOtherVersions ? "other_versions_empty_title" : "empty_title"),
                systemImage: "highlighter"
            )
        } description: {
            Text(strings.text(hasOtherVersions ? "other_versions_empty_body" : "empty_body"))
        } actions: {
            if hasOtherVersions {
                VStack(spacing: 12) {
                    OtherVersionRows(otherVersions: otherVersions, isEmptyState: true, strings: strings, onEvent: onEvent)
                }
                .frame(maxWidth: 420)
            }
        }
    }
}

/// The other Bible versions that have marks, each with the button that switches to it.
private struct OtherVersionRows: View {
    let otherVersions: [OtherVersionAnnotationsUiModel]
    let isEmptyState: Bool
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    var body: some View {
        ForEach(otherVersions, id: \.bibleVersionId) { otherVersion in
            HStack(spacing: 8) {
                Text(strings.otherVersionCount(otherVersion))
                    .font(.subheadline)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button(strings.format("other_version_use", otherVersion.versionAbbreviation)) {
                    onEvent(
                        AnnotationsUiEventOnUseVersionClick(
                            bibleVersionId: otherVersion.bibleVersionId,
                            isEmptyState: isEmptyState
                        )
                    )
                }
                .buttonStyle(.bordered)
            }
        }
    }
}
