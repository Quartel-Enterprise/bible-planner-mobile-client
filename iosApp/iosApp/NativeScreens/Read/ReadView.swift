import Shared
import SwiftUI

/// A Bible chapter, or several in vertical reading: the text, its verse selection and notes, the chapter's read
/// state and the way to the chapters around it, and listening to it.
struct ReadView: View {
    let model: ReadScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = ReadText(localization: localization, bookNames: bookNames)
        Group {
            if let state = model.state {
                ReadContent(
                    model: model,
                    state: state,
                    strings: strings,
                    listeningStrings: ListeningText(localization: localization, bookNames: bookNames)
                )
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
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

private struct ReadContent: View {
    /// The widest the text gets, so lines stay easy to follow on an iPad.
    private static let readingColumnMaxWidth: CGFloat = 680
    /// Where following puts the verse being read: under the top of the text, so the verses before it give context.
    private static let followAnchor = UnitPoint(x: 0.5, y: 0.3)
    private static let noticeDuration: Duration = .seconds(4)

    let model: ReadScreenModel
    let state: ReadUiState
    let strings: ReadText
    let listeningStrings: ListeningText

    /// The appearance settings' text size scaled by Dynamic Type, as a percentage.
    @ScaledMetric(relativeTo: .body) private var typeScale: CGFloat = 100
    @State private var topItem: ReadItemID?
    @State private var bottomBarHeight: CGFloat = 0
    @State private var flash = ReadVerseFlash()
    @State private var faces = ReaderFaces()
    @State private var follow = ReadListeningFollow()
    /// The `sleepTimerEndedCount` whose notice shows, until it times out.
    @State private var shownSleepNotice: Int?

    var body: some View {
        let style = ReadTextStyle(
            fontSize: CGFloat(state.settings.fontSizeSp) * typeScale / 100,
            design: ReaderFontKind(name: state.settings.font.name).design,
            faces: faces
        )
        let rows = (state.content as? ReadContentUiStateSuccess).map {
            ReadRow.rows(state: state, chapters: $0.chapters)
        }
        // Vertical reading has no single chapter to act on, and each chapter ends with its own read button.
        let showsBottomBar = !state.settings.isVerticalReadingEnabled
        let miniPlayer = model.listening?.player
        text(style: style, rows: rows ?? [])
            .overlay(alignment: .bottom) {
                listeningOverlay(rows: rows ?? [])
                    .frame(maxWidth: Self.readingColumnMaxWidth)
                    .padding(.horizontal, 14)
                    .padding(.bottom, 12)
            }
            .navigationTitle(isTitleShown ? visibleChapterTitle : "")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { toolbarContent }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                VStack(spacing: 0) {
                    if let miniPlayer {
                        ListeningMiniPlayer(player: miniPlayer, strings: listeningStrings, onEvent: model.sendListening)
                    }
                    if showsBottomBar {
                        ReadBottomBar(header: state.header, strings: strings, onEvent: model.send) {
                            if isListenAvailable, !model.isWide {
                                bottomBarListenButton
                            }
                        }
                    }
                }
                .onGeometryChange(for: CGFloat.self) { proxy in
                    proxy.size.height + proxy.safeAreaInsets.bottom
                } action: { height in
                    bottomBarHeight = height
                }
            }
            .overlay {
                if state.settings.isRulerEnabled {
                    // Below the navigation bar, so the band starts over the text rather than under the bar.
                    ReadingRulerOverlay(
                        lineHeight: style.lineHeight,
                        lines: Int(state.settings.rulerLines),
                        strings: strings,
                        onDismiss: { model.send(ReadUiEventOnRulerDismissClick.shared) }
                    )
                    .ignoresSafeArea(edges: .bottom)
                }
            }
            // Nothing at the bottom reserves nothing, so the shared snackbars don't float over an empty band.
            .onChange(of: showsBottomBar || miniPlayer != nil ? bottomBarHeight : 0, initial: true) { _, height in
                model.reportBottomBarHeight(height)
            }
            .onChange(of: visibleChapter, initial: true) { _, chapter in
                model.reportVisibleChapter(chapter)
            }
            .onChange(of: miniPlayer == nil) { _, isStopped in
                // A new listening session starts by following the verse being read again.
                if isStopped {
                    follow.isFollowing = true
                }
            }
            .onChange(of: model.sleepTimerEndedCount) { _, count in
                showSleepNotice(count)
            }
            .task(id: state.settings.font.name) {
                await loadFaces(fontName: state.settings.font.name)
            }
    }

    // MARK: Text

    @ViewBuilder
    private func text(style: ReadTextStyle, rows: [ReadRow]) -> some View {
        if let success = state.content as? ReadContentUiStateSuccess {
            chapters(success.chapters, rows: rows, style: style)
        } else if let error = state.content as? any ReadContentUiStateError {
            ReadErrorView(header: state.header, error: error, strings: strings, onEvent: model.send)
        } else {
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    private func chapters(_ chapters: [ReadChapterUiModel], rows: [ReadRow], style: ReadTextStyle) -> some View {
        let horizontalPadding: CGFloat = state.settings.isRulerEnabled ? 32 : 20
        let verseID = listeningVerseID
        return ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 0) {
                    ForEach(rows) { row in
                        rowView(row, chapters: chapters, style: style)
                    }
                }
                .scrollTargetLayout()
                .frame(maxWidth: Self.readingColumnMaxWidth)
                .padding(.horizontal, horizontalPadding)
                .frame(maxWidth: .infinity)
                .padding(.bottom, 16)
            }
            .scrollPosition(id: $topItem, anchor: .top)
            // A low threshold, so a verse taller than the screen still counts as in view.
            .onScrollTargetVisibilityChange(idType: ReadItemID.self, threshold: 0.05) { ids in
                follow.visibleIDs = Set(ids)
            }
            .onScrollPhaseChange { oldPhase, newPhase in
                follow.isUserScrolling = newPhase.isScrolling && newPhase != .animating
                // Only the reader's own scroll stops following, once it settles with the verse out of view.
                if newPhase == .idle, oldPhase == .interacting || oldPhase == .decelerating, let verseID {
                    follow.isFollowing = follow.visibleIDs.contains(verseID)
                }
            }
            .onChange(of: verseID) { _, verseID in
                guard let verseID, follow.isFollowing, !follow.isUserScrolling else { return }
                withAnimation(.easeInOut(duration: 0.45)) {
                    proxy.scrollTo(verseID, anchor: Self.followAnchor)
                }
            }
            .onChange(of: follow.backToVerseRequest) {
                guard let verseID else { return }
                withAnimation(.easeInOut(duration: 0.45)) {
                    proxy.scrollTo(verseID, anchor: Self.followAnchor)
                }
            }
            .onChange(of: ReadFocusRequest(state: state, hasChapters: !chapters.isEmpty), initial: true) { _, request in
                position(for: request, rows: rows)
            }
        }
    }

    @ViewBuilder
    private func rowView(_ row: ReadRow, chapters: [ReadChapterUiModel], style: ReadTextStyle) -> some View {
        switch row.kind {
        case .loading:
            ProgressView()
                .frame(maxWidth: .infinity)
                .padding(.vertical, 32)
        case let .header(chapter):
            VStack(spacing: 0) {
                ReadChapterHeader(
                    chapter: chapter,
                    faces: style.faces,
                    spokenTarget: listeningMark(for: chapter).span?.targetKind,
                    strings: strings
                )
                // Vertical reading has no bottom bar, so each chapter offers its own listen button.
                if isListenAvailable, state.settings.isVerticalReadingEnabled, !model.isWide,
                   let listening = model.listening {
                    ListenShortcutPill(
                        chapter: chapter,
                        listening: listening,
                        strings: listeningStrings,
                        onEvent: model.sendListening
                    )
                }
            }
            .onAppear {
                // Vertical reading loads the chapter before once the text's start shows; paged reading ignores it.
                if chapter === chapters.first, state.settings.isVerticalReadingEnabled {
                    model.send(ReadUiEventOnReachedStart.shared)
                }
            }
        case let .verse(chapter, verse):
            let mark = listeningMark(for: chapter)
            let isListening = mark.verseNumber == verse.number
            ReadVerseRow(
                verse: verse,
                style: style,
                isNoteMarkShown: state.settings.isNoteIconEnabled,
                flashOpacity: flash.opacity(chapter: ReadChapterKey(chapter), verseNumber: verse.number),
                isListening: isListening,
                spokenWord: isListening ? mark.span : nil,
                strings: strings,
                onTap: {
                    model.send(ReadUiEventOnVerseClick(chapter: chapter.chapter, verseNumber: verse.number))
                },
                onNoteTap: { noteMark in
                    model.send(ReadUiEventOnNoteIconClick(chapter: chapter.chapter, noteMark: noteMark))
                }
            )
        case let .study(chapter):
            ReadChapterStudyCard(
                chapterLabel: state.settings.isVerticalReadingEnabled
                    ? strings.chapterTitle(bookId: chapter.chapter.bookId, chapterNumber: chapter.chapter.chapterNumber)
                    : nil,
                strings: strings,
                onTap: {
                    model.send(
                        ReadUiEventOnChapterStudyClick(
                            bookId: chapter.chapter.bookId,
                            chapterNumber: chapter.chapter.chapterNumber,
                            source: .chapterEnd
                        )
                    )
                }
            )
            .padding(.top, 28)
        case let .end(chapter):
            ReadChapterEndRow(
                chapter: chapter,
                // Vertical reading has the next chapter right below, so only paged reading offers the arrows.
                suggestions: state.settings.isVerticalReadingEnabled ? nil : state.header.navigationSuggestions,
                strings: strings,
                onEvent: model.send
            )
            .onAppear {
                if chapter === chapters.last, state.settings.isVerticalReadingEnabled {
                    model.send(ReadUiEventOnReachedEnd.shared)
                }
            }
        }
    }

    /// Opens on the route's chapter, then brings a verse to focus (a note or study link's target) to the top and
    /// flashes it.
    private func position(for request: ReadFocusRequest, rows: [ReadRow]) {
        guard request.hasChapters else { return }
        if topItem == nil {
            // An explicit position keeps the text in place while vertical reading adds the chapter before above it.
            topItem = .header(ReadChapterKey(bookId: state.header.bookId, chapterNumber: state.header.chapterNumber))
        }
        guard let focus = state.verseFocus else { return }
        let chapter = ReadChapterKey(bookId: focus.bookId, chapterNumber: focus.chapterNumber)
        let verseNumbers = focus.verseNumbers.map(\.int32Value)
        if let firstVerse = verseNumbers.min(), rows.contains(where: { $0.id == .verse(chapter, firstVerse) }) {
            topItem = .verse(chapter, firstVerse)
            let generation = flash.start(chapter: chapter, verseNumbers: Set(verseNumbers))
            Task { @MainActor in
                try? await Task.sleep(for: ReadVerseFlash.holdDuration)
                flash.fadeOut(generation: generation)
            }
        }
        model.send(ReadUiEventOnVerseFocusShown.shared)
    }

    /// Registers the reader font and Lora from the shared resources; the system designs stand in until then, and for
    /// good if a file fails to load.
    private func loadFaces(fontName: String) async {
        let registry = ReaderFontRegistry.shared
        let display = await registry.postScriptName(for: ReaderFaces.displayFontName)
        var text: String?
        if ReaderFontKind(name: fontName) != .system {
            text = await registry.postScriptName(for: fontName)
        }
        faces = ReaderFaces(textPostScriptName: text, displayPostScriptName: display)
    }

    // MARK: Listening

    /// The listen buttons show only when remote config offers listening, and once there is text to listen to.
    private var isListenAvailable: Bool {
        model.listening?.isAvailable == true && state.content is ReadContentUiStateSuccess
    }

    private func player(for chapter: ReadChapterKey) -> ListeningPlayerUiModel? {
        guard let player = model.listening?.player else { return nil }
        return ReadChapterKey(bookId: player.chapter.bookId, chapterNumber: player.chapter.chapterNumber) == chapter
            ? player
            : nil
    }

    private func listen(to chapter: ReadChapterKey, source: ListeningEntrySource) {
        model.sendListening(
            ReadListeningUiEventOnListenClick(
                chapter: ChapterLocationModel(bookId: chapter.bookId, chapterNumber: chapter.chapterNumber),
                source: source
            )
        )
    }

    /// The verse being read in `chapter` and the word within it, while that chapter plays. The word's offsets belong
    /// to the narrated version's text, so a reader showing another version marks only the verse.
    private func listeningMark(for chapter: ReadChapterUiModel) -> ReadListeningMark {
        guard let player = player(for: ReadChapterKey(chapter)),
              ListeningStatusKind(player.status) != .finished
        else { return ReadListeningMark() }
        let isSameVersion = player.bibleVersionId.caseInsensitiveCompare(chapter.chapter.bibleVersionId) == .orderedSame
        return ReadListeningMark(
            verseNumber: player.verseNumber?.int32Value,
            span: isSameVersion ? player.spokenWordSpan : nil
        )
    }

    /// The row of the verse being read, while it plays in a chapter on screen.
    private var listeningVerseID: ReadItemID? {
        guard let player = model.listening?.player,
              ListeningStatusKind(player.status) != .finished,
              let verseNumber = player.verseNumber?.int32Value,
              let success = state.content as? ReadContentUiStateSuccess
        else { return nil }
        let chapter = ReadChapterKey(bookId: player.chapter.bookId, chapterNumber: player.chapter.chapterNumber)
        guard success.chapters.contains(where: { ReadChapterKey($0) == chapter }) else { return nil }
        return .verse(chapter, verseNumber)
    }

    @ViewBuilder
    private func listeningOverlay(rows: [ReadRow]) -> some View {
        VStack(spacing: 10) {
            if shownSleepNotice != nil {
                ListeningNotice(text: listeningStrings.text("sleep_timer_ended"))
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
            if let offer = model.listening?.finishOffer {
                ListeningFinishOfferCard(
                    offer: offer,
                    strings: listeningStrings,
                    onMarkRead: {
                        model.send(
                            ReadUiEventOnListeningMarkReadClick(
                                bookId: offer.chapter.bookId,
                                chapterNumber: offer.chapter.chapterNumber
                            )
                        )
                    },
                    onDismiss: { model.sendListening(ReadListeningUiEventOnFinishOfferDismissClick.shared) }
                )
                .transition(.move(edge: .bottom).combined(with: .opacity))
            } else if !follow.isFollowing, let verseID = listeningVerseID,
                      case let .verse(chapter, verseNumber) = verseID {
                ListeningBackToVerseChip(
                    verseLabel: "\(chapter.chapterNumber):\(verseNumber)",
                    isVerseAbove: isRow(verseID, above: follow.visibleIDs, in: rows),
                    strings: listeningStrings,
                    action: {
                        follow.isFollowing = true
                        follow.backToVerseRequest += 1
                        model.sendListening(ReadListeningUiEventOnBackToVerseClick.shared)
                    }
                )
                .transition(.opacity)
            }
        }
        .animation(.snappy, value: model.listening?.finishOffer != nil)
        .animation(.snappy, value: shownSleepNotice)
        .animation(.snappy, value: follow.isFollowing)
    }

    /// Whether `id`'s row comes before the rows on screen.
    private func isRow(_ id: ReadItemID, above visibleIDs: Set<ReadItemID>, in rows: [ReadRow]) -> Bool {
        guard let index = rows.firstIndex(where: { $0.id == id }),
              let firstVisible = rows.firstIndex(where: { visibleIDs.contains($0.id) })
        else { return false }
        return index < firstVisible
    }

    private func showSleepNotice(_ count: Int) {
        let text = listeningStrings.text("sleep_timer_ended")
        AccessibilityNotification.Announcement(text).post()
        shownSleepNotice = count
        Task { @MainActor in
            try? await Task.sleep(for: Self.noticeDuration)
            if shownSleepNotice == count {
                shownSleepNotice = nil
            }
        }
    }

    private var bottomBarListenButton: some View {
        let chapter = ReadChapterKey(bookId: state.header.bookId, chapterNumber: state.header.chapterNumber)
        let player = player(for: chapter)
        return ListenToggleButton(
            isActive: player != nil,
            isPlaying: player.map { ListeningStatusKind($0.status) == .playing } ?? false,
            strings: listeningStrings,
            action: { listen(to: chapter, source: .bottomBar) }
        )
    }

    // MARK: Title

    /// The chapter at the top of the text, or the route's before the list reports one.
    private var visibleChapter: ReadChapterKey {
        if let chapter = topItem?.chapter {
            return chapter
        }
        // The loading row above the text belongs to its first chapter.
        if topItem == .loadingPrevious, let first = (state.content as? ReadContentUiStateSuccess)?.chapters.first {
            return ReadChapterKey(first)
        }
        return ReadChapterKey(bookId: state.header.bookId, chapterNumber: state.header.chapterNumber)
    }

    private var visibleChapterTitle: String {
        strings.chapterTitle(bookId: visibleChapter.bookId, chapterNumber: visibleChapter.chapterNumber)
    }

    /// The chapter's big header names it at the top of the text, so the title appears once that has scrolled away.
    private var isTitleShown: Bool {
        guard let topItem, topItem != .loadingPrevious else { return false }
        guard let success = state.content as? ReadContentUiStateSuccess, let first = success.chapters.first else {
            return false
        }
        return topItem != .header(ReadChapterKey(first))
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private var toolbarContent: some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button {
                model.send(ReadUiEventOnArrowBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        ToolbarItemGroup(placement: .topBarTrailing) {
            // Laid out wide, the listen button moves up here, for the chapter at the top of the text.
            if isListenAvailable, model.isWide {
                toolbarListenButton
            }
            Button {
                model.send(ReadUiEventOnAppearanceClick.shared)
            } label: {
                Label(strings.text("reader_appearance"), systemImage: "textformat.size")
            }
            if !state.isChapterStudyBeside {
                studyButton
            }
            Button {
                model.send(ReadUiEventManageBibleVersions.shared)
            } label: {
                if let abbreviation = state.header.loadedVersionAbbreviation {
                    Text(abbreviation)
                        .font(.subheadline.weight(.semibold))
                } else {
                    ProgressView()
                }
            }
            .accessibilityLabel(strings.text("change_bible_version"))
            .accessibilityValue(state.header.loadedVersionAbbreviation ?? "")
        }
    }

    private var toolbarListenButton: some View {
        let chapter = visibleChapter
        let player = player(for: chapter)
        let isPlaying = player.map { ListeningStatusKind($0.status) == .playing } ?? false
        return Button {
            listen(to: chapter, source: .header)
        } label: {
            Label(
                listeningStrings.text(player == nil ? "listen" : "open_player"),
                systemImage: isPlaying ? "waveform" : (player == nil ? "headphones" : "headphones.circle.fill")
            )
            .symbolEffect(.variableColor.iterative, isActive: isPlaying)
        }
    }

    @ViewBuilder
    private var studyButton: some View {
        if state.isOpeningChapterStudy {
            ProgressView()
                .accessibilityLabel(strings.text("chapter_study"))
        } else {
            Button {
                model.send(
                    ReadUiEventOnChapterStudyClick(
                        bookId: visibleChapter.bookId,
                        chapterNumber: visibleChapter.chapterNumber,
                        source: .topBar
                    )
                )
            } label: {
                Label(strings.text("chapter_study"), systemImage: "sparkles")
            }
        }
    }
}

/// Where the reader stands with the verse being read: it follows that verse until the reader scrolls it out of view.
private struct ReadListeningFollow {
    var isFollowing = true
    var isUserScrolling = false
    var visibleIDs: Set<ReadItemID> = []
    /// Goes up by one on each tap on the back-to-verse chip, which the list answers by scrolling to the verse.
    var backToVerseRequest = 0
}

/// The verse being read in a chapter, and the word within it.
struct ReadListeningMark {
    var verseNumber: Int32?
    var span: ListeningWordSpanUiModel?
}

/// What makes the reader position its text again: the chapters arriving, or a new verse to focus.
private struct ReadFocusRequest: Equatable {
    let hasChapters: Bool
    let focusBook: String?
    let focusChapter: Int32?
    let focusVerses: [Int32]

    init(state: ReadUiState, hasChapters: Bool) {
        self.hasChapters = hasChapters
        focusBook = state.verseFocus?.bookId.name
        focusChapter = state.verseFocus?.chapterNumber
        focusVerses = state.verseFocus?.verseNumbers.map(\.int32Value) ?? []
    }
}

/// Flashes the verses a link focused, as the shared reader does: in, hold, then out.
struct ReadVerseFlash {
    /// The fade in and the hold before the fade out.
    static let holdDuration: Duration = .milliseconds(1250)
    private static let maxOpacity = 0.22

    private var chapter: ReadChapterKey?
    private var verseNumbers: Set<Int32> = []
    private var isLit = false
    private var generation = 0

    func opacity(chapter: ReadChapterKey, verseNumber: Int32) -> Double {
        guard isLit, chapter == self.chapter, verseNumbers.contains(verseNumber) else { return 0 }
        return Self.maxOpacity
    }

    /// Lights the verses and returns the flash's generation, which `fadeOut` needs so a newer flash isn't cut short.
    mutating func start(chapter: ReadChapterKey, verseNumbers: Set<Int32>) -> Int {
        self.chapter = chapter
        self.verseNumbers = verseNumbers
        generation += 1
        withAnimation(.easeOut(duration: 0.35)) {
            isLit = true
        }
        return generation
    }

    mutating func fadeOut(generation: Int) {
        guard generation == self.generation else { return }
        withAnimation(.easeInOut(duration: 1.1)) {
            isLit = false
        }
    }
}
