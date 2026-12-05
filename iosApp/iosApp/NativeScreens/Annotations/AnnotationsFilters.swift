import Shared
import SwiftUI

/// The filters over the list: the type, the book and the period menus, the highlight colors and the button that clears
/// them all.
///
/// SwiftUI's `Menu` doesn't report opening or closing, so the menus send only the option the user picks.
struct AnnotationsFilterSection: View {
    let content: AnnotationsContentUiModel
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    var body: some View {
        let isAnyColorSelected = content.colorFilters.contains { $0.isSelected }
        Section {
            Picker(strings.text("type_all"), selection: typeBinding) {
                ForEach(content.typeFilters, id: \.self) { filter in
                    Text(strings.typeTitle(filter.type))
                        .tag(filter.type.name)
                }
            }
            .pickerStyle(.segmented)
            .labelsHidden()
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    bookMenu
                    periodMenu
                    Divider()
                        .frame(height: 22)
                    ForEach(content.colorFilters, id: \.self) { filter in
                        ColorFilterToggle(
                            filter: filter,
                            isAnyColorSelected: isAnyColorSelected,
                            label: strings.colorFilterLabel(filter.color)
                        ) {
                            onEvent(AnnotationsUiEventOnColorFilterClick(color: filter.color))
                        }
                    }
                    if content.hasActiveFilters {
                        Button(strings.text("clear_filters")) {
                            onEvent(AnnotationsUiEventOnClearFiltersClick.shared)
                        }
                        .buttonStyle(.borderless)
                    }
                }
                .padding(.vertical, 2)
            }
        }
    }

    private var bookMenu: some View {
        Menu {
            ForEach(content.bookFilters, id: \.self) { filter in
                optionButton(
                    title: strings.counted(strings.bookTitle(filter.bookId), filter.count),
                    isSelected: filter.isSelected
                ) {
                    onEvent(AnnotationsUiEventOnBookSelected(bookId: filter.bookId))
                }
            }
        } label: {
            Label(strings.bookMenuTitle(content), systemImage: "book")
        }
        .filterMenuStyle(isActive: content.selectedBookId != nil)
    }

    private var periodMenu: some View {
        Menu {
            ForEach(content.periodFilters, id: \.self) { filter in
                optionButton(title: strings.periodOption(filter, content: content), isSelected: filter.isSelected) {
                    onEvent(AnnotationsUiEventOnPeriodSelected(period: filter.period))
                }
            }
        } label: {
            Label(strings.periodTitle(content.selectedPeriod, content: content, isMenuLabel: true), systemImage: "calendar")
        }
        .filterMenuStyle(isActive: AnnotationPeriodKind(content.selectedPeriod) != .any)
    }

    private func optionButton(title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            if isSelected {
                Label(title, systemImage: "checkmark")
            } else {
                Text(title)
            }
        }
    }

    /// The segment of the selected type; picking another sends it, and the ViewModel keeps the one selected.
    private var typeBinding: Binding<String> {
        Binding(
            get: { content.typeFilters.first { $0.isSelected }?.type.name ?? "" },
            set: { name in
                guard let filter = content.typeFilters.first(where: { $0.type.name == name }) else { return }
                onEvent(AnnotationsUiEventOnTypeFilterClick(type: filter.type))
            }
        )
    }
}

/// The filters as a column beside the list on a wide screen: the types, the highlight colors, the periods and the
/// books, each as a list of its options with how many passages it has, and the button that clears them all. It sends
/// the same events as the menus of the narrow layout.
struct AnnotationsFilterColumn: View {
    let content: AnnotationsContentUiModel
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    var body: some View {
        let isAnyColorSelected = content.colorFilters.contains { $0.isSelected }
        // The options keep their identity by what they filter, not by their count or selection, so picking one
        // updates it in place and VoiceOver's focus stays on it.
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 2) {
                ForEach(content.typeFilters, id: \.type.name) { filter in
                    option(strings.typeTitle(filter.type), count: filter.count, isSelected: filter.isSelected) {
                        onEvent(AnnotationsUiEventOnTypeFilterClick(type: filter.type))
                    }
                }
                header(strings.text("filter_color"))
                StudyFlowLayout(spacing: 2).callAsFunction {
                    ForEach(content.colorFilters, id: \.color.key) { filter in
                        ColorFilterToggle(
                            filter: filter,
                            isAnyColorSelected: isAnyColorSelected,
                            label: strings.colorFilterLabel(filter.color)
                        ) {
                            onEvent(AnnotationsUiEventOnColorFilterClick(color: filter.color))
                        }
                    }
                }
                .padding(.horizontal, 8)
                header(strings.text("filter_period"))
                ForEach(content.periodFilters, id: \.period.name) { filter in
                    option(
                        strings.periodTitle(filter.period, content: content, isMenuLabel: false),
                        count: strings.periodCount(filter, content: content),
                        isSelected: filter.isSelected
                    ) {
                        onEvent(AnnotationsUiEventOnPeriodSelected(period: filter.period))
                    }
                }
                header(strings.text("filter_book"))
                ForEach(content.bookFilters, id: \.bookId?.name) { filter in
                    option(strings.bookTitle(filter.bookId), count: filter.count, isSelected: filter.isSelected) {
                        onEvent(AnnotationsUiEventOnBookSelected(bookId: filter.bookId))
                    }
                }
                if content.hasActiveFilters {
                    Button(strings.text("clear_all_filters")) {
                        onEvent(AnnotationsUiEventOnClearFiltersClick.shared)
                    }
                    .buttonStyle(.borderless)
                    .padding(.horizontal, 12)
                    .padding(.top, 12)
                }
            }
            .padding(.leading, 16)
            .padding(.trailing, 4)
            .padding(.vertical, 12)
        }
    }

    private func header(_ title: String) -> some View {
        Text(title)
            .font(.footnote.bold())
            .foregroundStyle(.secondary)
            .padding(.horizontal, 12)
            .padding(.top, 16)
            .padding(.bottom, 4)
            .accessibilityAddTraits(.isHeader)
    }

    /// An option of a filter: selected in a neutral fill with its title in the tint, never filled with it.
    private func option(_ title: String, count: Int32?, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Text(title)
                    .fontWeight(isSelected ? .semibold : .regular)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if let count {
                    Text(Int(count), format: .number)
                        .foregroundStyle(isSelected ? Color.accentColor : Color.secondary)
                        .monospacedDigit()
                }
            }
            .font(.subheadline)
            .foregroundStyle(isSelected ? Color.accentColor : Color.primary)
            .padding(.horizontal, 12)
            .frame(minHeight: 36)
            .background(
                isSelected ? Color.primary.opacity(0.1) : Color.clear,
                in: RoundedRectangle(cornerRadius: 12, style: .continuous)
            )
            .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

private extension View {
    /// A capsule button for a filter menu: neutral, and a light wash of the accent with its label in the tint while
    /// its filter is on. Never filled: on this screen the strong colors are the highlights, which are content.
    func filterMenuStyle(isActive: Bool) -> some View {
        menuStyle(.button)
            .buttonStyle(.bordered)
            .tint(isActive ? Color.accentColor : Color.primary)
            .buttonBorderShape(.capsule)
            .controlSize(.small)
    }
}

/// A highlight color to filter by: faded when nothing has it or another color is selected, ringed when selected.
private struct ColorFilterToggle: View {
    private let emptyOpacity = 0.25
    private let unselectedOpacity = 0.45

    let filter: ColorFilterUiModel
    let isAnyColorSelected: Bool
    let label: String
    let action: () -> Void

    var body: some View {
        let swatch = ReadHighlight.swatch(filter.color)
        Button(action: action) {
            Circle()
                .fill(swatch)
                .frame(width: 26, height: 26)
                .overlay {
                    if filter.isSelected {
                        Image(systemName: "checkmark")
                            .font(.caption.bold())
                            .foregroundStyle(Color.black.opacity(0.65))
                    }
                }
                .padding(filter.isSelected ? 4 : 0)
                .overlay {
                    if filter.isSelected {
                        Circle().stroke(swatch, lineWidth: 2)
                    }
                }
                .opacity(opacity)
                .frame(width: 34, height: 34)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityAddTraits(filter.isSelected ? .isSelected : [])
    }

    private var opacity: Double {
        if filter.isSelected { return 1 }
        if filter.count == 0 { return emptyOpacity }
        return isAnyColorSelected ? unselectedOpacity : 1
    }
}

/// The custom period: the first and the last day, up to today.
struct AnnotationsRangePicker: View {
    let strings: AnnotationsText
    let onEvent: (AnnotationsUiEvent) -> Void

    private let today: Date
    @State private var start: Date
    @State private var end: Date

    init(
        customRange: AnnotationDateRange?,
        todayIsoDate: String,
        strings: AnnotationsText,
        onEvent: @escaping (AnnotationsUiEvent) -> Void
    ) {
        self.strings = strings
        self.onEvent = onEvent
        let today = PlanDate(kotlinIsoDate: todayIsoDate)?.date ?? Date()
        self.today = today
        let start = customRange.flatMap { PlanDate(kotlinIsoDate: $0.start.description) }?.date ?? today
        _start = State(initialValue: min(start, today))
        let end = customRange.flatMap { PlanDate(kotlinIsoDate: $0.end.description) }?.date ?? today
        _end = State(initialValue: min(max(end, start), today))
    }

    var body: some View {
        NavigationStack {
            Form {
                DatePicker(strings.text("range_start"), selection: $start, in: ...today, displayedComponents: .date)
                DatePicker(strings.text("range_end"), selection: $end, in: start...today, displayedComponents: .date)
            }
            .navigationTitle(strings.text("period_custom"))
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("cancel")) {
                        onEvent(AnnotationsUiEventOnCustomRangeDismiss.shared)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("apply_range")) {
                        onEvent(
                            AnnotationsUiEventOnCustomRangeApply(
                                startUtcMillis: DayPickerDates.utcMillis(localDate: start),
                                endUtcMillis: KotlinLong(longLong: DayPickerDates.utcMillis(localDate: end))
                            )
                        )
                    }
                }
            }
            .onChange(of: start) { _, newStart in
                if end < newStart { end = newStart }
            }
        }
        .environment(\.locale, strings.locale)
        .presentationDetents([.medium, .large])
    }
}
