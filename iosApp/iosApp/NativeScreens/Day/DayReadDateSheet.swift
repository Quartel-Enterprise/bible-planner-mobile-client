import Shared
import SwiftUI

/// Edits the day's completed date in the ViewModel's two steps: the date, then the time.
struct DayReadDateSheet: View {
    let picker: DayPickerKind
    let datePicker: DatePickerUiState
    let strings: DayText
    let onEvent: (DayUiEvent) -> Void

    @State private var date: Date
    @State private var time: Date

    init(
        picker: DayPickerKind,
        datePicker: DatePickerUiState,
        strings: DayText,
        onEvent: @escaping (DayUiEvent) -> Void
    ) {
        self.picker = picker
        self.datePicker = datePicker
        self.strings = strings
        self.onEvent = onEvent
        _date = State(initialValue: DayPickerDates.localDate(utcMillis: datePicker.initialTimestamp))
        _time = State(
            initialValue: Calendar.current.date(
                bySettingHour: Int(datePicker.initialHour),
                minute: Int(datePicker.initialMinute),
                second: 0,
                of: Date()
            ) ?? Date()
        )
    }

    var body: some View {
        NavigationStack {
            stepPicker
                .padding(.horizontal)
                .frame(maxHeight: .infinity, alignment: .top)
                .navigationTitle(strings.text(picker == .date ? "completed_date" : "select_time"))
                .inlineNavigationTitle()
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(strings.text("cancel")) {
                            onEvent(DayUiEventOnDismissPicker.shared)
                        }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        confirmButton
                    }
                }
        }
        .presentationDetents([.large])
    }

    @ViewBuilder
    private var stepPicker: some View {
        switch picker {
        case .date:
            let latestDate = PlanDate(kotlinIsoDate: datePicker.selectableDates.latestSelectableDate.description)?.date
            DatePicker(
                strings.text("completed_date"),
                selection: $date,
                in: ...(latestDate ?? Date()),
                displayedComponents: .date
            )
            .datePickerStyle(.graphical)
        case .time:
            DatePicker(strings.text("select_time"), selection: $time, displayedComponents: .hourAndMinute)
                #if os(iOS)
                .datePickerStyle(.wheel)
                #else
                .datePickerStyle(.stepperField)
                #endif
                .labelsHidden()
        }
    }

    @ViewBuilder
    private var confirmButton: some View {
        switch picker {
        case .date:
            Button(strings.text("next")) {
                onEvent(DayUiEventOnDateSelected(utcDateMillis: DayPickerDates.utcMillis(localDate: date)))
            }
        case .time:
            Button(strings.text("done")) {
                let components = Calendar.current.dateComponents([.hour, .minute], from: time)
                onEvent(
                    DayUiEventOnEditReadDate(hour: Int32(components.hour ?? 0), minute: Int32(components.minute ?? 0))
                )
            }
        }
    }
}

/// The ViewModel reads a picked date as the UTC midnight of that day, as Material's date picker gives it.
enum DayPickerDates {
    private static let utcCalendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC") ?? .gmt
        return calendar
    }()

    /// Gregorian in the user's time zone: `Calendar.current` can be Buddhist or Japanese, whose year numbers would
    /// land on another date once read by a Gregorian calendar, and Kotlin's dates are always Gregorian.
    static let localCalendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .autoupdatingCurrent
        return calendar
    }()

    /// The day a UTC midnight falls on, at noon in the user's time zone.
    static func localDate(utcMillis: Int64) -> Date {
        let utcDate = Date(timeIntervalSince1970: TimeInterval(utcMillis) / 1000)
        var components = utcCalendar.dateComponents([.year, .month, .day], from: utcDate)
        components.hour = 12
        return localCalendar.date(from: components) ?? utcDate
    }

    static func utcMillis(localDate: Date) -> Int64 {
        let components = localCalendar.dateComponents([.year, .month, .day], from: localDate)
        let utcMidnight = utcCalendar.date(from: components) ?? localDate
        return Int64((utcMidnight.timeIntervalSince1970 * 1000).rounded())
    }
}
