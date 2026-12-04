import Shared
import SwiftUI

/// The Plans tab: the plan order, today's reading, the plan's progress and its weeks.
struct ReadingPlanView: View {
    let model: ReadingPlanScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = ReadingPlanText(localization: localization, bookNames: bookNames)
        ReadingPlanContent(state: model.state, strings: strings, onEvent: model.send)
            .navigationTitle(strings.text("title"))
            .alert(Text(strings.text("no_progress_to_delete")), isPresented: noProgressAlertBinding) {}
            .environment(\.locale, localization.locale)
            .task(id: localization.languageTag) {
                // Runs on the main actor, which Kotlin suspend functions called from Swift require.
                if let names = try? await NativeBookNames.shared.load() {
                    bookNames = names
                }
            }
            .followingAppLanguage($localization)
    }

    private var noProgressAlertBinding: Binding<Bool> {
        Binding(
            get: { model.isShowingNoProgressAlert },
            set: { isShowing in model.isShowingNoProgressAlert = isShowing }
        )
    }
}

/// The ids `scrollTo` targets; visibility tracking has its own, finer ids in `ReadingPlanRowVisibility`.
private enum RowID {
    static func week(_ weekNumber: Int32) -> String {
        "week_\(weekNumber)"
    }
}

private struct ReadingPlanContent: View {
    /// Keeps the overview column readable beside the weeks on an iPad.
    private let overviewMaxWidth: CGFloat = 440
    let state: (any ReadingPlanUiState)?
    let strings: ReadingPlanText
    let onEvent: (ReadingPlanUiEvent) -> Void

    #if os(iOS)
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #else
    @State private var isWideWindow = false
    #endif
    @StateObject private var rowVisibility = ReadingPlanRowVisibility()
    @State private var screenWidth: CGFloat = 0
    /// The room at the end of a list for its last row to scroll clear of the floating shortcut, which grows with the
    /// text size.
    @ScaledMetric(relativeTo: .subheadline) private var floatingShortcutRoom: CGFloat = 64

    private var loaded: ReadingPlanUiStateLoaded? {
        state as? ReadingPlanUiStateLoaded
    }

    /// An iPhone on its side: too short to stack the overview over the weeks, whatever its width class.
    private var isShort: Bool {
        #if os(iOS)
        verticalSizeClass == .compact
        #else
        false
        #endif
    }

    /// The overview beside the weeks. A Mac window has no size class: it lays out as a regular width, like an iPad,
    /// once wider than 700 points.
    private var isSplit: Bool {
        #if os(iOS)
        horizontalSizeClass == .regular || isShort
        #else
        isWideWindow
        #endif
    }

    /// An iPhone names the tab in its tab bar, so the navigation bar holds the plan order where a title would be. An
    /// iPad's bar holds the tabs themselves and a Mac's toolbar the window's title, so there the order opens the
    /// overview.
    private var showsOrderInBar: Bool {
        #if os(iOS)
        !isSplit || isShort
        #else
        false
        #endif
    }

    /// The shortcut to the active day is a bar button where the bar has room for it, and floats above the tab bar on
    /// an iPhone.
    private var showsShortcutInBar: Bool {
        #if os(iOS)
        isSplit && !isShort
        #else
        true
        #endif
    }

    /// The two orders don't fit as segments beside the bar's button on the narrowest screens (an iPhone with Display
    /// Zoom), where they become a menu, as the picker does in the list when its segments don't fit.
    private var isBarTooNarrowForSegments: Bool {
        screenWidth > 0 && screenWidth < 360
    }

    private var floatingShortcutMode: PlanModeKind? {
        guard !showsShortcutInBar, let loaded, !loaded.isActiveRowVisible else { return nil }
        let mode = PlanModeKind(loaded.planStatus.mode)
        // A finished plan has no active day to go to.
        return strings.shortcutTitle(mode) == nil ? nil : mode
    }

    var body: some View {
        ScrollViewReader { proxy in
            lists
                #if os(macOS)
                .readsRegularWidth($isWideWindow)
                #endif
                .onChange(of: state?.scrollToWeekNumber ?? 0, initial: true) { _, weekNumber in
                    scrollToWeek(weekNumber, proxy: proxy)
                }
                .onChange(of: activeRow, initial: true) { _, activeRow in
                    rowVisibility.update(activeRow: activeRow)
                }
                .onChange(of: rowVisibility.isActiveRowVisible) { _, isVisible in
                    if let state, isVisible != state.isActiveRowVisible {
                        onEvent(ReadingPlanUiEventOnActiveRowVisibilityChange(isActiveRowVisible: isVisible))
                    }
                }
        }
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { screenWidth = $0 }
        .toolbar { toolbarContent }
        #if os(iOS)
        // Why: removing the title also removes a principal item, which stands in the title's place.
        .toolbar(removing: showsOrderInBar ? nil : .title)
        #endif
    }

    private var lists: some View {
        Group {
            if isSplit {
                HStack(spacing: 0) {
                    List { overviewSections }
                        .frame(maxWidth: overviewMaxWidth)
                    List { weekSections }
                        .withFloatingShortcut(room: floatingShortcutMode == nil ? 0 : floatingShortcutRoom) {
                            floatingShortcut
                        }
                }
            } else {
                List {
                    overviewSections
                    weekSections
                }
                .withFloatingShortcut(room: floatingShortcutMode == nil ? 0 : floatingShortcutRoom) {
                    floatingShortcut
                }
            }
        }
        .groupedList()
        .compactListSections(isShort)
        .animation(.snappy, value: floatingShortcutMode)
    }

    // MARK: Overview

    @ViewBuilder
    private var overviewSections: some View {
        let layout = ReadingPlanRowVisibility.Layout(isSplit: isSplit)
        if !showsOrderInBar, let state {
            Section {
                planOrderPicker(state: state)
                    .adaptiveSegmentedPickerStyle()
            }
        }
        if let loaded {
            Section {
                ReadingPlanHeroCard(status: loaded.planStatus, strings: strings, isCompact: isShort, onEvent: onEvent)
                    .onAppear { rowVisibility.setRowVisible(ReadingPlanRowVisibility.heroRowID, true, layout: layout) }
                    .onDisappear { rowVisibility.setRowVisible(ReadingPlanRowVisibility.heroRowID, false, layout: layout) }
                    .cardListRow()
            }
            if isShort {
                Section {
                    ReadingPlanProgressRow(state: loaded, strings: strings, isCompact: true)
                        .cardListRow()
                }
            } else {
                Section(strings.text("progress_title")) {
                    ReadingPlanProgressRow(state: loaded, strings: strings, isCompact: false)
                        .cardListRow()
                }
            }
        } else {
            ReadingPlanOverviewSkeleton(label: strings.text("loading"), isCompact: isShort)
        }
    }

    private func planOrderPicker(state: any ReadingPlanUiState) -> some View {
        let selectedPlan = state.selectedReadingPlan
        let selection = Binding<ReadingPlanType>(
            get: { selectedPlan },
            set: { plan in
                if plan != selectedPlan {
                    onEvent(ReadingPlanUiEventOnPlanClick(type: plan))
                }
            }
        )
        return Picker(strings.text("plan_order"), selection: selection) {
            ForEach(ReadingPlanType.entries, id: \.self) { plan in
                Text(strings.planTypeTitle(plan))
                    .tag(plan)
            }
        }
    }

    // MARK: Weeks

    @ViewBuilder
    private var weekSections: some View {
        if let loaded {
            let layout = ReadingPlanRowVisibility.Layout(isSplit: isSplit)
            let isBehind = PlanModeKind(loaded.planStatus.mode) == .behind
            ForEach(ReadingPlanWeekSection.build(from: loaded)) { section in
                Section(strings.sectionTitle(section.group, isBehind: isBehind)) {
                    ForEach(section.weeks, id: \.weekPlan.number) { week in
                        ReadingPlanWeekRow(
                            week: week,
                            flashTargetGlobalIndex: loaded.flashTargetGlobalIndex,
                            strings: strings,
                            onEvent: onEvent,
                            rowID: RowID.week(week.weekPlan.number),
                            onRowVisibilityChange: { row, isVisible in
                                let rowID = ReadingPlanRowVisibility.weekRowID(
                                    section: section.id,
                                    weekNumber: week.weekPlan.number,
                                    row: row
                                )
                                rowVisibility.setRowVisible(rowID, isVisible, layout: layout)
                            }
                        )
                    }
                    if let totalWeeks = section.totalWeeks {
                        showMoreButton(section: section, totalWeeks: totalWeeks, state: loaded)
                    }
                }
            }
        } else {
            ReadingPlanWeeksSkeleton()
        }
    }

    private func showMoreButton(
        section: ReadingPlanWeekSection,
        totalWeeks: Int,
        state: ReadingPlanUiStateLoaded
    ) -> some View {
        let isExpanded = section.group == .completed ? state.completedExpanded : state.upcomingExpanded
        let title = isExpanded
            ? strings.text("see_less")
            : strings.format("see_more_weeks", max(totalWeeks - section.weeks.count, 0))
        return Button {
            onEvent(toggleEvent(for: section.group))
        } label: {
            Label(title, systemImage: isExpanded ? "chevron.up" : "chevron.down")
        }
        .buttonStyle(.borderless)
    }

    private func toggleEvent(for group: WeekGroupKind) -> ReadingPlanUiEvent {
        if group == .completed {
            return ReadingPlanUiEventOnToggleCompletedExpanded.shared
        }
        return ReadingPlanUiEventOnToggleUpcomingExpanded.shared
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        if showsOrderInBar, let state {
            ToolbarItem(placement: .principal) {
                // Why: `ViewThatFits` finds no fitting option in a bar, which offers its items no size, and draws
                // nothing, so the screen's own width picks the style. The bar doesn't grow with Dynamic Type.
                if isBarTooNarrowForSegments {
                    planOrderPicker(state: state)
                        .pickerStyle(.menu)
                } else {
                    planOrderPicker(state: state)
                        .pickerStyle(.segmented)
                }
            }
        }
        if state != nil {
            ToolbarItemGroup(placement: .trailingBar) {
                if showsShortcutInBar, let loaded, !loaded.isActiveRowVisible {
                    activeDayShortcut(mode: PlanModeKind(loaded.planStatus.mode))
                }
                Menu {
                    ForEach(OverflowOption.entries, id: \.self) { option in
                        overflowButton(option: option)
                    }
                } label: {
                    Label(strings.text("more_options"), systemImage: BarSymbol.more)
                }
            }
        }
    }

    @ViewBuilder
    private func activeDayShortcut(mode: PlanModeKind) -> some View {
        if let title = strings.shortcutTitle(mode) {
            Button {
                onEvent(ReadingPlanUiEventOnGoToActiveRowClick.shared)
            } label: {
                Label(title, systemImage: strings.shortcutSymbol(mode))
            }
        }
    }

    /// The shortcut as a glass control above the tab bar, where the thumb reaches it and the bar keeps the plan order.
    @ViewBuilder
    private var floatingShortcut: some View {
        if let mode = floatingShortcutMode {
            AboveRootBottomOverlay {
                activeDayShortcut(mode: mode)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.tint)
                    .floatingGlassButtonStyle()
            }
            .transition(.opacity.combined(with: .move(edge: .bottom)))
        }
    }

    @ViewBuilder
    private func overflowButton(option: OverflowOption) -> some View {
        if let kind = OverflowOptionKind(option) {
            Button(role: kind == .deleteProgress ? .destructive : nil) {
                onEvent(ReadingPlanUiEventOnOverflowOptionClick(option: option))
            } label: {
                Label(strings.overflowTitle(kind), systemImage: strings.overflowSymbol(kind))
            }
        }
    }

    // MARK: Scrolling

    private var activeRow: ReadingPlanRowVisibility.ActiveRow {
        ReadingPlanRowVisibility.ActiveRow(
            isLoaded: loaded != nil,
            activeWeekNumber: loaded?.planStatus.nextDay?.weekNumber,
            countsHero: !isSplit,
            layout: ReadingPlanRowVisibility.Layout(isSplit: isSplit)
        )
    }

    private func scrollToWeek(_ weekNumber: Int32, proxy: ScrollViewProxy) {
        guard weekNumber > 0, let state, loaded != nil else { return }
        // The first load's automatic scroll keeps today's reading in view when it shares the list with the weeks.
        let scrolls = !(state.scrollToWeekIsAutomatic && !isSplit)
        // Next turn of the main queue, so the list has the week the same state just expanded.
        DispatchQueue.main.async {
            if scrolls {
                withAnimation {
                    proxy.scrollTo(RowID.week(weekNumber), anchor: .top)
                }
            }
            onEvent(ReadingPlanUiEventOnScrollToWeekCompleted.shared)
        }
    }
}

private extension View {
    /// Floats the shortcut over the end of the list it scrolls, with `room` for the last row to scroll clear of it.
    func withFloatingShortcut(room: CGFloat, @ViewBuilder _ shortcut: () -> some View) -> some View {
        let shortcut = shortcut()
        return contentMargins(.bottom, room, for: .scrollContent)
            .overlay(alignment: .bottom) { shortcut }
    }
}

/// Keeps a floating control above the root's snackbar and background study card. It reads their room itself, so a
/// change of it redraws only the control, not the lists and their week sections around it.
private struct AboveRootBottomOverlay<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        let height = RootBottomOverlay.shared.height
        content
            .padding(.bottom, 8 + height)
            .animation(.snappy, value: height)
    }
}

/// One group of weeks, built from the shared `buildReadingPlanWeekItems` so the grouping and the collapsed limit
/// stay the same on every platform.
struct ReadingPlanWeekSection: Identifiable {
    let group: WeekGroupKind
    var weeks: [WeekPlanPresentationModel]
    /// Set when the group has more weeks than it shows collapsed, so it gets a show more or less button.
    var totalWeeks: Int?

    var id: String {
        group.rawValue
    }

    static func build(from state: ReadingPlanUiStateLoaded) -> [ReadingPlanWeekSection] {
        var sections: [ReadingPlanWeekSection] = []
        for item in ReadingPlanListItemsKt.buildReadingPlanWeekItems(state: state) {
            if let header = item as? ReadingPlanListItemSectionHeader {
                sections.append(ReadingPlanWeekSection(group: WeekGroupKind(header.group), weeks: [], totalWeeks: nil))
            } else if let week = item as? ReadingPlanListItemWeek, !sections.isEmpty {
                sections[sections.count - 1].weeks.append(week.week)
            } else if let showMore = item as? ReadingPlanListItemShowMore, !sections.isEmpty {
                sections[sections.count - 1].totalWeeks = Int(showMore.totalWeeks)
            }
        }
        return sections
    }
}
