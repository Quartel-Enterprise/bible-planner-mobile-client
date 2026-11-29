import Observation
import Shared
import SwiftUI

/// The plan's start as the shared state keeps it, a day at midnight UTC, and back from the day the user picks.
enum PlanStartDay {
    private static let utcCalendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .gmt
        return calendar
    }()

    /// The same day in the user's time zone, at noon so no time zone moves it to another day.
    static func localDate(utcMillis: Int64) -> Date {
        let utcDate = Date(timeIntervalSince1970: Double(utcMillis) / 1000)
        var components = utcCalendar.dateComponents([.year, .month, .day], from: utcDate)
        components.hour = 12
        return localCalendar().date(from: components) ?? utcDate
    }

    static func utcMillis(of date: Date) -> Int64 {
        let components = localCalendar().dateComponents([.year, .month, .day], from: date)
        let utcDate = utcCalendar.date(from: components) ?? date
        return Int64((utcDate.timeIntervalSince1970 * 1000).rounded())
    }

    /// Gregorian like `utcCalendar`, so a device set to another calendar (Buddhist, Japanese) keeps the same day:
    /// its year and era would otherwise be read as Gregorian ones.
    private static func localCalendar() -> Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .current
        return calendar
    }
}

/// Maps the plan start date sheet to text in the in-app language.
struct PlanStartDateText: Equatable, LocalizedStringTable {
    static let table = "PlanStartDate"

    let localization: NativeLocalization
}

/// Keeps the plan start date ViewModel for the sheet's lifetime and follows its state.
@Observable
final class PlanStartDateScreenModel {
    private(set) var state: EditPlanStartDateUiState? = nil
    /// The ViewModel closes the sheet once the date is saved; a second close meanwhile (a tap or a swipe down) would
    /// close the screen below.
    private(set) var isClosing = false

    @ObservationIgnored private let connection = ViewModelConnection<EditPlanStartDateViewModel> {
        try NativeViewModels.shared.createEditPlanStartDate()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func close(with event: EditPlanStartDateUiEvent) {
        guard !isClosing else { return }
        isClosing = true
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The plan start date: the system calendar on the current start, saved with OK.
struct PlanStartDateView: View {
    let model: PlanStartDateScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var selection: Date? = nil

    var body: some View {
        let strings = PlanStartDateText(localization: localization)
        let loaded = model.state as? EditPlanStartDateUiStateLoaded
        NavigationStack {
            ScrollView {
                if let loaded {
                    DatePicker(
                        strings.text("title"),
                        selection: Binding(
                            get: { selection ?? PlanStartDay.localDate(utcMillis: loaded.initialTimestamp) },
                            set: { selection = $0 }
                        ),
                        displayedComponents: .date
                    )
                    .datePickerStyle(.graphical)
                    .labelsHidden()
                    .padding()
                } else {
                    ProgressView()
                        .padding()
                }
            }
            .navigationTitle(strings.text("title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.text("cancel")) {
                        model.close(with: EditPlanStartDateUiEventOnDismissDialog.shared)
                    }
                    .disabled(model.isClosing)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("ok")) {
                        guard let loaded else { return }
                        let date = selection ?? PlanStartDay.localDate(utcMillis: loaded.initialTimestamp)
                        model.close(
                            with: EditPlanStartDateUiEventOnDateSelected(utcDateMillis: PlanStartDay.utcMillis(of: date))
                        )
                    }
                    .disabled(loaded == nil || model.isClosing)
                }
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

/// Builds the plan start date sheet with its own screen model.
enum PlanStartDateScreens {
    static func planStartDate() -> any NativeSheetScreen {
        let model = PlanStartDateScreenModel()
        return SwiftUISheetScreen(
            rootView: PlanStartDateView(model: model),
            style: .sheet(detents: [.large()]),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.close(with: EditPlanStartDateUiEventOnDismissDialog.shared)
            },
            onDispose: model.clear
        )
    }
}
