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
                // On a failure the references show without their book instead of the screen failing.
                do {
                    bookNames = try await NativeBookNames.shared.load()
                } catch {
                    dlog("Failed to load the book names: \(error)", tag: "ANNOTATIONS")
                }
            }
    }
}

private struct AnnotationsContent: View {
    let model: AnnotationsScreenModel
    let strings: AnnotationsText

    #if os(iOS)
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    #else
    @State private var isWideWindow = false
    #endif
    /// A Mac window has no size class: it lays out as a regular width, like an iPad, once wider than 700 points.
    private var isRegularWidth: Bool {
        #if os(iOS)
        horizontalSizeClass == .regular
        #else
        isWideWindow
        #endif
    }

    /// Whether the screen is wide enough for the filters beside the list, not its width, so a resize that doesn't
    /// cross the threshold doesn't redraw the screen.
    @State private var isWideEnoughForFilterColumn = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif

    /// The filters stand in a column beside the list from 840 points, and on an iPhone on its side, where they would
    /// otherwise take most of a short screen above the list.
    private var showsFilterColumn: Bool {
        #if os(iOS)
        isWideEnoughForFilterColumn || verticalSizeClass == .compact
        #else
        isWideEnoughForFilterColumn
        #endif
    }

    /// The removal the user already answered, so the alert doesn't come back before the ViewModel closes it.
    @State private var answeredRemovalKey: String?
    /// The removal alert's last title, kept while the alert animates away after its removal is answered.
    @State private var removalTitle = ""
    /// Whether the search field is active, set at once by SwiftUI and kept in step with the ViewModel's `isSearchOpen`,
    /// which only comes back with the next state.
    @State private var isSearchPresented = false

    var body: some View {
        Group {
            if let content = model.content {
                if content.totalCount == 0 {
                    AnnotationsEmptyView(otherVersions: content.otherVersions, strings: strings, onEvent: model.send)
                } else {
                    // The list keeps its place whether or not the column shows, so crossing the threshold (a rotation,
                    // a resize) keeps its scroll position and the search field instead of building a new list.
                    HStack(alignment: .top, spacing: 0) {
                        if showsFilterColumn {
                            AnnotationsFilterColumn(content: content, strings: strings, onEvent: model.send)
                                .frame(width: AnnotationsLayout.filterColumnWidth)
                        }
                        list(content: content)
                    }
                    .background(showsFilterColumn ? Color(uiColor: .systemGroupedBackground) : Color.clear)
                }
            } else {
                AnnotationsSkeleton(label: strings.text("loading"))
            }
        }
        .onGeometryChange(for: Bool.self) { $0.size.width >= AnnotationsLayout.filterColumnMinWidth } action: {
            isWideEnoughForFilterColumn = $0
        }
        #if os(macOS)
        .readsRegularWidth($isWideWindow)
        #endif
        .navigationTitle(strings.text("title"))
        .inlineNavigationTitle()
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
        .onChange(of: currentRemovalTitle, initial: true) { _, title in
            if !title.isEmpty { removalTitle = title }
        }
        .onChange(of: model.state?.isSearchOpen == true, initial: true) { _, isOpen in
            isSearchPresented = isOpen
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
            if !showsFilterColumn {
                AnnotationsFilterSection(content: content, strings: strings, onEvent: model.send)
            }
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
                ForEach(content.groups, id: \.sectionKey) { group in
                    Section(strings.groupTitle(group.label)) {
                        ForEach(group.items, id: \.key) { item in
                            AnnotationRow(
                                item: item,
                                isWide: isRegularWidth,
                                strings: strings,
                                onEvent: model.send
                            )
                        }
                    }
                }
            }
        }
        .groupedList()
        .readableColumn(maxWidth: AnnotationsLayout.listMaxWidth, isEnabled: showsFilterColumn)
        .searchable(
            text: Binding(get: { model.searchText }, set: model.editSearch),
            isPresented: searchPresentedBinding,
            placement: .alwaysShown,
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
        ToolbarItem(placement: .leadingBar) {
            Button {
                model.send(AnnotationsUiEventOnBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        ToolbarItem(placement: .trailingBar) {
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

    private var currentRemovalTitle: String {
        guard let item = pendingRemoval else { return "" }
        return strings.format("remove_title", strings.reference(item.passage))
    }

    private var removalBinding: Binding<Bool> {
        Binding(
            get: { pendingRemoval != nil },
            set: { isShowing in
                // The alert's buttons answer it before it closes, which already hides it here; anything else that
                // closes it cancels the removal, so the ViewModel doesn't keep it pending.
                if !isShowing, let item = pendingRemoval {
                    answeredRemovalKey = item.key
                    model.send(AnnotationsUiEventOnRemoveCancel.shared)
                }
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
            get: { isSearchPresented },
            set: { isPresented in
                guard isPresented != isSearchPresented else { return }
                isSearchPresented = isPresented
                if isPresented {
                    model.send(AnnotationsUiEventOnSearchClick.shared)
                } else {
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

private extension AnnotationGroupUiModel {
    /// The group's period, which stays the same while its items change, so its section keeps its identity.
    var sectionKey: String {
        if label is AnnotationGroupLabelToday {
            return "today"
        }
        if label is AnnotationGroupLabelYesterday {
            return "yesterday"
        }
        guard let month = label as? AnnotationGroupLabelMonthOfYear else { return "" }
        return "month-\(month.month.ordinal)-\(month.year?.intValue ?? 0)"
    }
}

/// The list while it loads: the type filter, the filter chips and a few passages, labelled once for VoiceOver.
private struct AnnotationsSkeleton: View {
    let label: String

    var body: some View {
        SkeletonPage(label: label, maxWidth: 700, spacing: 16) {
            SkeletonBlock(height: 32)
            HStack(spacing: 8) {
                // Indexed: the widths repeat, and a ForEach's identifiers must be unique.
                ForEach(Array(([96, 120, 34, 34, 34] as [CGFloat]).enumerated()), id: \.offset) { _, width in
                    SkeletonBlock(height: 30, cornerRadius: 15)
                        .frame(width: width)
                }
                Spacer(minLength: 0)
            }
            ForEach(0..<4, id: \.self) { _ in
                SkeletonBlock(height: 92, cornerRadius: GroupedCard.cornerRadius)
            }
        }
    }
}

enum AnnotationsLayout {
    /// From this width the filters stand beside the list, as on Android.
    static let filterColumnMinWidth: CGFloat = 840
    static let filterColumnWidth: CGFloat = 240
    /// Beside the filters the list keeps a readable column instead of the room that is left.
    static let listMaxWidth: CGFloat = 680
}
