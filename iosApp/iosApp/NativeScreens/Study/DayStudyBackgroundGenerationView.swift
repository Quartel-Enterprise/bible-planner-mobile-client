import Observation
import Shared
import SwiftUI
import UIKit

/// Keeps the ViewModel of the day studies generating in the background for the app's lifetime, follows its state, and
/// tells the Compose root around the card whether it shows and how tall it is.
@Observable
final class DayStudyBackgroundGenerationModel {
    private(set) var state: DayStudyBackgroundGenerationUiState? = nil

    @ObservationIgnored private let host: NativeOverlayCardHost
    @ObservationIgnored private let connection: ViewModelConnection<DayStudyBackgroundGenerationViewModel>
    @ObservationIgnored private var reportedHeight: CGFloat?

    init(host: NativeOverlayCardHost) {
        self.host = host
        connection = ViewModelConnection { try NativeViewModels.shared.createDayStudyBackgroundGeneration() }
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) }]
        }
    }

    var isVisible: Bool {
        state?.isVisible ?? false
    }

    func send(_ event: any DayStudyBackgroundGenerationUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The card's height in points while it shows or slides away, and zero once it is gone, so Compose hosts its view
    /// only that long.
    func reportHeight(_ height: CGFloat) {
        guard height != reportedHeight else { return }
        reportedHeight = height
        host.onHeightChange(heightPoints: Double(height))
    }

    func clear() {
        connection.clear()
    }

    private func receive(_ state: DayStudyBackgroundGenerationUiState) {
        self.state = state
        host.onVisibilityChange(isVisible: state.isVisible)
    }
}

/// Hosts the SwiftUI card in place of the shared overlay's; it lives as long as the Compose root.
final class SwiftUIDayStudyBackgroundGenerationScreen: NativeScreen {
    let viewController: UIViewController
    private let model: DayStudyBackgroundGenerationModel

    init(host: NativeOverlayCardHost) {
        let model = DayStudyBackgroundGenerationModel(host: host)
        self.model = model
        let hostingController = UIHostingController(rootView: DayStudyBackgroundGenerationView(model: model))
        // The screen below shows around the card's rounded corners and shadow.
        hostingController.view.backgroundColor = .clear
        // Compose places the view above the tab bar or the screen's edge, so the card keeps no safe area of its own.
        hostingController.safeAreaRegions = []
        viewController = hostingController
    }

    func dispose() {
        model.clear()
    }
}

/// The card that follows the day studies generating in the background, like the shared overlay: each study's day,
/// its phase or that it is ready, a way to open it and to dismiss the card. It slides up when a study goes to the
/// background and away once none is left to show.
struct DayStudyBackgroundGenerationView: View {
    private let cornerRadius: CGFloat = 16
    /// How far below its place the card starts, past the spacing Compose leaves under it.
    private let enterDistanceExtra: CGFloat = 32

    let model: DayStudyBackgroundGenerationModel
    /// Read once: the app language screen opens only from the Profile tab, and the card is gone by the time it closes
    /// unless a study is still generating; a new card reads the language again.
    @State private var localization = NativeLocalization.current()
    @State private var cardHeight: CGFloat = 0
    @State private var isEntered = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let strings = StudyText(localization: localization, bookNames: [:])
        let jobs = model.state?.jobs ?? []
        VStack(spacing: 0) {
            if let state = model.state, !jobs.isEmpty {
                DayStudyBackgroundCard(state: state, strings: strings, onEvent: model.send)
                    .background(
                        RoundedRectangle(cornerRadius: cornerRadius)
                            .fill(.regularMaterial)
                            .shadow(color: .black.opacity(0.18), radius: 10, y: 4)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: cornerRadius)
                            .strokeBorder(Color(.separator).opacity(0.5), lineWidth: 0.5)
                    )
                    .fixedSize(horizontal: false, vertical: true)
                    .onGeometryChange(for: CGFloat.self) { geometry in
                        geometry.size.height
                    } action: { height in
                        cardHeight = height
                    }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .offset(y: isEntered || reduceMotion ? 0 : cardHeight + enterDistanceExtra)
        .opacity(isEntered ? 1 : 0)
        .animation(.snappy, value: jobs)
        .environment(\.locale, localization.locale)
        .ignoresSafeArea()
        .onChange(of: model.isVisible ? cardHeight : 0, initial: true) { _, height in
            guard height > 0 else { return }
            model.reportHeight(height)
            guard !isEntered else { return }
            withAnimation(.snappy) {
                isEntered = true
            }
        }
        .onChange(of: model.isVisible) { _, isVisible in
            if isVisible {
                localization = NativeLocalization.current()
            } else {
                leave()
            }
        }
    }

    /// Slides the card away first: Compose drops its view only once the card is out of sight.
    private func leave() {
        guard isEntered else {
            model.reportHeight(0)
            return
        }
        withAnimation(.easeIn(duration: 0.2)) {
            isEntered = false
        } completion: {
            // A study sent to the background meanwhile keeps the card.
            if !model.isVisible {
                model.reportHeight(0)
            }
        }
    }
}

/// The card's rows: a header over several studies with a button that dismisses them all, then one row per study.
private struct DayStudyBackgroundCard: View {
    let state: DayStudyBackgroundGenerationUiState
    let strings: StudyText
    let onEvent: (any DayStudyBackgroundGenerationUiEvent) -> Void

    var body: some View {
        let jobs = state.jobs
        let isMulti = jobs.count > 1
        VStack(spacing: 0) {
            if isMulti {
                HStack(spacing: 8) {
                    Text(strings.backgroundHeader(total: jobs.count, done: jobs.filter(\.isDone).count))
                        .font(.subheadline.weight(.bold))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .accessibilityAddTraits(.isHeader)
                    DismissButton(label: strings.text("bg_dismiss_all")) {
                        onEvent(DayStudyBackgroundGenerationUiEventOnDismissClick(keys: jobs.map(\.key)))
                    }
                }
                .padding(.leading, 14)
                .padding(.trailing, 8)
                .padding(.vertical, 8)
                Divider()
            }
            ForEach(Array(jobs.enumerated()), id: \.element.key) { index, job in
                if index > 0 {
                    Divider()
                        .padding(.leading, 66)
                }
                DayStudyBackgroundJobRow(
                    job: job,
                    phaseIndex: Int(state.phaseIndexOf(job: job)),
                    isMulti: isMulti,
                    strings: strings,
                    onEvent: onEvent
                )
            }
        }
    }
}

/// One study: its symbol, its day and phase with the progress while it generates, and Open with dismiss once it is
/// ready. Tapping the row opens the study too, as the shared row does.
private struct DayStudyBackgroundJobRow: View {
    let job: DayStudyGenerationJob
    /// The phase it is in, counted like the day study's phases.
    let phaseIndex: Int
    let isMulti: Bool
    let strings: StudyText
    let onEvent: (any DayStudyBackgroundGenerationUiEvent) -> Void

    var body: some View {
        let isDone = job.isDone
        HStack(spacing: 12) {
            Button(action: open) {
                HStack(spacing: 12) {
                    StudySymbolTile(
                        systemImage: isDone ? "checkmark" : "sparkles",
                        size: 40,
                        isFilled: isDone,
                        isPulsing: !isDone
                    )
                    VStack(alignment: .leading, spacing: 2) {
                        Text(strings.backgroundTitle(label: job.label, isMulti: isMulti, isDone: isDone))
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.primary)
                            .lineLimit(1)
                        Text(strings.backgroundSubtitle(phaseIndex: phaseIndex, isMulti: isMulti, isDone: isDone))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                        if !isDone {
                            let phaseCount = strings.dayPhases.count
                            ProgressView(value: Double(min(phaseIndex, phaseCount)), total: Double(phaseCount))
                                .padding(.top, 6)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if isDone {
                Button(strings.text("bg_open"), action: open)
                    .font(.subheadline.weight(.semibold))
                    .buttonStyle(.borderedProminent)
                    .buttonBorderShape(.capsule)
                    .controlSize(.small)
                    .accessibilityHidden(true)
            }
            if isDone || !isMulti {
                DismissButton(label: strings.text("bg_dismiss")) {
                    onEvent(DayStudyBackgroundGenerationUiEventOnDismissClick(keys: [job.key]))
                }
            }
        }
        .padding(.leading, 14)
        .padding(.trailing, 8)
        .padding(.vertical, 10)
    }

    private func open() {
        onEvent(DayStudyBackgroundGenerationUiEventOnOpenClick(job: job))
    }
}

/// The small close button the card and each ready row end with.
private struct DismissButton: View {
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "xmark")
                .font(.footnote.weight(.semibold))
                .foregroundStyle(.secondary)
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

private extension DayStudyGenerationJob {
    var isDone: Bool {
        status is DayStudyGenerationStatusDone
    }
}
