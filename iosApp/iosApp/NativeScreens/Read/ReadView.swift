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
                // Flattened here, where only a new reader state rebuilds them: neither scrolling nor listening does.
                let rows = (state.content as? ReadContentUiStateSuccess).map {
                    ReadRow.rows(state: state, chapters: $0.chapters)
                } ?? []
                ReadContent(
                    model: model,
                    state: state,
                    rows: rows,
                    strings: strings,
                    listeningStrings: ListeningText(localization: localization, bookNames: bookNames),
                    studyStrings: StudyText(localization: localization, bookNames: bookNames)
                )
            } else {
                ReadSkeleton(label: strings.text("loading"), maxWidth: readingColumnMaxWidth)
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

/*
 * Listening changes with every word read, so this view never reads `model.listening` in its body: the views that
 * draw listening (the bottom stack, the overlay, the rows, the follower) each read it themselves, and only they
 * update while a chapter plays.
 */
private struct ReadContent: View {
    let model: ReadScreenModel
    let state: ReadUiState
    let rows: [ReadRow]
    let strings: ReadText
    let listeningStrings: ListeningText
    let studyStrings: StudyText

    /// The appearance settings' text size scaled by Dynamic Type, as a percentage.
    @ScaledMetric(relativeTo: .body) private var typeScale: CGFloat = 100
    #if os(iOS)
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    #endif
    @State private var topItem: ReadItemID?
    @State private var flash = ReadVerseFlash()
    @State private var faces = ReaderFaces()
    @State private var follow = ReadListeningFollow()

    var body: some View {
        let style = ReadTextStyle(
            fontSize: CGFloat(state.settings.fontSizeSp) * typeScale / 100,
            design: ReaderFontKind(name: state.settings.font.name).design,
            faces: faces
        )
        text(style: style)
            .overlay(alignment: .bottom) {
                VStack(spacing: 0) {
                    ReadListeningOverlay(
                        model: model,
                        state: state,
                        rows: rows,
                        strings: listeningStrings,
                        follow: $follow
                    )
                    if let banner = model.dayCompletionBanner {
                        DayCompletionBannerView(model: banner, localization: strings.localization)
                            .id(ObjectIdentifier(banner))
                            .padding(.top, 12)
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                    }
                }
                .frame(maxWidth: readingColumnMaxWidth)
                .padding(.horizontal, 14)
                .padding(.bottom, 12)
                .animation(.snappy, value: model.dayCompletionBanner.map { ObjectIdentifier($0) })
            }
            .navigationTitle(isTitleShown ? visibleChapterTitle : "")
            .inlineNavigationTitle()
            .toolbar { toolbarContent }
            .safeAreaInset(edge: .bottom, spacing: 0) {
                ReadBottomStack(
                    model: model,
                    header: state.header,
                    showsBottomBar: showsBottomBar,
                    strings: strings,
                    listeningStrings: listeningStrings,
                    onPlayerStopped: { follow.isFollowing = true }
                )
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
            .onChange(of: visibleChapter, initial: true) { _, chapter in
                model.reportVisibleChapter(chapter)
            }
            .background {
                ReaderSidePanelLink(model: model)
            }
            .task(id: state.settings.font.name) {
                await loadFaces(fontName: state.settings.font.name)
            }
    }

    // MARK: Text

    @ViewBuilder
    private func text(style: ReadTextStyle) -> some View {
        if let success = state.content as? ReadContentUiStateSuccess {
            chapters(success.chapters, style: style)
        } else if let error = state.content as? any ReadContentUiStateError {
            ReadErrorView(header: state.header, error: error, strings: strings, onEvent: model.send)
        } else {
            ReadSkeleton(label: strings.text("loading"), maxWidth: readingColumnMaxWidth)
        }
    }

    private func chapters(_ chapters: [ReadChapterUiModel], style: ReadTextStyle) -> some View {
        let horizontalPadding: CGFloat = state.settings.isRulerEnabled ? 32 : 20
        return ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 0) {
                    ForEach(rows) { row in
                        rowView(row, chapters: chapters, style: style)
                    }
                }
                .scrollTargetLayout()
                .frame(maxWidth: readingColumnMaxWidth)
                .padding(.horizontal, horizontalPadding)
                .frame(maxWidth: .infinity)
                .padding(.bottom, 16)
            }
            .scrollPosition(id: $topItem, anchor: .top)
            // A low threshold, so a verse taller than the screen still counts as in view.
            .onScrollTargetVisibilityChange(idType: ReadItemID.self, threshold: 0.05) { ids in
                follow.visibleIDs = Set(ids)
                // The list may report what it shows only after it settled, so a pending check runs again on it.
                if follow.isCheckPending, !follow.isUserScrolling {
                    follow.isCheckPending = false
                    follow.checkInView(model.listeningVerseID(in: state))
                }
            }
            .onScrollPhaseChange { oldPhase, newPhase in
                follow.isUserScrolling = newPhase.isScrolling && newPhase != .animating
                // Only the reader's own scroll stops following, once it settles with the verse out of view.
                if newPhase == .idle, oldPhase == .interacting || oldPhase == .decelerating {
                    follow.checkInView(model.listeningVerseID(in: state))
                    follow.isCheckPending = true
                }
            }
            .background {
                ReadListeningFollower(model: model, state: state, follow: $follow, proxy: proxy)
            }
            .onChange(of: ReadFocusRequest(state: state, hasChapters: !chapters.isEmpty), initial: true) { _, request in
                position(for: request)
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
            ReadListeningHeaderRow(
                model: model,
                chapter: chapter,
                faces: style.faces,
                // Vertical reading has no bottom bar, so each chapter offers its own listen button.
                isShortcutShown: state.settings.isVerticalReadingEnabled,
                strings: strings,
                listeningStrings: listeningStrings
            )
            .onAppear {
                // Vertical reading loads the chapter before once the text's start shows; paged reading ignores it.
                if chapter === chapters.first, state.settings.isVerticalReadingEnabled {
                    model.send(ReadUiEventOnReachedStart.shared)
                }
            }
        case let .verse(chapter, verse):
            ReadListeningVerseRow(
                model: model,
                chapter: chapter,
                verse: verse,
                style: style,
                isNoteMarkShown: state.settings.isNoteIconEnabled,
                flashOpacity: flash.opacity(chapter: ReadChapterKey(chapter), verseNumber: verse.number),
                strings: strings
            )
        case let .study(chapter):
            ReadChapterStudyCard(
                chapterLabel: state.settings.isVerticalReadingEnabled
                    ? strings.chapterTitle(bookId: chapter.chapter.bookId, chapterNumber: chapter.chapter.chapterNumber)
                    : nil,
                badge: studyBadge(for: chapter),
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
            .padding(.top, 40)
        case let .end(chapter):
            ReadChapterEndRow(
                chapter: chapter,
                // Vertical reading has the next chapter right below, so only paged reading names the chapters around.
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

    /// The badge of the study card of `chapter`. The reader knows it for the chapter in view and its neighbours, so
    /// the cards on screen in vertical reading each keep their own; a chapter with nothing known has none.
    private func studyBadge(for chapter: ReadChapterUiModel) -> StudyBadgeText? {
        let key = ReadChapterKey(chapter)
        let model = state.chapterStudyBadges.first { badge in
            ReadChapterKey(bookId: badge.chapter.bookId, chapterNumber: badge.chapter.chapterNumber) == key
        }
        return model.flatMap { studyStrings.chapterBadge($0.badge) }
    }

    /// Opens on the route's chapter, then brings a verse to focus (a note or study link's target) to the top and
    /// flashes it.
    private func position(for request: ReadFocusRequest) {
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
        ToolbarItem(placement: .leadingBar) {
            Button {
                model.send(ReadUiEventOnArrowBackClick.shared)
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(strings.text("back"))
        }
        // Laid out wide, the bottom bar's read and listen buttons move up here. The read button, the reader's one
        // filled control, stands beside the group of icons, never inside it.
        if isReadButtonInBar {
            ToolbarItem(placement: .trailingBar) {
                ReadStatusButton(isRead: state.header.isChapterRead, placement: .bar, strings: strings) {
                    model.send(
                        ReadUiEventToggleReadStatus(
                            bookId: state.header.bookId,
                            chapterNumber: state.header.chapterNumber
                        )
                    )
                }
            }
            GlassToolbarSpacer(placement: .trailingBar)
        }
        ToolbarItemGroup(placement: .trailingBar) {
            if model.isWide {
                ReadToolbarListenButton(model: model, chapter: visibleChapter, strings: listeningStrings)
            }
            Button {
                model.send(ReadUiEventOnAppearanceClick.shared)
            } label: {
                Label(strings.text("reader_appearance"), systemImage: "textformat.size")
            }
            if !movesBarItemsIntoMenu {
                if !state.isChapterStudyBeside {
                    studyButton
                }
                versionButton
            } else if state.isOpeningChapterStudy {
                // The study picked from the menu has no button in the bar to show it is opening.
                studyProgress
            }
            moreOptionsMenu
        }
    }

    private var versionButton: some View {
        Button {
            model.send(ReadUiEventManageBibleVersions.shared)
        } label: {
            if let abbreviation = state.header.loadedVersionAbbreviation {
                HStack(spacing: 2) {
                    Text(abbreviation)
                        .font(.subheadline.weight(.semibold))
                    Image(systemName: "chevron.down")
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(.secondary)
                        .accessibilityHidden(true)
                }
            } else {
                ProgressView()
            }
        }
        .accessibilityLabel(strings.text("change_bible_version"))
        .accessibilityValue(state.header.loadedVersionAbbreviation ?? "")
    }

    /// At an accessibility text size an iPhone's bar has no room for the study and the version beside the rest, so
    /// they move into the menu.
    private var movesBarItemsIntoMenu: Bool {
        #if os(iOS)
        dynamicTypeSize.isAccessibilitySize && horizontalSizeClass == .compact
        #else
        false
        #endif
    }

    /// The reader's overflow menu: the annotations, the Bible versions, and the two reading modes as switches with
    /// a check while on. Each entry goes to the ViewModel, which navigates or flips the setting and tracks it. A
    /// SwiftUI menu doesn't say when it opens, so `OnMoreOptionsClick` is never sent from here.
    private var moreOptionsMenu: some View {
        Menu {
            if movesBarItemsIntoMenu, !state.isChapterStudyBeside {
                Section {
                    Button(action: sendChapterStudyClick) {
                        Label(strings.text("chapter_study"), systemImage: "sparkles")
                    }
                    .disabled(state.isOpeningChapterStudy)
                }
            }
            Section {
                moreOption(.annotations, title: strings.text("annotations"), systemImage: "bookmark")
                // With the version out of the bar, this entry is also where the version being read shows.
                moreOption(
                    .bibleVersions,
                    title: movesBarItemsIntoMenu
                        ? strings.versionsMenuTitle(state.header.loadedVersionAbbreviation)
                        : strings.text("manage_bible_versions"),
                    systemImage: "books.vertical"
                )
            }
            Section {
                moreToggle(
                    .verticalReading,
                    title: strings.text("vertical_reading"),
                    isOn: state.settings.isVerticalReadingEnabled
                )
                moreToggle(.readingRuler, title: strings.text("reading_ruler"), isOn: state.settings.isRulerEnabled)
            }
        } label: {
            Label(strings.text("more_options"), systemImage: BarSymbol.more)
        }
    }

    private func moreOption(_ option: ReaderMoreOption, title: String, systemImage: String) -> some View {
        Button {
            model.send(ReadUiEventOnMoreOptionSelect(option: option))
        } label: {
            Label(title, systemImage: systemImage)
        }
    }

    /// A menu draws a toggle as its title with a check while on; the ViewModel flips the setting, whatever the
    /// binding is handed.
    private func moreToggle(_ option: ReaderMoreOption, title: String, isOn: Bool) -> some View {
        Toggle(
            title,
            isOn: Binding(get: { isOn }, set: { _ in model.send(ReadUiEventOnMoreOptionSelect(option: option)) })
        )
    }

    private func sendChapterStudyClick() {
        model.send(
            ReadUiEventOnChapterStudyClick(
                bookId: visibleChapter.bookId,
                chapterNumber: visibleChapter.chapterNumber,
                source: .topBar
            )
        )
    }

    /// Stands in the bar for the study while it opens.
    private var studyProgress: some View {
        ProgressView()
            .accessibilityLabel(strings.text("chapter_study"))
    }

    @ViewBuilder
    private var studyButton: some View {
        if state.isOpeningChapterStudy {
            studyProgress
        } else {
            Button(action: sendChapterStudyClick) {
                // Not a Label: a bar shows only a label's icon, and the study is named, while there is room.
                HStack(spacing: 4) {
                    Image(systemName: "sparkles")
                    if showsStudyName {
                        Text(strings.text("chapter_study"))
                            .font(.subheadline.weight(.semibold))
                            .fixedSize()
                    }
                }
            }
            .accessibilityLabel(strings.text("chapter_study"))
            // Above the neutral bar buttons, below the read button, the reader's one filled control.
            .tintedGlassButtonStyle()
            .animation(.default, value: showsStudyName)
        }
    }

    /// The study's name shows while the bar has room: not beside the chapter's title in a compact width, nor at an
    /// accessibility text size, where the name alone would push the other buttons out of the bar.
    private var showsStudyName: Bool {
        #if os(iOS)
        guard !dynamicTypeSize.isAccessibilitySize else { return false }
        return !isTitleShown || horizontalSizeClass == .regular
        #else
        true
        #endif
    }

    /// Paged reading's bar at the bottom. Vertical reading has no single chapter to act on, and each chapter ends
    /// with its own button. Laid out wide, the bar's controls move up to the navigation bar, and the chapter's end
    /// names the chapters around it; a chapter that failed to load has no end, so it keeps the bar to step away.
    private var showsBottomBar: Bool {
        guard !state.settings.isVerticalReadingEnabled else { return false }
        return !model.isWide || state.content is any ReadContentUiStateError
    }

    /// Paged reading with no bottom bar, which happens only laid out wide, has its read button in the navigation bar.
    private var isReadButtonInBar: Bool {
        !state.settings.isVerticalReadingEnabled && !showsBottomBar
    }
}

/// The widest the text gets, so lines stay easy to follow on an iPad or a Mac.
private let readingColumnMaxWidth: CGFloat = 640

/// The chapter while it loads: the shape of its header and of a few verses.
private struct ReadSkeleton: View {
    private static let lineWidths: [CGFloat] = [1, 1, 0.92, 1, 0.64, 1, 0.8]

    let label: String
    let maxWidth: CGFloat

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                VStack(spacing: 8) {
                    SkeletonBlock(height: 14)
                        .frame(width: 96)
                    SkeletonBlock(height: 56, cornerRadius: 12)
                        .frame(width: 56)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 24)
                ForEach(Array(Self.lineWidths.enumerated()), id: \.offset) { _, width in
                    SkeletonBlock(height: 16)
                        .containerRelativeFrame(.horizontal, alignment: .leading) { length, _ in
                            max((min(length, maxWidth) - 40) * width, 0)
                        }
                }
            }
            .padding(.horizontal, 20)
            .frame(maxWidth: maxWidth)
            .frame(maxWidth: .infinity)
        }
        .scrollDisabled(true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
    }
}

/// Keeps the pane beside the reader and the reader's listening ViewModel in step, in two views so that each reads
/// one of the reader's two states: a new word read reaches only the second, which scans nothing.
private struct ReaderSidePanelLink: View {
    let model: ReadScreenModel

    var body: some View {
        ReaderSidePanelAvailability(model: model)
        ReaderSidePanelChoice(model: model)
    }
}

/// Tells the listening ViewModel whether a pane is there to turn, when the reader first shows too, since each new
/// ViewModel starts with none: the study's pane, while the verse selection panel doesn't take its place.
private struct ReaderSidePanelAvailability: View {
    let model: ReadScreenModel

    var body: some View {
        Color.clear
            .onChange(of: ReaderPaneCoordinator.shared.isShown && !hasVerseSelection, initial: true) { _, isAvailable in
                model.sendListening(ReadListeningUiEventOnSidePanelAvailabilityChange(isAvailable: isAvailable))
            }
            .onAppear {
                // The reader on screen is the one beside the pane, again after a reader pushed over it leaves.
                ReaderPaneCoordinator.shared.reader = model
            }
    }

    private var hasVerseSelection: Bool {
        guard let success = model.state?.content as? ReadContentUiStateSuccess else { return false }
        return success.chapters.contains { chapter in chapter.verses.contains(where: \.isSelected) }
    }
}

/// Mirrors the side the listening ViewModel chose, and whether listening is offered at all, into the pane. A value
/// the ViewModel doesn't know yet leaves the pane as it is.
private struct ReaderSidePanelChoice: View {
    let model: ReadScreenModel

    var body: some View {
        Color.clear
            .onChange(of: ReaderPaneCoordinator.Tab(model.listening?.sidePanel), initial: true) { _, tab in
                if let tab {
                    ReaderPaneCoordinator.shared.tab = tab
                }
            }
            .onChange(of: model.listening?.isAvailable, initial: true) { _, isAvailable in
                if let isAvailable {
                    ReaderPaneCoordinator.shared.isListeningOffered = isAvailable
                }
            }
    }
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
