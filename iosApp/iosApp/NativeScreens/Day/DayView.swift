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

    @FocusState private var isNotesFocused: Bool

    var body: some View {
        Group {
            if let loaded = model.state as? DayUiStateLoaded {
                list(loaded: loaded)
                    .navigationTitle(strings.format("day_title", Int(loaded.dayIndex)))
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .navigationBarTitleDisplayMode(.inline)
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
            passagesSection(loaded: loaded)
            if !model.isWide {
                // On wide screens the study opens in the panel beside this one instead.
                studySection
            }
            if loaded.day.isRead {
                completedDateSection(loaded: loaded)
            }
            notesSection
        }
        .listStyle(.insetGrouped)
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
            VStack(alignment: .leading, spacing: 8) {
                Text(strings.format("week_title", Int(loaded.weekNumber)))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                ProgressView(
                    value: Double(loaded.completedPassagesCount),
                    total: Double(max(loaded.totalPassagesCount, 1))
                )
                Text(
                    strings.format(
                        "passages_progress",
                        Int(loaded.completedPassagesCount),
                        Int(loaded.totalPassagesCount)
                    )
                )
                .font(.footnote)
                .foregroundStyle(.secondary)
                .contentTransition(.numericText())
                .animation(.default, value: loaded.completedPassagesCount)
            }
            .padding(.vertical, 4)
            .accessibilityElement(children: .combine)
            if let plannedDate = strings.plannedDateText(loaded.day) {
                LabeledContent(strings.text("planned_read_date"), value: plannedDate)
            }
        }
    }

    private func passagesSection(loaded: DayUiStateLoaded) -> some View {
        Section(strings.text("passages_section")) {
            ForEach(Array(loaded.passageRows.enumerated()), id: \.offset) { _, row in
                DayPassageRowView(row: row, strings: strings, onEvent: model.send)
            }
            Button {
                model.send(DayUiEventOnDayReadToggle.shared)
            } label: {
                Label(
                    strings.text(loaded.day.isRead ? "mark_day_unread" : "mark_day_read"),
                    systemImage: loaded.day.isRead ? "arrow.uturn.backward.circle" : "checkmark.circle"
                )
                .contentTransition(.symbolEffect(.replace))
            }
        }
    }

    private var studySection: some View {
        Section {
            Button {
                model.send(DayUiEventOnDayStudyNavigate.shared)
            } label: {
                HStack {
                    Label {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(strings.text("study_title"))
                                .foregroundStyle(.primary)
                            Text(strings.text("study_subtitle"))
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                    } icon: {
                        Image(systemName: "text.book.closed")
                    }
                    Spacer(minLength: 8)
                    DisclosureChevron()
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
    }

    private func completedDateSection(loaded: DayUiStateLoaded) -> some View {
        Section(strings.text("completed_date")) {
            Button {
                model.send(DayUiEventOnEditDateClick.shared)
            } label: {
                HStack {
                    Label(strings.readDateText(loaded.formattedReadDate), systemImage: "calendar")
                        .foregroundStyle(.primary)
                    Spacer(minLength: 8)
                    DisclosureChevron()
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
                Button(role: .destructive) {
                    model.send(DayUiEventOnNotesClear.shared)
                } label: {
                    Image(systemName: "trash")
                }
                .accessibilityLabel(strings.text("clear_notes"))
            }
        }
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button {
                model.send(DayUiEventOnBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        ToolbarItem(placement: .topBarTrailing) {
            if model.state is DayUiStateLoaded {
                Button {
                    model.send(DayUiEventOnAskAiClick.shared)
                } label: {
                    Label(strings.text("ask_ai"), systemImage: "sparkles")
                }
            }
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

/// The chevron a row that opens another screen ends with.
struct DisclosureChevron: View {
    var body: some View {
        Image(systemName: "chevron.forward")
            .font(.footnote.weight(.semibold))
            .foregroundStyle(.tertiary)
            .accessibilityHidden(true)
    }
}
