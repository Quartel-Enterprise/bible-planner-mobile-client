import Shared
import SwiftUI

/// Shown when the last chapter of a plan day is read: congratulates the reader and offers that day's study.
struct DayReadingCompleteView: View {
    let model: DayReadingCompleteScreenModel
    @State private var localization = NativeLocalization.current()
    /// The day's passages as the study is generated with them ("Genesis 1-3, Mark 1"), from the shared resources.
    @State private var readingLabel: String?

    var body: some View {
        let strings = DayReadingCompleteText(localization: localization)
        let loaded = model.state as? DayReadingCompleteUiStateLoaded
        NavigationStack {
            Group {
                if let loaded {
                    DayReadingCompleteContent(
                        state: loaded,
                        readingLabel: readingLabel,
                        strings: strings,
                        onEvent: model.send
                    )
                } else {
                    ProgressView()
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button {
                        model.send(DayReadingCompleteUiEventOnDismiss.shared)
                    } label: {
                        Image(systemName: "xmark")
                    }
                    .accessibilityLabel(strings.text("close"))
                }
            }
        }
        .alert(strings.text("offline_message"), isPresented: Binding(
            get: { model.isOfflineAlertShown },
            set: { model.isOfflineAlertShown = $0 }
        )) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        // Keyed by the language too, so the book names in the label follow an in-app language change.
        .task(id: loaded.map { Self.passageKeys($0) + [localization.languageTag] }) {
            guard let loaded else { return }
            readingLabel = await Self.loadReadingLabel(loaded, logTag: "DAY_READING_COMPLETE")
        }
        .followingAppLanguage($localization)
    }

    /// The label the shared one would build, with each book's id in place of its localized name ("GEN 1-3, MRK 1").
    /// The day's reading label from the shared resources, also for the reader's banner. Runs on the main actor, which
    /// Kotlin suspend functions called from Swift require.
    @MainActor
    static func loadReadingLabel(_ state: DayReadingCompleteUiStateLoaded, logTag: String) async -> String {
        do {
            return try await NativeBookNames.shared.loadReadingLabel(passages: state.passages)
        } catch {
            dlog("Failed to load the day's reading label: \(error)", tag: logTag)
            // The study button still shows, with the books by id, as the label reads without their names.
            return fallbackReadingLabel(state)
        }
    }

    private static func fallbackReadingLabel(_ state: DayReadingCompleteUiStateLoaded) -> String {
        state.passages.map { passage -> String in
            guard let ranges = passage.chapterRanges, !ranges.isEmpty else { return passage.bookId.name }
            return "\(passage.bookId.name) \(ranges)"
        }
        .joined(separator: ", ")
    }

    /// The passages by book and chapters, which a read state changing inside them keeps.
    static func passageKeys(_ state: DayReadingCompleteUiStateLoaded) -> [String] {
        state.passages.map { "\($0.bookId.name) \($0.chapterRanges ?? "")" }
    }
}

private struct DayReadingCompleteContent: View {
    private let bodyMaxWidth: CGFloat = 340

    let state: DayReadingCompleteUiStateLoaded
    let readingLabel: String?
    let strings: DayReadingCompleteText
    let onEvent: (any DayReadingCompleteUiEvent) -> Void

    var body: some View {
        let dayLabel = strings.dayLabel(state)
        let label = readingLabel ?? ""
        ScrollView {
            VStack(spacing: 8) {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 44))
                    .foregroundStyle(Color.accentColor)
                    .accessibilityHidden(true)
                Text(strings.kicker(dayLabel: dayLabel))
                    .font(.caption.weight(.bold))
                    .tracking(0.5)
                    .foregroundStyle(Color.accentColor)
                    .padding(.top, 4)
                Text(strings.title(state, readingLabel: label, dayLabel: dayLabel))
                    .font(.title3.weight(.semibold))
                    .accessibilityAddTraits(.isHeader)
                Text(strings.body(state, dayLabel: dayLabel))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: bodyMaxWidth)
                studyCard(dayLabel: dayLabel, readingLabel: label)
                    .padding(.top, 8)
                // By the timing alone, as the Compose sheet words the button, even when the planned day is unknown.
                ctaSection(isToday: DayTimingKind(state.timing) == .onTime, readingLabel: readingLabel)
                    .padding(.top, 6)
                Button(strings.text("never_show")) {
                    onEvent(DayReadingCompleteUiEventOnNeverShowAgainClick.shared)
                }
                .font(.footnote)
                .foregroundStyle(.secondary)
                .padding(.top, 4)
            }
            .multilineTextAlignment(.center)
            .frame(maxWidth: 480)
            .frame(maxWidth: .infinity)
            .padding(.horizontal, 22)
            .padding(.bottom, 24)
        }
    }

    private func studyCard(dayLabel: String?, readingLabel: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: "sparkles")
                .font(.title3)
                .foregroundStyle(Color.accentColor)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(strings.cardTitle(dayLabel: dayLabel))
                    .font(.subheadline.weight(.semibold))
                Text(strings.cardSubtitle(readingLabel: readingLabel, chapterCount: state.chapterCount))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .multilineTextAlignment(.leading)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(Color(uiColor: .secondarySystemBackground))
        )
        .accessibilityElement(children: .combine)
    }

    /// The study button once the study's plan and the reading label have loaded, and the free analyses left.
    @ViewBuilder
    private func ctaSection(isToday: Bool, readingLabel: String?) -> some View {
        if let cta = NativeLoadable.shared.valueOrNull(loadable: state.ctaState) as? any StudyCtaState,
           let readingLabel {
            Button {
                onEvent(DayReadingCompleteUiEventOnCtaClick(readingLabel: readingLabel))
            } label: {
                Label(strings.ctaTitle(cta, isToday: isToday), systemImage: strings.ctaSymbol(cta))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            if let hint = strings.hint(cta) {
                Label(hint, systemImage: "bolt.fill")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .padding(.top, 4)
            }
        } else {
            ProgressView()
                .frame(maxWidth: .infinity, minHeight: 50)
        }
    }
}
