import Shared
import SwiftUI

/// A reading plan day: its passages and their read state, the day's read state and date, and its notes.
struct DayView: View {
    let model: DayScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = DayText(localization: localization, bookNames: bookNames)
        DayContent(model: model, strings: strings)
            .alert(alertTitle(strings), isPresented: alertBinding) {
                Button(strings.text("ok"), role: .cancel) {}
            }
            .environment(\.locale, localization.locale)
            .task {
                // Runs on the main actor, which Kotlin suspend functions called from Swift require.
                if let names = try? await NativeBookNames.shared.load() {
                    bookNames = names
                }
            }
    }

    private func alertTitle(_ strings: DayText) -> String {
        model.alert.map(strings.alertText) ?? ""
    }

    private var alertBinding: Binding<Bool> {
        Binding(
            get: { model.alert != nil },
            set: { isShowing in
                if !isShowing { model.alert = nil }
            }
        )
    }
}

private struct DayContent: View {
    let model: DayScreenModel
    let strings: DayText

    /// The study card's text, in the same in-app language as the day's.
    private var studyStrings: StudyText {
        StudyText(localization: strings.localization, bookNames: [:])
    }

    @FocusState private var isNotesFocused: Bool

    var body: some View {
        Group {
            if let loaded = model.state as? DayUiStateLoaded {
                list(loaded: loaded)
                    .navigationTitle(strings.format("day_title", Int(loaded.dayIndex)))
            } else {
                DaySkeleton(label: strings.text("loading"), isWide: model.isWide)
            }
        }
        .inlineNavigationTitle()
        .toolbar { toolbarContent }
        .onChange(of: model.focusClearCount) {
            isNotesFocused = false
        }
        .onChange(of: isNotesFocused) { _, isFocused in
            if isFocused {
                model.send(DayUiEventOnNotesFocus.shared)
            }
        }
    }

    private func list(loaded: DayUiStateLoaded) -> some View {
        List {
            summarySection(loaded: loaded)
            if !model.isWide {
                // On wide screens the study opens in the panel beside this one instead.
                DayStudyCardSection(model: model.studyCard, strings: studyStrings)
            }
            passagesSection(loaded: loaded)
            if loaded.day.isRead {
                completedDateSection(loaded: loaded)
            }
            notesSection
        }
        .groupedList()
        .readableColumn(maxWidth: dayMaxWidth)
        .scrollDismissesKeyboard(.interactively)
        .animation(.default, value: loaded.day.isRead)
        .sheet(isPresented: pickerBinding(loaded: loaded)) {
            if let picker = DayPickerKind(loaded.datePickerUiState.visiblePicker) {
                DayReadDateSheet(
                    picker: picker,
                    datePicker: loaded.datePickerUiState,
                    strings: strings,
                    onEvent: model.send
                )
            }
        }
    }

    // MARK: Sections

    private func summarySection(loaded: DayUiStateLoaded) -> some View {
        Section {
            VStack(alignment: .leading, spacing: 2) {
                Text(strings.format("week_title", Int(loaded.weekNumber)))
                Text(
                    strings.format(
                        "passages_progress",
                        Int(loaded.completedPassagesCount),
                        Int(loaded.totalPassagesCount)
                    )
                )
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .contentTransition(.numericText())
                .animation(.default, value: loaded.completedPassagesCount)
                ProgressView(
                    value: Double(loaded.completedPassagesCount),
                    total: Double(max(loaded.totalPassagesCount, 1))
                )
                .padding(.top, 6)
            }
            .padding(.vertical, 4)
            .accessibilityElement(children: .combine)
            if let plannedDate = strings.plannedDateText(loaded.day) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(strings.text("planned_read_date"))
                    Text(plannedDate)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                .accessibilityElement(children: .combine)
            }
        }
    }

    private func passagesSection(loaded: DayUiStateLoaded) -> some View {
        Section(strings.text("passages_section")) {
            ForEach(Array(loaded.passageRows.enumerated()), id: \.offset) { _, row in
                DayPassageRowView(row: row, strings: strings, onEvent: model.send)
            }
            #if os(iOS)
            // The Mac keeps this action in the window's toolbar.
            markReadButton(loaded: loaded)
            #endif
        }
    }

    private func completedDateSection(loaded: DayUiStateLoaded) -> some View {
        Section(strings.text("completed_date")) {
            // The whole row opens the picker; "Edit" only names the action.
            Button {
                model.send(DayUiEventOnEditDateClick.shared)
            } label: {
                HStack {
                    Label {
                        Text(strings.readDateText(loaded.formattedReadDate))
                            .foregroundStyle(.primary)
                    } icon: {
                        Image(systemName: "calendar")
                    }
                    Spacer(minLength: 8)
                    Text(strings.text("edit"))
                        .font(.subheadline)
                        .foregroundStyle(.tint)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 5)
                        .background(.fill.tertiary, in: Capsule())
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint(strings.text("edit_completed_date"))
        }
    }

    private var notesSection: some View {
        Section {
            TextField(
                strings.text("notes"),
                text: Binding(get: { model.notes }, set: model.editNotes),
                prompt: Text(strings.text("notes_placeholder")),
                axis: .vertical
            )
            .lineLimit(4...)
            .focused($isNotesFocused)
        } header: {
            HStack {
                Text(strings.text("notes"))
                Spacer()
                // Neutral: only the alert's confirming button is red.
                Button {
                    model.send(DayUiEventOnNotesClear.shared)
                } label: {
                    Image(systemName: "trash")
                }
                .buttonStyle(.borderless)
                .foregroundStyle(.secondary)
                .accessibilityLabel(strings.text("clear_notes"))
            }
        }
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .leadingBar) {
            Button {
                model.send(DayUiEventOnBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        #if os(macOS)
        if let loaded = model.state as? DayUiStateLoaded {
            ToolbarItemGroup(placement: .trailingBar) {
                askAiButton
                    .labelStyle(.titleAndIcon)
                markReadButton(loaded: loaded)
            }
        }
        #else
        if model.state is DayUiStateLoaded {
            ToolbarItem(placement: .trailingBar) {
                askAiButton
            }
        }
        #endif
    }

    private var askAiButton: some View {
        Button {
            model.send(DayUiEventOnAskAiClick.shared)
        } label: {
            Label(strings.text("ask_ai"), systemImage: "sparkles")
        }
    }

    /// The day's read toggle: the passages section's last row on iOS, a toolbar button on the Mac.
    private func markReadButton(loaded: DayUiStateLoaded) -> some View {
        Button(strings.text(loaded.day.isRead ? "mark_day_unread" : "mark_day_read")) {
            model.send(DayUiEventOnDayReadToggle.shared)
        }
    }

    private func pickerBinding(loaded: DayUiStateLoaded) -> Binding<Bool> {
        Binding(
            get: { loaded.datePickerUiState.visiblePicker != nil },
            set: { isShowing in
                // Only a swipe down closes the sheet by itself; its buttons send their own events.
                let current = model.state as? DayUiStateLoaded
                if !isShowing, current?.datePickerUiState.visiblePicker != nil {
                    model.send(DayUiEventOnDismissPicker.shared)
                }
            }
        )
    }
}

/// Keeps the day's rows from stretching across a wide window: a narrower column than the book page's.
private let dayMaxWidth: CGFloat = 640

/// The day while it loads: the shape of its summary, study card, passages and notes.
private struct DaySkeleton: View {
    let label: String
    /// A wide day has no study card: the study sits in the panel beside it.
    let isWide: Bool

    var body: some View {
        SkeletonPage(label: label, maxWidth: dayMaxWidth, spacing: 20) {
            SkeletonBlock(height: 120, cornerRadius: GroupedCard.cornerRadius)
            if !isWide {
                SkeletonBlock(height: 72, cornerRadius: GroupedCard.cornerRadius)
            }
            SkeletonBlock(height: 140, cornerRadius: GroupedCard.cornerRadius)
            SkeletonBlock(height: 120, cornerRadius: GroupedCard.cornerRadius)
        }
    }
}

/// The chevron a row that opens another screen ends with.
struct DisclosureChevron: View {
    var body: some View {
        Image(systemName: "chevron.forward")
            .font(.footnote.weight(.semibold))
            .foregroundStyle(.tertiary)
            .accessibilityHidden(true)
    }
}
