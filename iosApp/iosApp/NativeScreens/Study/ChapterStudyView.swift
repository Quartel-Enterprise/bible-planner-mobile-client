import Shared
import SwiftUI

/// The AI study of one chapter: the offer to generate it, its progress or failure, and the study itself.
struct ChapterStudyView: View {
    let model: ChapterStudyScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = StudyText(localization: localization, bookNames: bookNames)
        Group {
            if let state = model.state {
                ChapterStudyContent(state: state, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .background(Color(.systemGroupedBackground))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button {
                    NativeNavigator.shared.navigateBack()
                } label: {
                    Image(systemName: "chevron.backward")
                }
                .accessibilityLabel(strings.text("back"))
            }
            ToolbarItem(placement: .principal) {
                VStack(spacing: 0) {
                    Text(strings.text("chapter_title"))
                        .font(.headline)
                    if let state = model.state {
                        Text(strings.chapterReference(bookId: state.bookId, chapterNumber: state.chapterNumber))
                            .font(.caption)
                            .foregroundStyle(Color.accentColor)
                    }
                }
                .accessibilityElement(children: .combine)
                .accessibilityAddTraits(.isHeader)
            }
        }
        .environment(\.locale, localization.locale)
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
            let chapter = strings.chapterReference(bookId: state.bookId, chapterNumber: state.chapterNumber)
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
            ChapterStudyLoadedView(state: state, loaded: loaded, strings: strings, onEvent: onEvent)
        } else {
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }
}

private struct ChapterStudyLoadedView: View {
    let state: ChapterStudyUiState
    let loaded: ChapterStudyContentUiStateLoaded
    let strings: StudyText
    let onEvent: (any ChapterStudyUiEvent) -> Void

    var body: some View {
        let study = loaded.study
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                StudySectionLabel(text: strings.text("chapter_section_summary"), isFirst: true)
                StudyExpandableText(text: study.summary, strings: strings)
                StudySectionLabel(text: strings.text("chapter_section_context"))
                Text(study.context)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if !study.outline.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_outline"))
                    ForEach(Array(study.outline.enumerated()), id: \.offset) { _, section in
                        outlineRow(section)
                    }
                }
                if !study.peopleAndPlaces.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_people_and_places"))
                    StudyFlowLayout().callAsFunction {
                        ForEach(Array(study.peopleAndPlaces.enumerated()), id: \.offset) { _, name in
                            Text(name)
                                .font(.footnote)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .overlay(Capsule().strokeBorder(Color(.separator)))
                        }
                    }
                }
                if let keyVerse = study.keyVerse {
                    StudySectionLabel(
                        text: strings.format(
                            "chapter_section_key_verse",
                            "\(state.chapterNumber):" + StudyText.verseRangeLabel(
                                startVerse: keyVerse.startVerse,
                                endVerse: keyVerse.endVerse
                            )
                        )
                    )
                    keyVerseCard(keyVerse)
                }
                if !study.crossReferences.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_cross_references"))
                    StudyFlowLayout().callAsFunction {
                        ForEach(Array(study.crossReferences.enumerated()), id: \.offset) { _, reference in
                            crossReferenceChip(reference)
                        }
                    }
                }
                if !study.reflectionQuestions.isEmpty {
                    StudySectionLabel(text: strings.text("chapter_section_reflection"))
                    ForEach(Array(study.reflectionQuestions.enumerated()), id: \.offset) { _, question in
                        reflectionCard(question)
                    }
                }
                StudyDisclaimer(strings: strings)
                    .padding(.top, 16)
            }
            .padding(.horizontal, 18)
            .padding(.top, 12)
            .padding(.bottom, 24)
            .frame(maxWidth: studyContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .safeAreaInset(edge: .bottom) {
            HStack {
                Spacer()
                Button {
                    onEvent(ChapterStudyUiEventOnAskAiClick.shared)
                } label: {
                    Label(strings.text("chapter_chat"), systemImage: "bubble.left.and.text.bubble.right")
                        .fontWeight(.semibold)
                        .padding(.horizontal, 6)
                        .padding(.vertical, 4)
                }
                .buttonStyle(.borderedProminent)
                .buttonBorderShape(.capsule)
                .controlSize(.large)
                .shadow(color: .black.opacity(0.15), radius: 8, y: 2)
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 8)
        }
    }

    private func outlineRow(_ section: OutlineSectionModel) -> some View {
        Button {
            onEvent(ChapterStudyUiEventOnOutlineSectionClick(section: section))
        } label: {
            HStack(spacing: 12) {
                Text(StudyText.verseRangeLabel(startVerse: section.startVerse, endVerse: section.endVerse))
                    .font(.caption.bold())
                    .foregroundStyle(Color.accentColor)
                    .frame(minWidth: 38, alignment: .leading)
                Text(section.title)
                    .font(.subheadline)
                    .foregroundStyle(.primary)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                DisclosureChevron()
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 11)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
            .contentShape(RoundedRectangle(cornerRadius: 12))
        }
        .buttonStyle(.plain)
    }

    private func keyVerseCard(_ keyVerse: KeyVerseModel) -> some View {
        let reference = strings.verseReference(
            bookId: state.bookId,
            chapterNumber: state.chapterNumber,
            startVerse: keyVerse.startVerse,
            endVerse: keyVerse.endVerse
        )
        return VStack(alignment: .leading, spacing: 10) {
            if let verseText = loaded.keyVerseText {
                Text(verseText)
                    .font(.system(.body, design: .serif).italic())
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            Text(strings.keyVerseCaption(reference: reference, note: keyVerse.note))
                .font(.footnote.weight(.semibold))
                .foregroundStyle(Color.accentColor)
            Button {
                onEvent(ChapterStudyUiEventOnShareKeyVerseClick.shared)
            } label: {
                Label(strings.text("chapter_share"), systemImage: "square.and.arrow.up")
            }
            .buttonStyle(.bordered)
            .padding(.top, 2)
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 14))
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
            .font(.footnote.weight(.medium))
            .foregroundStyle(Color.accentColor)
            .padding(.horizontal, 13)
            .padding(.vertical, 7)
            .background(Color(.tertiarySystemFill), in: Capsule())
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private func reflectionCard(_ question: String) -> some View {
        Label {
            Text(question)
                .font(.subheadline)
                .frame(maxWidth: .infinity, alignment: .leading)
        } icon: {
            Image(systemName: "questionmark.circle")
                .foregroundStyle(Color.accentColor)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 12))
    }
}
