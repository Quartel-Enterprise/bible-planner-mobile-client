import Observation
import Shared
import SwiftUI

/// Keeps the day completion banner's ViewModel while the reader offers the banner for its day, and follows its state
/// and actions. The reader ends it when the banner goes or the screen does.
@Observable
final class DayCompletionBannerModel {
    let day: PlanDayLocationModel
    private(set) var state: (any DayReadingCompleteUiState)? = nil

    @ObservationIgnored private let connection: ViewModelConnection<DayReadingCompleteBannerViewModel>
    @ObservationIgnored private let onDismiss: () -> Void

    init(day: PlanDayLocationModel, onDismiss: @escaping () -> Void) {
        self.day = day
        self.onDismiss = onDismiss
        connection = ViewModelConnection { try NativeViewModels.shared.createDayReadingCompleteBanner(day: day) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: any DayReadingCompleteBannerUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }

    private func handle(_ action: any DayReadingCompleteBannerUiAction) {
        if action is DayReadingCompleteBannerUiActionDismiss {
            onDismiss()
        } else if let snackBar = action as? DayReadingCompleteBannerUiActionShowSnackBar,
                  let message = DayReadingCompleteMessageKind(snackBar.message) {
            // The banner stays, so the user can try again; the root's snackbar says why nothing opened.
            let strings = DayReadingCompleteText(localization: NativeLocalization.current())
            switch message {
            case .offline:
                NativeSnackbar.shared.show(text: strings.text("offline_message"), isDismissible: true)
            case .neverShowConfirmation:
                NativeSnackbar.shared.show(text: strings.text("never_show_confirmation"), isDismissible: true)
            }
        }
    }
}

/// The banner over the reader's bottom bar once the chapter completes its plan day: that the day's reading is done,
/// a button that generates or opens the day's study (or offers Pro), and a way to dismiss it, like the shared banner.
struct DayCompletionBannerView: View {
    private let cornerRadius: CGFloat = 18

    let model: DayCompletionBannerModel
    let localization: NativeLocalization
    /// The day's passages as the study is generated with them ("Genesis 1-3, Mark 1"), from the shared resources.
    @State private var readingLabel: String?

    var body: some View {
        let strings = DayReadingCompleteText(localization: localization)
        let loaded = model.state as? DayReadingCompleteUiStateLoaded
        HStack(spacing: 12) {
            Image(systemName: "checkmark.circle.fill")
                .font(.title3)
                .foregroundStyle(.tint)
                .frame(width: 38, height: 38)
                .background(Circle().fill(.tint.opacity(0.12)))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                if let loaded, let readingLabel {
                    Text(title(loaded, readingLabel: readingLabel, strings: strings))
                        .font(.subheadline.weight(.semibold))
                        .lineLimit(1)
                    cta(loaded, readingLabel: readingLabel, strings: strings)
                } else {
                    Text(verbatim: "Placeholder reading")
                        .font(.subheadline.weight(.semibold))
                    Text(verbatim: "Placeholder action")
                        .font(.footnote)
                }
            }
            .redacted(reason: loaded == nil || readingLabel == nil ? .placeholder : [])
            .frame(maxWidth: .infinity, alignment: .leading)
            Button {
                model.send(DayReadingCompleteBannerUiEventOnDismissClick.shared)
            } label: {
                Image(systemName: "xmark")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text("banner_dismiss"))
        }
        .padding(.leading, 14)
        .padding(.trailing, 4)
        .padding(.vertical, 8)
        .background(
            RoundedRectangle(cornerRadius: cornerRadius)
                .fill(.regularMaterial)
                .shadow(color: .black.opacity(0.15), radius: 8, y: 3)
        )
        .overlay(
            RoundedRectangle(cornerRadius: cornerRadius)
                .strokeBorder(Color(.separator).opacity(0.5), lineWidth: 0.5)
        )
        .accessibilityElement(children: .contain)
        // Keyed by the language too, so the book names in the label follow an in-app language change.
        .task(id: loaded.map { DayReadingCompleteView.passageKeys($0) + [localization.languageTag] }) {
            guard let loaded else { return }
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            do {
                readingLabel = try await NativeBookNames.shared.loadReadingLabel(passages: loaded.passages)
            } catch {
                dlog("Failed to load the banner's reading label: \(error)", tag: "DAY_COMPLETION_BANNER")
                readingLabel = DayReadingCompleteView.fallbackReadingLabel(loaded)
            }
        }
    }

    private func title(
        _ state: DayReadingCompleteUiStateLoaded,
        readingLabel: String,
        strings: DayReadingCompleteText
    ) -> String {
        guard let dayLabel = strings.dayLabel(state) else {
            return strings.format("banner_title_today", readingLabel)
        }
        return strings.format("banner_title_other_day", dayLabel)
    }

    @ViewBuilder
    private func cta(
        _ state: DayReadingCompleteUiStateLoaded,
        readingLabel: String,
        strings: DayReadingCompleteText
    ) -> some View {
        if let cta = NativeLoadable.shared.valueOrNull(loadable: state.ctaState) as? any StudyCtaState {
            Button {
                model.send(DayReadingCompleteBannerUiEventOnCtaClick(readingLabel: readingLabel))
            } label: {
                Text(ctaTitle(cta, state: state, strings: strings))
                    .font(.footnote.weight(.semibold))
                    .lineLimit(1)
            }
            .buttonStyle(.plain)
            .foregroundStyle(.tint)
        } else {
            Text(verbatim: "Placeholder action")
                .font(.footnote)
                .redacted(reason: .placeholder)
        }
    }

    /// The sheet's study buttons, except that a free user out of studies is offered Pro in the banner's own words.
    private func ctaTitle(
        _ cta: any StudyCtaState,
        state: DayReadingCompleteUiStateLoaded,
        strings: DayReadingCompleteText
    ) -> String {
        if let exhausted = cta as? StudyCtaStateFreeExhausted, !exhausted.isRewardedUnlockOffered {
            return strings.text("banner_cta_subscribe")
        }
        return strings.ctaTitle(cta, isToday: DayTimingKind(state.timing) == .onTime)
    }
}
