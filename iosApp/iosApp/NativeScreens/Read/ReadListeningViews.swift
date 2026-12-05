import Shared
import SwiftUI

/*
 * The reader's parts that draw listening. Each reads `model.listening` in its own body, so a new word read updates
 * only them, never the whole reader nor its flattened rows.
 */

extension ReadScreenModel {
    /// The listen buttons show only when remote config offers listening, and once there is text to listen to.
    var isListenAvailable: Bool {
        listening?.isAvailable == true && state?.content is ReadContentUiStateSuccess
    }

    func listeningPlayer(for chapter: ReadChapterKey) -> ListeningPlayerUiModel? {
        guard let player = listening?.player else { return nil }
        return ReadChapterKey(bookId: player.chapter.bookId, chapterNumber: player.chapter.chapterNumber) == chapter
            ? player
            : nil
    }

    func listen(to chapter: ReadChapterKey, source: ListeningEntrySource) {
        sendListening(
            ReadListeningUiEventOnListenClick(
                chapter: ChapterLocationModel(bookId: chapter.bookId, chapterNumber: chapter.chapterNumber),
                source: source
            )
        )
    }

    /// The verse being read in `chapter` and the word within it, while that chapter plays. The word's offsets belong
    /// to the narrated version's text, so a reader showing another version marks only the verse.
    func listeningMark(for chapter: ReadChapterUiModel) -> ReadListeningMark {
        guard let player = listeningPlayer(for: ReadChapterKey(chapter)),
              ListeningStatusKind(player.status) != .finished
        else { return ReadListeningMark() }
        let isSameVersion = player.bibleVersionId.caseInsensitiveCompare(chapter.chapter.bibleVersionId) == .orderedSame
        return ReadListeningMark(
            verseNumber: player.verseNumber?.int32Value,
            span: isSameVersion ? player.spokenWordSpan : nil
        )
    }

    /// The row of the verse being read, while it plays in a chapter of `state`'s text.
    func listeningVerseID(in state: ReadUiState) -> ReadItemID? {
        guard let player = listening?.player,
              ListeningStatusKind(player.status) != .finished,
              let verseNumber = player.verseNumber?.int32Value,
              let success = state.content as? ReadContentUiStateSuccess
        else { return nil }
        let chapter = ReadChapterKey(bookId: player.chapter.bookId, chapterNumber: player.chapter.chapterNumber)
        guard success.chapters.contains(where: { ReadChapterKey($0) == chapter }) else { return nil }
        return .verse(chapter, verseNumber)
    }
}

/// The verse being read in a chapter, and the word within it.
struct ReadListeningMark {
    var verseNumber: Int32?
    var span: ListeningWordSpanUiModel?
}

/// Where the reader stands with the verse being read: it follows that verse until the reader scrolls it out of view.
struct ReadListeningFollow {
    var isFollowing = true
    var isUserScrolling = false
    var visibleIDs: Set<ReadItemID> = []
    /// Set once the reader's scroll settles, so the check runs again when the list reports what it shows.
    var isCheckPending = false
    /// Goes up by one on each tap on the back-to-verse chip, which the list answers by scrolling to the verse.
    var backToVerseRequest = 0

    mutating func checkInView(_ verseID: ReadItemID?) {
        guard let verseID else { return }
        isFollowing = visibleIDs.contains(verseID)
    }
}

/// Scrolls the text to the verse being read while following, and when the back-to-verse chip asks.
struct ReadListeningFollower: View {
    /// Where following puts the verse being read: under the top of the text, so the verses before it give context.
    private static let anchor = UnitPoint(x: 0.5, y: 0.3)

    let model: ReadScreenModel
    let state: ReadUiState
    @Binding var follow: ReadListeningFollow
    let proxy: ScrollViewProxy

    var body: some View {
        Color.clear
            .onChange(of: model.listeningVerseID(in: state)) { _, verseID in
                guard let verseID, follow.isFollowing, !follow.isUserScrolling else { return }
                scroll(to: verseID)
            }
            .onChange(of: follow.backToVerseRequest) {
                if let verseID = model.listeningVerseID(in: state) {
                    scroll(to: verseID)
                }
            }
    }

    private func scroll(to verseID: ReadItemID) {
        withAnimation(.easeInOut(duration: 0.45)) {
            proxy.scrollTo(verseID, anchor: Self.anchor)
        }
    }
}

/// The chapter's header, and in vertical reading the chapter's own listen button under it.
struct ReadListeningHeaderRow: View {
    let model: ReadScreenModel
    let chapter: ReadChapterUiModel
    let faces: ReaderFaces
    let isShortcutShown: Bool
    let strings: ReadText
    let listeningStrings: ListeningText

    var body: some View {
        VStack(spacing: 0) {
            ReadChapterHeader(
                chapter: chapter,
                faces: faces,
                spokenTarget: model.listeningMark(for: chapter).span?.targetKind,
                strings: strings
            )
            if isShortcutShown, !model.isWide, model.isListenAvailable, let listening = model.listening {
                ListenShortcutPill(
                    chapter: chapter,
                    listening: listening,
                    strings: listeningStrings,
                    onEvent: model.sendListening
                )
            }
        }
    }
}

/// A verse, tinted with its word marked while the narration reads it.
struct ReadListeningVerseRow: View {
    let model: ReadScreenModel
    let chapter: ReadChapterUiModel
    let verse: VerseUiModel
    let style: ReadTextStyle
    let isNoteMarkShown: Bool
    let flashOpacity: Double
    let strings: ReadText

    var body: some View {
        let mark = model.listeningMark(for: chapter)
        let isListening = mark.verseNumber == verse.number
        ReadVerseRow(
            verse: verse,
            style: style,
            isNoteMarkShown: isNoteMarkShown,
            flashOpacity: flashOpacity,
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
    }
}

/// The mini player over the paged reader's bottom bar. Tells the Compose entry the stack's height, so the shared
/// snackbars stay above it.
struct ReadBottomStack: View {
    let model: ReadScreenModel
    let header: ReadHeaderUiModel
    let showsBottomBar: Bool
    let strings: ReadText
    let listeningStrings: ListeningText
    let onPlayerStopped: () -> Void

    @State private var height: CGFloat = 0

    var body: some View {
        let miniPlayer = model.listening?.player
        VStack(spacing: 0) {
            if let miniPlayer {
                ListeningMiniPlayer(player: miniPlayer, strings: listeningStrings, onEvent: sendFromMiniPlayer)
                    // With no bar under it, the card keeps clear of the screen's edge.
                    .padding(.bottom, showsBottomBar ? 0 : 8)
            }
            if showsBottomBar {
                ReadBottomBar(header: header, strings: strings, onEvent: model.send) {
                    if model.isListenAvailable, !model.isWide {
                        listenButton
                    }
                }
            }
        }
        .background {
            // The text fades out under the floating bar instead of meeting a bar's edge.
            if showsBottomBar || miniPlayer != nil {
                LinearGradient(
                    colors: [Color(uiColor: .systemBackground).opacity(0), Color(uiColor: .systemBackground)],
                    startPoint: .top,
                    endPoint: UnitPoint(x: 0.5, y: 0.75)
                )
                .ignoresSafeArea(edges: .bottom)
                .allowsHitTesting(false)
            }
        }
        .onGeometryChange(for: CGFloat.self) { proxy in
            proxy.size.height + proxy.safeAreaInsets.bottom
        } action: { height in
            self.height = height
        }
        // Nothing at the bottom reserves nothing, so the shared snackbars don't float over an empty band.
        .onChange(of: showsBottomBar || miniPlayer != nil ? height : 0, initial: true) { _, height in
            model.reportBottomBarHeight(height)
        }
        .onChange(of: miniPlayer == nil) { _, isStopped in
            // A new listening session starts by following the verse being read again.
            if isStopped {
                onPlayerStopped()
            }
        }
    }

    /// Beside the pane with the selector, a tap on the mini player turns the pane to the player instead of opening
    /// its sheet.
    private func sendFromMiniPlayer(_ event: any ReadListeningUiEvent) {
        if event is ReadListeningUiEventOnMiniPlayerClick, model.isWide, ReaderSidePanel.shared.isShown {
            ReaderSidePanel.shared.tab = .listen
        } else {
            model.sendListening(event)
        }
    }

    private var listenButton: some View {
        let chapter = ReadChapterKey(bookId: header.bookId, chapterNumber: header.chapterNumber)
        let player = model.listeningPlayer(for: chapter)
        return ListenToggleButton(
            isActive: player != nil,
            isPlaying: player.map { ListeningStatusKind($0.status) == .playing } ?? false,
            strings: listeningStrings,
            action: { model.listen(to: chapter, source: .bottomBar) }
        )
    }
}

/// The listen button in the navigation bar when the app is laid out wide, for the chapter at the top of the text.
struct ReadToolbarListenButton: View {
    let model: ReadScreenModel
    let chapter: ReadChapterKey
    let strings: ListeningText

    var body: some View {
        if model.isListenAvailable {
            let player = model.listeningPlayer(for: chapter)
            let isPlaying = player.map { ListeningStatusKind($0.status) == .playing } ?? false
            Button {
                // Beside the pane with the selector, the player is in the pane: a chapter that plays already only
                // turns the pane to it, where the reader would open the player's sheet.
                let panel = ReaderSidePanel.shared
                if panel.isShown {
                    panel.tab = .listen
                    if player == nil {
                        model.listen(to: chapter, source: .header)
                    }
                } else {
                    model.listen(to: chapter, source: .header)
                }
            } label: {
                Label(
                    strings.text(player == nil ? "listen" : "open_player"),
                    systemImage: isPlaying ? "waveform" : (player == nil ? "headphones" : "headphones.circle.fill")
                )
                .symbolEffect(.variableColor.iterative, isActive: isPlaying)
            }
        }
    }
}

/// Over the bottom of the text: the sleep timer's notice, then the finish offer or the back-to-verse chip.
struct ReadListeningOverlay: View {
    private static let noticeDuration: Duration = .seconds(4)

    let model: ReadScreenModel
    let state: ReadUiState
    let rows: [ReadRow]
    let strings: ListeningText
    @Binding var follow: ReadListeningFollow

    /// The `sleepTimerEndedCount` whose notice shows, until it times out.
    @State private var shownSleepNotice: Int?

    var body: some View {
        let finishOffer = model.listening?.finishOffer
        VStack(spacing: 10) {
            if shownSleepNotice != nil {
                ListeningNotice(text: strings.text("sleep_timer_ended"))
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
            if let finishOffer {
                ListeningFinishOfferCard(
                    offer: finishOffer,
                    strings: strings,
                    onMarkRead: {
                        model.send(
                            ReadUiEventOnListeningMarkReadClick(
                                bookId: finishOffer.chapter.bookId,
                                chapterNumber: finishOffer.chapter.chapterNumber
                            )
                        )
                    },
                    onDismiss: { model.sendListening(ReadListeningUiEventOnFinishOfferDismissClick.shared) }
                )
                .transition(.move(edge: .bottom).combined(with: .opacity))
            } else if !follow.isFollowing, let verseID = model.listeningVerseID(in: state),
                      case let .verse(chapter, verseNumber) = verseID {
                ListeningBackToVerseChip(
                    verseLabel: "\(chapter.chapterNumber):\(verseNumber)",
                    isVerseAbove: isRow(verseID, aboveVisibleRowsIn: rows),
                    strings: strings,
                    action: {
                        follow.isFollowing = true
                        follow.backToVerseRequest += 1
                        model.sendListening(ReadListeningUiEventOnBackToVerseClick.shared)
                    }
                )
                .transition(.opacity)
            }
        }
        .animation(.snappy, value: finishOffer != nil)
        .animation(.snappy, value: shownSleepNotice)
        .animation(.snappy, value: follow.isFollowing)
        .onChange(of: model.sleepTimerEndedCount) { _, count in
            showSleepNotice(count)
        }
    }

    /// Whether `id`'s row comes before the rows on screen.
    private func isRow(_ id: ReadItemID, aboveVisibleRowsIn rows: [ReadRow]) -> Bool {
        guard let index = rows.firstIndex(where: { $0.id == id }),
              let firstVisible = rows.firstIndex(where: { follow.visibleIDs.contains($0.id) })
        else { return false }
        return index < firstVisible
    }

    private func showSleepNotice(_ count: Int) {
        AccessibilityNotification.Announcement(strings.text("sleep_timer_ended")).post()
        shownSleepNotice = count
        Task { @MainActor in
            try? await Task.sleep(for: Self.noticeDuration)
            if shownSleepNotice == count {
                shownSleepNotice = nil
            }
        }
    }
}
