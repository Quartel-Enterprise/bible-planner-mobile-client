import Shared
import SwiftUI

/// The player outside its sheet, in the pane beside a wide reader: what it says while nothing plays, and how it
/// starts the reader's chapter.
struct ListeningPlayerEmbedding {
    let emptyTitle: String
    let emptyText: String
    let onListen: () -> Void
}

/// The listening player sheet: the verse being read, the position in the chapter, the playback controls, and the
/// speed, sleep timer, auto-next and word highlight settings.
struct ListeningPlayerView: View {
    let model: ListeningPlayerScreenModel
    /// Nil in the sheet, which has a bar with Done and keeps the last chapter while it slides away.
    var embedded: ListeningPlayerEmbedding? = nil
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]
    @State private var displayPostScriptName: String?

    var body: some View {
        let strings = ListeningText(localization: localization, bookNames: bookNames)
        Group {
            if let embedded {
                embeddedPlayer(embedded, strings: strings)
            } else {
                sheetPlayer(strings: strings)
            }
        }
        .environment(\.locale, localization.locale)
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let names = try? await NativeBookNames.shared.load() {
                bookNames = names
            }
            displayPostScriptName = await ReaderFontRegistry.shared.postScriptName(for: ReaderFaces.displayFontName)
        }
    }

    /// The pane shows only a chapter that plays now: once listening stops, it offers to start again.
    @ViewBuilder
    private func embeddedPlayer(_ embedded: ListeningPlayerEmbedding, strings: ListeningText) -> some View {
        if let state = model.state, let player = state.player {
            ListeningPlayerList(
                state: state,
                player: player,
                strings: strings,
                displayPostScriptName: displayPostScriptName,
                showsTitle: true,
                onEvent: model.send
            )
        } else if model.state != nil {
            ContentUnavailableView {
                Label(embedded.emptyTitle, systemImage: "headphones")
            } description: {
                Text(embedded.emptyText)
            } actions: {
                Button(strings.text("listen"), action: embedded.onListen)
                    .buttonStyle(.bordered)
                    .buttonBorderShape(.capsule)
            }
        } else {
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    private func sheetPlayer(strings: ListeningText) -> some View {
        NavigationStack {
            Group {
                if let state = model.state, let player = model.player {
                    ListeningPlayerList(
                        state: state,
                        player: player,
                        strings: strings,
                        displayPostScriptName: displayPostScriptName,
                        onEvent: model.send
                    )
                    .navigationTitle(strings.chapterTitle(player.chapter))
                    .toolbar {
                        // Always the bar's own item, so the title shows the same with and without the caption: the
                        // Mac's sheet bridges only toolbar items, not the navigation title. In the reading of today
                        // the caption under the title says where the chapter stands in it.
                        ToolbarItem(placement: .principal) {
                            VStack(spacing: 0) {
                                Text(strings.chapterTitle(player.chapter))
                                    .font(.headline)
                                    .lineLimit(1)
                                if let caption = strings.dayCaption(player) {
                                    Text(caption)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                        .lineLimit(1)
                                        .minimumScaleFactor(0.8)
                                }
                            }
                            .accessibilityElement(children: .combine)
                            .accessibilityAddTraits(.isHeader)
                        }
                    }
                } else {
                    ProgressView()
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("done")) {
                        model.send(ChapterListeningPlayerUiEventOnDismiss.shared)
                    }
                }
            }
        }
    }
}

private struct ListeningPlayerList: View {
    let state: ChapterListeningPlayerUiState
    let player: ListeningPlayerUiModel
    let strings: ListeningText
    let displayPostScriptName: String?
    /// In the pane beside the reader, which has no bar to name the chapter: the list opens with it.
    var showsTitle = false
    let onEvent: (any ChapterListeningPlayerUiEvent) -> Void

    @ScaledMetric(relativeTo: .title3) private var verseSize: CGFloat = 20
    /// The slider's position while the person drags it, so playback doesn't pull it back mid-drag.
    @State private var draggedFraction: Double?
    @State private var isDragging = false

    var body: some View {
        let status = ListeningStatusKind(player.status)
        List {
            Section {
                if showsTitle {
                    titleRow
                }
                if status == .nextLocked {
                    lockedCard
                }
                if let copy = status.unavailableCopy {
                    unavailableCard(copy)
                }
                currentVerse
            }
            Section {
                position
                controls(status: status)
            }
            settings
        }
        .groupedList()
    }

    // MARK: Now reading

    private var titleRow: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(strings.chapterTitle(player.chapter))
                .font(.title3.bold())
            if let caption = strings.dayCaption(player) {
                Text(caption)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isHeader)
    }

    private var lockedCard: some View {
        HStack(spacing: 12) {
            Label(
                strings.format("locked_sheet", strings.chapterTitle(player.lockedChapter ?? player.chapter)),
                systemImage: "lock.fill"
            )
            .frame(maxWidth: .infinity, alignment: .leading)
            Button(strings.text("unlock")) {
                onEvent(ChapterListeningPlayerUiEventOnUnlockClick.shared)
            }
            .buttonStyle(.borderedProminent)
        }
    }

    private func unavailableCard(_ copy: ListeningUnavailableCopy) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Label {
                VStack(alignment: .leading, spacing: 2) {
                    Text(copy.title(strings, versionAbbreviation: player.versionAbbreviation))
                        .font(.headline)
                    Text(copy.body(strings))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            } icon: {
                Image(systemName: copy.symbol)
                    .foregroundStyle(.secondary)
            }
            if let actionKey = copy.actionKey {
                Button(strings.text(actionKey)) {
                    onEvent(ChapterListeningPlayerUiEventOnUnavailableActionClick.shared)
                }
                .buttonStyle(.bordered)
            }
        }
    }

    private var currentVerse: some View {
        VStack(alignment: .leading, spacing: 6) {
            // Before a verse plays the reference is the chapter's, which the pane's title row says already.
            if !showsTitle || player.verseNumber != nil {
                Text(strings.verseReference(player.chapter, verseNumber: player.verseNumber))
                    .font(.headline)
            }
            if let verseText = player.verseText {
                Text(spokenVerse(verseText))
                    .font(verseFont)
                    .lineSpacing(4)
                    .contentTransition(.opacity)
                    .animation(.easeInOut(duration: 0.2), value: player.verseNumber)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }

    private var verseFont: Font {
        guard let displayPostScriptName else { return .system(size: verseSize, design: .serif) }
        return .custom(displayPostScriptName, fixedSize: verseSize)
    }

    /// Without word timings nothing marks the words, so the verse shows plain.
    private func spokenVerse(_ text: String) -> AttributedString {
        var attributed = AttributedString(text)
        if state.isWordHighlightEnabled, player.hasWordTimings, let span = player.spokenWordSpan,
           span.targetKind == .verse {
            ListeningWordStyle.apply(span.range(in: text, isTextUntrimmed: false), to: &attributed)
        }
        return attributed
    }

    // MARK: Playback

    private var position: some View {
        VStack(spacing: 4) {
            Slider(
                value: Binding(
                    get: { draggedFraction ?? Double(min(max(player.progress, 0), 1)) },
                    set: { fraction in
                        draggedFraction = fraction
                        // VoiceOver's adjustments don't drag, so they seek right away.
                        if !isDragging {
                            seek(to: fraction)
                        }
                    }
                ),
                in: 0...1
            ) { isEditing in
                isDragging = isEditing
                if !isEditing, let draggedFraction {
                    seek(to: draggedFraction)
                }
            }
            .disabled(player.verseCount == 0)
            .accessibilityLabel(strings.text("position"))
            .accessibilityValue(verseOfText)
            HStack {
                Text(verseOfText)
                Spacer()
                Text(strings.format("time_remaining", player.elapsedClockText, player.remainingClockText))
                    .monospacedDigit()
            }
            .font(.caption)
            .foregroundStyle(.secondary)
            .accessibilityHidden(true)
        }
    }

    private var verseOfText: String {
        strings.format("verse_of", Int(player.verseNumber?.int32Value ?? 0), Int(player.verseCount))
    }

    private func seek(to fraction: Double) {
        onEvent(ChapterListeningPlayerUiEventOnSeek(fraction: Float(fraction)))
        draggedFraction = nil
    }

    private func controls(status: ListeningStatusKind) -> some View {
        let isPlaying = status == .playing
        return HStack {
            controlButton("backward.end.fill", label: "previous_chapter", isEnabled: state.previousChapter != nil) {
                onEvent(ChapterListeningPlayerUiEventOnPreviousChapterClick.shared)
            }
            controlButton("backward.fill", label: "previous_verse") {
                onEvent(ChapterListeningPlayerUiEventOnPreviousVerseClick.shared)
            }
            Button {
                onEvent(ChapterListeningPlayerUiEventOnPlayPauseClick.shared)
            } label: {
                ZStack {
                    if status == .preparing {
                        ProgressView()
                            .tint(.white)
                    } else {
                        Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                            .font(.title)
                            .contentTransition(.symbolEffect(.replace))
                    }
                }
                .frame(width: 64, height: 64)
            }
            .buttonStyle(.borderedProminent)
            .buttonBorderShape(.circle)
            .disabled(status == .nextLocked)
            .accessibilityLabel(strings.text(isPlaying ? "pause" : "play"))
            .frame(maxWidth: .infinity)
            controlButton("forward.fill", label: "next_verse") {
                onEvent(ChapterListeningPlayerUiEventOnNextVerseClick.shared)
            }
            controlButton("forward.end.fill", label: "next_chapter", isEnabled: state.nextChapter != nil) {
                onEvent(ChapterListeningPlayerUiEventOnNextChapterClick.shared)
            }
        }
        // Several buttons in one row, so each takes its own taps rather than the whole row's.
        .buttonStyle(.borderless)
        .padding(.vertical, 8)
    }

    private func controlButton(
        _ symbol: String,
        label: String,
        isEnabled: Bool = true,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.title3)
                .frame(minWidth: 44, minHeight: 44)
        }
        .disabled(!isEnabled)
        .accessibilityLabel(strings.text(label))
        .frame(maxWidth: .infinity)
    }

    // MARK: Settings

    @ViewBuilder
    private var settings: some View {
        Section {
            Picker(strings.text("speed"), selection: speedSelection) {
                ForEach(state.speedOptions.map(\.floatValue), id: \.self) { speed in
                    Text(strings.speed(speed)).tag(speed)
                }
            }
            .pickerStyle(.segmented)
        } header: {
            Text(strings.text("speed"))
        }
        Section {
            Picker(strings.text("sleep_timer"), selection: sleepTimerSelection) {
                ForEach(ListeningSleepTimerKind.allCases, id: \.self) { kind in
                    Text(strings.sleepTimerOption(kind.option)).tag(kind)
                }
            }
            .pickerStyle(.menu)
        } footer: {
            Text(sleepTimerFooter)
        }
        Section {
            Toggle(strings.text("auto_next"), isOn: autoNextBinding)
                .tint(.accentColor)
                .disabled(state.isAutoNextLocked)
        } footer: {
            Text(autoNextFooter)
        }
        Section {
            Toggle(strings.text("word_highlight"), isOn: wordHighlightBinding)
                .tint(.accentColor)
        } footer: {
            Text(strings.text(state.isWordHighlightEnabled ? "word_highlight_on" : "word_highlight_off"))
        }
        // What the chapter is narrated from, under everything one acts on, in a footer of its own so it doesn't read
        // as part of a setting. A chapter that hasn't loaded has no verse count or length to say yet.
        Section {
        } footer: {
            VStack(spacing: 4) {
                if player.verseCount > 0 {
                    Text(
                        strings.format(
                            "sheet_subtitle",
                            player.versionAbbreviation,
                            Int(player.verseCount),
                            player.totalClockText
                        )
                    )
                }
                Label(strings.text("ai_voice"), systemImage: "waveform")
            }
            .frame(maxWidth: .infinity)
            .multilineTextAlignment(.center)
        }
    }

    private var speedSelection: Binding<Float> {
        Binding(
            get: { state.speed },
            set: { speed in onEvent(ChapterListeningPlayerUiEventOnSpeedClick(speed: speed)) }
        )
    }

    private var sleepTimerSelection: Binding<ListeningSleepTimerKind> {
        Binding(
            get: { ListeningSleepTimerKind(state.sleepTimer.selectedOption) },
            set: { kind in onEvent(ChapterListeningPlayerUiEventOnSleepTimerClick(option: kind.option)) }
        )
    }

    private var autoNextBinding: Binding<Bool> {
        Binding(
            get: { state.isAutoNextEnabled },
            set: { isEnabled in onEvent(ChapterListeningPlayerUiEventOnAutoNextToggle(isEnabled: isEnabled)) }
        )
    }

    private var wordHighlightBinding: Binding<Bool> {
        Binding(
            get: { state.isWordHighlightEnabled },
            set: { isEnabled in onEvent(ChapterListeningPlayerUiEventOnWordHighlightToggle(isEnabled: isEnabled)) }
        )
    }

    private var sleepTimerFooter: String {
        if let remaining = state.sleepTimer.remainingClockText {
            return strings.format("sleep_timer_pauses_in", remaining)
        }
        if ListeningSleepTimerKind(state.sleepTimer.selectedOption) == .endOfChapter {
            return strings.text("sleep_timer_stops_at_end")
        }
        return strings.text("sleep_timer_off")
    }

    private var autoNextFooter: String {
        if state.isAutoNextLocked {
            return strings.text("auto_next_day")
        }
        if state.isAutoNextEnabled, let next = state.nextChapter {
            return strings.format("auto_next_on", strings.chapterTitle(next))
        }
        return strings.text("auto_next_off")
    }
}
