import Shared
import SwiftUI

/// The AI study of a plan day's passages: the offer to generate it, its progress or failure, and the study in tabs.
struct DayStudyView: View {
    let model: DayStudyScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = StudyText(localization: localization, bookNames: [:])
        StudyScreenChrome(
            isLoaded: model.state != nil,
            title: strings.text("day_title"),
            subtitle: model.state?.passageLabel,
            backLabel: strings.text("back"),
            locale: localization.locale
        ) {
            if let state = model.state {
                DayStudyContent(
                    state: state,
                    card: model.card,
                    isWide: model.isWide,
                    strings: strings,
                    onEvent: model.send
                )
            }
        }
    }
}

private struct DayStudyContent: View {
    let state: DayStudyRouteUiState
    let card: DayStudyCardUiModel?
    let isWide: Bool
    let strings: StudyText
    let onEvent: (any DayStudyRouteUiEvent) -> Void

    var body: some View {
        content
            // A study generated before opens by itself, as the shared pane does.
            .onChange(of: shouldOpenGeneratedStudy, initial: true) { _, shouldOpen in
                if shouldOpen {
                    onEvent(DayStudyRouteUiEventOnCardClick.shared)
                }
            }
    }

    /// Not while a retry or a tap is already opening the study, which would open it twice.
    private var shouldOpenGeneratedStudy: Bool {
        state.openStudy == nil && state.generation == nil && state.generationError == nil && !state.isOpeningStudy &&
            DayStudyCardModeKind(card?.mode) == .view
    }

    @ViewBuilder
    private var content: some View {
        if let generation = state.generation {
            StudyGeneratingView(
                strings: strings,
                subtitle: strings.text("day_generating_subtitle"),
                phases: strings.dayPhases,
                currentPhaseIndex: Int(generation.currentPhaseIndex)
            )
        } else if let study = state.openStudy {
            DayStudyTabsView(
                study: study,
                showsHeader: isWide,
                strings: strings,
                onAskAiClick: { onEvent(DayStudyRouteUiEventOnAskAiClick.shared) }
            )
        } else if let error = state.generationError {
            StudyErrorView(strings: strings, isOffline: error == .offline) {
                onEvent(DayStudyRouteUiEventOnRetryClick.shared)
            }
        } else if let card {
            let isLocked = DayStudyCardModeKind(card.mode) == .locked
            StudyHeroView(
                systemImage: isLocked ? "lock.fill" : "sparkles",
                title: strings.text("day_title"),
                badge: strings.dayBadge(card),
                isBadgeLoading: strings.isDayBadgeLoading(card),
                subtitle: strings.daySubtitle(card),
                buttonSystemImage: isLocked ? "lock.open.fill" : "sparkles",
                buttonTitle: strings.dayButton(card),
                isLoading: state.isOpeningStudy,
                onClick: { onEvent(DayStudyRouteUiEventOnCardClick.shared) }
            )
        } else {
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }
}

private struct DayStudyTabsView: View {
    let study: DayStudyModel
    let showsHeader: Bool
    let strings: StudyText
    let onAskAiClick: () -> Void

    @State private var selectedTab: DayStudyTabKind = .summary
    /// The chapters, questions and texts open on each tab, kept here so they stay open when their tab shows again, as
    /// the shared pager keeps its pages. The first chapter starts open.
    @State private var expandedKeys: Set<String> = [DayStudyTabsView.chapterSummaryKey(0)]

    var body: some View {
        VStack(spacing: 0) {
            VStack(alignment: .leading, spacing: 12) {
                if showsHeader {
                    header
                }
                Picker(strings.text("day_title"), selection: $selectedTab) {
                    ForEach(DayStudyTabKind.allCases, id: \.self) { tab in
                        Text(strings.tabTitle(tab)).tag(tab)
                    }
                }
                .pickerStyle(.segmented)
                // The App Store captures' UI test picks the study's tabs by it (docs/store-listing-screenshots.md).
                .accessibilityIdentifier("dayStudyTabs")
            }
            .padding(.horizontal, 20)
            .padding(.top, showsHeader ? 16 : 8)
            .padding(.bottom, 8)
            .frame(maxWidth: studyContentMaxWidth)
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    switch selectedTab {
                    case .summary: summary
                    case .context: context
                    case .questions: questions
                    }
                    StudyDisclaimer(strings: strings)
                        .padding(.top, 20)
                }
                .padding(.horizontal, 20)
                .padding(.top, 10)
                .padding(.bottom, 24)
                .frame(maxWidth: studyContentMaxWidth)
                .frame(maxWidth: .infinity)
            }
            // Each tab starts at its top; what is open on it lives in `expandedKeys`, which this doesn't reset.
            .id(selectedTab)
        }
        .frame(maxWidth: .infinity)
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 3) {
            Label {
                Text(strings.text("day_title"))
                    .font(.title2.weight(.semibold))
            } icon: {
                Image(systemName: "sparkles")
                    .foregroundStyle(Color.accentColor)
            }
            .accessibilityAddTraits(.isHeader)
            Text(study.passageLabel)
                .font(.subheadline.weight(.medium))
                .foregroundStyle(Color.accentColor)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    // MARK: Tabs

    private var summary: some View {
        VStack(alignment: .leading, spacing: 8) {
            StudyExpandableText(text: study.overview, strings: strings, isExpanded: isExpanded("overview"))
            StudySectionLabel(text: strings.text("day_summary_by_chapter"))
            ForEach(Array(study.chapterSummaries.enumerated()), id: \.offset) { index, chapterSummary in
                StudyDisclosureCard(
                    title: chapterSummary.title,
                    detail: chapterSummary.body,
                    isExpanded: isExpanded(Self.chapterSummaryKey(index))
                )
            }
            takeaways
                .padding(.top, 14)
        }
    }

    private var takeaways: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(strings.text("day_summary_takeaways"))
                .font(.subheadline.weight(.semibold))
                .accessibilityAddTraits(.isHeader)
            ForEach(Array(study.takeaways.enumerated()), id: \.offset) { _, takeaway in
                Label {
                    Text(takeaway)
                        .font(.subheadline)
                        .frame(maxWidth: .infinity, alignment: .leading)
                } icon: {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundStyle(Color.accentColor)
                }
            }
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
    }

    private var context: some View {
        VStack(alignment: .leading, spacing: 12) {
            tabTitle(strings.text("day_context_title"), systemImage: "scroll")
            StudyExpandableText(text: study.context.body, strings: strings, isExpanded: isExpanded("context"))
            if !study.context.facts.isEmpty {
                VStack(alignment: .leading, spacing: 10) {
                    ForEach(Array(study.context.facts.enumerated()), id: \.offset) { _, fact in
                        HStack(alignment: .firstTextBaseline, spacing: 8) {
                            Text(fact.label)
                                .font(.caption.bold())
                                .foregroundStyle(Color.accentColor)
                                .frame(minWidth: 62, alignment: .leading)
                            Text(fact.value)
                                .font(.subheadline)
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 14)
                .background(Color(uiColor: .secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 16))
                .padding(.top, 4)
            }
        }
    }

    private var questions: some View {
        VStack(alignment: .leading, spacing: 8) {
            tabTitle(strings.text("day_questions_title"), systemImage: "questionmark.circle")
                .padding(.bottom, 4)
            ForEach(Array(study.commonQuestions.enumerated()), id: \.offset) { index, question in
                StudyDisclosureCard(
                    title: question.question,
                    detail: question.answer,
                    isExpanded: isExpanded("question-\(index)")
                )
                // The App Store captures' UI test opens the first question by it.
                .accessibilityIdentifier("dayStudyQuestion-\(index)")
            }
            askAboutReadingCard
                .padding(.top, 12)
        }
    }

    private static func chapterSummaryKey(_ index: Int) -> String {
        "chapter-\(index)"
    }

    private func isExpanded(_ key: String) -> Binding<Bool> {
        Binding(
            get: { expandedKeys.contains(key) },
            set: { isExpanded in
                if isExpanded {
                    expandedKeys.insert(key)
                } else {
                    expandedKeys.remove(key)
                }
            }
        )
    }

    private func tabTitle(_ title: String, systemImage: String) -> some View {
        Label {
            Text(title)
                .font(.headline)
        } icon: {
            Image(systemName: systemImage)
                .foregroundStyle(Color.accentColor)
        }
        .accessibilityAddTraits(.isHeader)
    }

    /// Opens the chat about this day, drawn like the field it leads to.
    private var askAboutReadingCard: some View {
        Button(action: onAskAiClick) {
            VStack(alignment: .leading, spacing: 10) {
                Label(strings.text("day_chat_entry_title"), systemImage: "bubble.left.and.bubble.right.fill")
                    .font(.subheadline.weight(.semibold))
                HStack(spacing: 8) {
                    Text(strings.format("day_chat_entry_placeholder", study.passageLabel))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.leading)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    Image(systemName: "arrow.forward")
                        .foregroundStyle(Color.accentColor)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 11)
                .background(Color(uiColor: .systemBackground), in: RoundedRectangle(cornerRadius: 12))
                Label(strings.text("day_chat_entry_hint"), systemImage: "bolt.fill")
                    .font(.caption)
            }
            .foregroundStyle(.primary)
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color.accentColor.opacity(0.15), in: RoundedRectangle(cornerRadius: 16))
            .contentShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }
}
