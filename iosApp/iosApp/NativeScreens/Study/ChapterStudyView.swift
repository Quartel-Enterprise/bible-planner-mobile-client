import Shared
import SwiftUI

/// The AI study of one chapter: the offer to generate it, its progress or failure, and the study itself.
struct ChapterStudyView: View {
    let model: ChapterStudyScreenModel
    let pane: StudyPaneWidth
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = StudyText(localization: localization, bookNames: bookNames)
        StudyScreenChrome(
            isLoaded: model.state != nil,
            skeleton: .chapter,
            loadingLabel: strings.text("loading"),
            title: strings.text("chapter_title"),
            subtitle: model.state.map { $0.chapterReference(strings) },
            backLabel: strings.text("back"),
            locale: localization.locale
        ) {
            if let state = model.state {
                ChapterStudyContent(state: state, isWide: pane.isWide, strings: strings, onEvent: model.send)
            }
        }
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let names = try? await NativeBookNames.shared.load() {
                bookNames = names
            }
        }
    }
}

private struct ChapterStudyContent: View {
    let state: ChapterStudyUiState
    let isWide: Bool
    let strings: StudyText
    let onEvent: (any ChapterStudyUiEvent) -> Void

    var body: some View {
        let content = state.content
        if let notGenerated = content as? ChapterStudyContentUiStateNotGenerated {
            let hero = notGenerated.hero
            StudyHeroView(
                systemImage: hero.isLocked ? "lock.fill" : "sparkles",
                title: strings.text("chapter_hero_title"),
                badge: strings.chapterHeroBadge(hero),
                subtitle: strings.chapterHeroSubtitle(hero),
                buttonSystemImage: hero.isLocked ? "lock.open.fill" : "sparkles",
                buttonTitle: strings.chapterHeroButton(hero),
                isLoading: notGenerated.isStarting,
                onClick: { onEvent(ChapterStudyUiEventOnGenerateClick.shared) }
            )
        } else if let generating = content as? ChapterStudyContentUiStateGenerating {
            let chapter = state.chapterReference(strings)
            StudyGeneratingView(
                strings: strings,
                subtitle: strings.format("chapter_generating_subtitle", chapter),
                phases: strings.chapterPhases(chapterReference: chapter),
                currentPhaseIndex: Int(generating.currentPhaseIndex)
            )
        } else if let failed = content as? ChapterStudyContentUiStateFailed {
            StudyErrorView(strings: strings, isOffline: failed.isOffline) {
                onEvent(ChapterStudyUiEventOnRetryClick.shared)
            }
        } else if let loaded = content as? ChapterStudyContentUiStateLoaded {
            ChapterStudyLoadedView(state: state, loaded: loaded, isWide: isWide, strings: strings, onEvent: onEvent)
        } else {
            StudySkeleton(kind: .chapter, label: strings.text("loading"))
        }
    }
}

private struct ChapterStudyLoadedView: View {
    let state: ChapterStudyUiState
    let loaded: ChapterStudyContentUiStateLoaded
    let isWide: Bool
    let strings: StudyText
    let onEvent: (any ChapterStudyUiEvent) -> Void

    @State private var isSummaryExpanded = false

    var body: some View {
        let study = loaded.study
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                if isWide {
                    StudyPaneHeader(
                        title: strings.text("chapter_title"),
                        subtitle: state.chapterReference(strings)
                    ) {
                        // Beside the reader, whose read button is the one filled control.
                        chatButton
                            .buttonStyle(.bordered)
                            .buttonBorderShape(.capsule)
                    }
                    .padding(.bottom, 12)
                }
                StudySectionLabel(text: strings.text("chapter_section_summary"), isFirst: true)
                StudyExpandableText(text: study.summary, strings: strings, isExpanded: $isSummaryExpanded)
                StudySectionLabel(text: strings.text("chapter_section_context"))
                Text(study.context)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if !study.outline.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_outline"))
                    outlineCard(study.outline)
                }
                if !study.peopleAndPlaces.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_people_and_places"))
                    StudyFlowLayout(spacing: 8).callAsFunction {
                        ForEach(Array(study.peopleAndPlaces.enumerated()), id: \.offset) { _, name in
                            Text(name)
                                .font(.subheadline.weight(.medium))
                                .studyChip()
                        }
                    }
                }
                if let keyVerse = study.keyVerse {
                    StudySectionLabel(
                        text: strings.format(
                            "chapter_section_key_verse",
                            "\(state.chapterNumber):" + NativeVerseReferences.shared.getVerseRangeLabel(
                                startVerse: keyVerse.startVerse,
                                endVerse: keyVerse.endVerse
                            )
                        )
                    )
                    keyVerseBlock(keyVerse)
                }
                if !study.crossReferences.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_cross_references"))
                    StudyFlowLayout(spacing: 8).callAsFunction {
                        ForEach(Array(study.crossReferences.enumerated()), id: \.offset) { _, reference in
                            crossReferenceChip(reference)
                        }
                    }
                }
                if !study.reflectionQuestions.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_reflection"))
                    reflectionCard(study.reflectionQuestions)
                }
                StudyDisclaimer(strings: strings)
                    .padding(.top, 12)
            }
            .padding(.horizontal, 16)
            .padding(.top, isWide ? 20 : 12)
            .padding(.bottom, 24)
            .frame(maxWidth: studyContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if !isWide {
                floatingChatButton
            }
        }
    }

    private var chatButton: some View {
        Button {
            onEvent(ChapterStudyUiEventOnAskAiClick.shared)
        } label: {
            Label(strings.text("chapter_chat"), systemImage: "bubble.left.and.text.bubble.right")
                .fontWeight(.semibold)
        }
    }

    /// The screen's one filled control, floating over a fade of the study rather than on a bar.
    private var floatingChatButton: some View {
        HStack {
            Spacer()
            chatButton
                .studyMainButtonStyle()
                .shadow(color: .black.opacity(0.15), radius: 8, y: 2)
        }
        .padding(.horizontal, 16)
        .padding(.top, 24)
        .padding(.bottom, 8)
        .background {
            LinearGradient(
                colors: [Color(uiColor: .systemGroupedBackground).opacity(0), Color(uiColor: .systemGroupedBackground)],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea(edges: .bottom)
            .allowsHitTesting(false)
        }
    }

    private func outlineCard(_ outline: [OutlineSectionModel]) -> some View {
        VStack(spacing: 0) {
            ForEach(Array(outline.enumerated()), id: \.offset) { index, section in
                if index > 0 {
                    Divider()
                }
                outlineRow(section)
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 4)
        .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: studyCardCornerRadius))
    }

    private func outlineRow(_ section: OutlineSectionModel) -> some View {
        Button {
            onEvent(ChapterStudyUiEventOnOutlineSectionClick(section: section))
        } label: {
            HStack(spacing: 12) {
                Text(
                    NativeVerseReferences.shared.getVerseRangeLabel(
                        startVerse: section.startVerse,
                        endVerse: section.endVerse
                    )
                )
                    .font(.body.bold())
                    .foregroundStyle(Color.accentColor)
                    .frame(minWidth: 52, alignment: .leading)
                Text(section.title)
                    .font(.body)
                    .foregroundStyle(.primary)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                DisclosureChevron()
            }
            .padding(.vertical, 12)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    /// The verse in the reader's serif, straight on the page: Scripture is the content, not a card of it.
    private func keyVerseBlock(_ keyVerse: KeyVerseModel) -> some View {
        let reference = strings.verseReference(
            bookId: state.bookId,
            chapterNumber: state.chapterNumber,
            startVerse: keyVerse.startVerse,
            endVerse: keyVerse.endVerse
        )
        return VStack(alignment: .leading, spacing: 10) {
            if let verseText = loaded.keyVerseText {
                Text(verseText)
                    .font(.system(.title3, design: .serif).italic())
                    .lineSpacing(4)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            Text(strings.keyVerseCaption(reference: reference, note: keyVerse.note))
                .font(.subheadline)
                .foregroundStyle(.secondary)
            Button {
                onEvent(ChapterStudyUiEventOnShareKeyVerseClick.shared)
            } label: {
                Label(strings.text("chapter_share"), systemImage: "square.and.arrow.up")
                    .font(.subheadline.weight(.semibold))
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .padding(.top, 2)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func crossReferenceChip(_ reference: CrossReferenceModel) -> some View {
        Button {
            onEvent(ChapterStudyUiEventOnCrossReferenceClick(reference: reference))
        } label: {
            Text(
                strings.verseReference(
                    bookId: reference.bookId,
                    chapterNumber: reference.chapterNumber,
                    startVerse: reference.startVerse,
                    endVerse: reference.endVerse
                )
            )
            .font(.subheadline.weight(.medium))
            .foregroundStyle(Color.accentColor)
            .studyChip()
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private func reflectionCard(_ questions: [String]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            ForEach(Array(questions.enumerated()), id: \.offset) { _, question in
                Label {
                    Text(question)
                        .font(.body)
                        .frame(maxWidth: .infinity, alignment: .leading)
                } icon: {
                    Image(systemName: "questionmark.circle")
                        .foregroundStyle(Color.accentColor)
                }
            }
        }
        .studyCard()
    }
}

private extension View {
    /// A chip of the study: a hairline capsule, so a row of them never competes with the cards.
    func studyChip() -> some View {
        padding(.horizontal, 12)
            .padding(.vertical, 6)
            .overlay(Capsule().strokeBorder(Color(uiColor: .separator)))
    }
}

private extension ChapterStudyUiState {
    /// The ViewModel resolves the chapter's localized reference, so the title never shows the chapter without its book
    /// while the book names for the study's other references still load.
    func chapterReference(_ strings: StudyText) -> String {
        chapterLabel ?? strings.chapterReference(bookId: bookId, chapterNumber: chapterNumber)
    }
}
