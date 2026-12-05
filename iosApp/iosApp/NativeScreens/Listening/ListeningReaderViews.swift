import Shared
import SwiftUI

/// The reader's listen button, in its bottom bar or, laid out wide, its navigation bar: starts the chapter, or opens
/// the player once it plays.
struct ListenToggleButton: View {
    let isActive: Bool
    let isPlaying: Bool
    let strings: ListeningText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: isPlaying ? "waveform" : "headphones")
                .symbolEffect(.variableColor.iterative, isActive: isPlaying)
                .font(.body.weight(.semibold))
                .frame(minWidth: 44, minHeight: 44)
                .contentShape(Circle())
        }
        // In the tint once the chapter plays, never filled: the bar's one filled control is the read button.
        .buttonStyle(.borderless)
        .foregroundStyle(isActive ? AnyShapeStyle(.tint) : AnyShapeStyle(.primary))
        .accessibilityLabel(strings.text(isActive ? "open_player" : "listen"))
    }
}

/// Under each chapter's header in vertical reading: listens to that chapter, with its length or its place in today's
/// reading, and its listening state once it plays.
struct ListenShortcutPill: View {
    let chapter: ReadChapterUiModel
    let listening: ReadListeningUiState
    let strings: ListeningText
    let onEvent: (any ReadListeningUiEvent) -> Void

    /// The chapter's length at the chosen speed, estimated once per chapter text and speed rather than on each render.
    @State private var minutes: Int32?

    var body: some View {
        let location = ChapterLocationModel(
            bookId: chapter.chapter.bookId,
            chapterNumber: chapter.chapter.chapterNumber
        )
        let player = listening.player.flatMap { $0.chapter == location ? $0 : nil }
        let todayPosition = listening.todayChapters.firstIndex(of: location)
        Button {
            onEvent(ReadListeningUiEventOnListenClick(chapter: location, source: .shortcut))
        } label: {
            Label(
                label(location: location, player: player, todayPosition: todayPosition),
                systemImage: symbol(player: player, todayPosition: todayPosition)
            )
            .font(.subheadline.weight(.semibold))
            .lineLimit(1)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.capsule)
        .frame(maxWidth: .infinity)
        .padding(.bottom, 12)
        .task(
            id: ListeningEstimateKey(chapter: chapter.chapter, verseCount: chapter.verses.count, speed: listening.speed)
        ) {
            minutes = listening.getListeningMinutes(verseTexts: chapter.verses.map(\.text))
        }
    }

    private func label(location: ChapterLocationModel, player: ListeningPlayerUiModel?, todayPosition: Int?) -> String {
        guard let player else {
            if let todayPosition {
                return strings.format("listen_today", todayPosition + 1, listening.todayChapters.count)
            }
            // The estimate lands right after the first render, which names the action alone meanwhile.
            guard let minutes else { return strings.text("listen") }
            return strings.format("listen_chapter", Int(minutes))
        }
        switch ListeningStatusKind(player.status) {
        case .preparing:
            return strings.text("preparing")
        case .playing:
            return strings.format("listening_remaining", player.remainingClockText)
        default:
            return strings.format("paused_at", strings.verseReference(location, verseNumber: player.verseNumber))
        }
    }

    private func symbol(player: ListeningPlayerUiModel?, todayPosition: Int?) -> String {
        guard let player else {
            return todayPosition == nil ? "headphones" : "text.line.first.and.arrowtriangle.forward"
        }
        return ListeningStatusKind(player.status) == .playing ? "waveform" : "pause.circle"
    }
}

/// What the listen shortcut's estimate depends on: the chapter's text, by version and verse count, and the speed.
private struct ListeningEstimateKey: Equatable {
    let versionId: String
    let bookId: String
    let chapterNumber: Int32
    let verseCount: Int
    let speed: Float

    init(chapter: ChapterRef, verseCount: Int, speed: Float) {
        versionId = chapter.bibleVersionId
        bookId = chapter.bookId.name
        chapterNumber = chapter.chapterNumber
        self.verseCount = verseCount
        self.speed = speed
    }
}

/// The chapter playing, over the reader's bottom bar: its verse and time left, play or pause, the next verse, and a
/// way to stop; a tap on the text opens the player. A chapter that can't play says why, with the way out.
struct ListeningMiniPlayer: View {
    private static let leadingSize: CGFloat = 40
    private static let cornerRadius: CGFloat = 26

    let player: ListeningPlayerUiModel
    let strings: ListeningText
    let onEvent: (any ReadListeningUiEvent) -> Void

    var body: some View {
        VStack(spacing: 0) {
            ProgressView(value: Double(min(max(player.progress, 0), 1)))
                .progressViewStyle(.linear)
                .animation(.linear(duration: 0.25), value: player.progress)
                // Inside the card's rounded corners, which would cut the bar's ends.
                .padding(.horizontal, 20)
                .padding(.top, 8)
                .accessibilityHidden(true)
            HStack(spacing: 8) {
                content
                Button {
                    onEvent(ReadListeningUiEventOnCloseClick.shared)
                } label: {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("close"))
            }
            .padding(.leading, 12)
            .padding(.trailing, 4)
            .padding(.vertical, 6)
        }
        .clipShape(RoundedRectangle(cornerRadius: Self.cornerRadius))
        .glassCard(cornerRadius: Self.cornerRadius)
        .frame(maxWidth: 640)
        .padding(.horizontal)
        .padding(.top, 8)
        .frame(maxWidth: .infinity)
    }

    @ViewBuilder
    private var content: some View {
        let status = ListeningStatusKind(player.status)
        if let copy = status.unavailableCopy {
            leadingSymbol(copy.symbol, tint: .secondary)
            titleColumn(
                title: copy.title(strings, versionAbbreviation: player.versionAbbreviation),
                subtitle: copy.body(strings),
                isPlaying: nil
            )
            if let actionKey = copy.actionKey {
                Button(strings.text(actionKey)) {
                    onEvent(ReadListeningUiEventOnUnavailableActionClick.shared)
                }
                .buttonStyle(.bordered)
                .controlSize(.small)
            }
        } else {
            switch status {
            case .preparing:
                ProgressView()
                    .frame(width: Self.leadingSize, height: Self.leadingSize)
                    .background(Color.accentColor.opacity(0.12), in: Circle())
                titleColumn(
                    title: strings.text("preparing"),
                    subtitle: "\(strings.chapterTitle(player.chapter)) · \(player.versionAbbreviation)",
                    isPlaying: nil
                )
            case .interrupted:
                playPauseButton(isPlaying: false)
                titleColumn(
                    title: strings.text("interrupted_title"),
                    subtitle: strings.format(
                        "paused_at",
                        strings.verseReference(player.chapter, verseNumber: player.verseNumber)
                    ),
                    isPlaying: nil
                )
                Button(strings.text("resume")) {
                    onEvent(ReadListeningUiEventOnPlayPauseClick.shared)
                }
                .buttonStyle(.bordered)
                .controlSize(.small)
            case .nextLocked:
                leadingSymbol("lock.fill", tint: .accentColor)
                titleColumn(
                    title: strings.format("locked_title", strings.chapterTitle(player.lockedChapter ?? player.chapter)),
                    subtitle: strings.text("locked_body"),
                    isPlaying: nil
                )
                Button(strings.text("unlock")) {
                    onEvent(ReadListeningUiEventOnUnlockNextClick.shared)
                }
                .buttonStyle(.bordered)
                .controlSize(.small)
            default:
                let isPlaying = status == .playing
                playPauseButton(isPlaying: isPlaying)
                titleColumn(
                    title: strings.verseReference(player.chapter, verseNumber: player.verseNumber),
                    subtitle: playbackSubtitle(status: status),
                    isPlaying: isPlaying
                )
                Button {
                    onEvent(ReadListeningUiEventOnNextVerseClick.shared)
                } label: {
                    Image(systemName: "forward.fill")
                        .frame(width: 44, height: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("next_verse"))
            }
        }
    }

    private func playbackSubtitle(status: ListeningStatusKind) -> String {
        if status == .finished {
            return strings.text("mini_finished")
        }
        // A chapter moved to while paused loads only once played, so it has no length to show yet.
        if player.verseCount == 0 {
            return strings.text("mini_not_loaded")
        }
        if let day = player.dayProgress {
            return strings.format("mini_day", Int(day.currentIndex) + 1, day.chapters.count, player.remainingClockText)
        }
        if status == .playing {
            return strings.format("mini_playing", player.versionAbbreviation, player.remainingClockText)
        }
        return strings.format("mini_paused", player.remainingClockText)
    }

    private func playPauseButton(isPlaying: Bool) -> some View {
        Button {
            onEvent(ReadListeningUiEventOnPlayPauseClick.shared)
        } label: {
            Image(systemName: isPlaying ? "pause.fill" : "play.fill")
                .contentTransition(.symbolEffect(.replace))
                .frame(width: Self.leadingSize, height: Self.leadingSize)
                .background(.fill.tertiary, in: Circle())
                .contentShape(Circle())
        }
        // Tonal: the mini player's controls leave the fill to the read button.
        .buttonStyle(.borderless)
        .accessibilityLabel(strings.text(isPlaying ? "pause" : "play"))
    }

    private func leadingSymbol(_ name: String, tint: Color) -> some View {
        Image(systemName: name)
            .foregroundStyle(tint)
            .frame(width: Self.leadingSize, height: Self.leadingSize)
            .background(tint.opacity(0.12), in: Circle())
            .accessibilityHidden(true)
    }

    /// The text opens the player; `isPlaying` adds the playing indicator, nil leaves it out.
    private func titleColumn(title: String, subtitle: String, isPlaying: Bool?) -> some View {
        Button {
            onEvent(ReadListeningUiEventOnMiniPlayerClick.shared)
        } label: {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    Text(title)
                        .font(.subheadline.weight(.semibold))
                        .lineLimit(1)
                    if let isPlaying {
                        Image(systemName: "waveform")
                            .font(.caption)
                            .foregroundStyle(.tint)
                            .symbolEffect(.variableColor.iterative, isActive: isPlaying)
                            .accessibilityHidden(true)
                    }
                }
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint(strings.text("open_player"))
    }
}

/// Offers to mark a chapter read once it has been heard to the end.
struct ListeningFinishOfferCard: View {
    let offer: ListeningFinishOfferUiModel
    let strings: ListeningText
    let onMarkRead: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "checkmark.circle.fill")
                .font(.title2)
                .foregroundStyle(.tint)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(strings.format("finish_offer_title", strings.chapterTitle(offer.chapter)))
                    .font(.subheadline.weight(.semibold))
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityElement(children: .combine)
            // Bordered: the reader's one filled control is its read button.
            Button(strings.text("mark_as_read"), action: onMarkRead)
                .buttonStyle(.bordered)
                .controlSize(.small)
            Button(action: onDismiss) {
                Image(systemName: "xmark")
                    .foregroundStyle(.secondary)
                    .frame(width: 32, height: 32)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(strings.text("dismiss"))
        }
        .padding(14)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 16))
        .shadow(color: .black.opacity(0.12), radius: 8, y: 2)
    }

    private var subtitle: String {
        guard let playing = offer.playingChapter else { return strings.text("finish_offer_done") }
        return strings.format("finish_offer_continuing", strings.chapterTitle(playing))
    }
}

/// Brings the verse being read back into view after the reader scrolled away from it.
struct ListeningBackToVerseChip: View {
    let verseLabel: String
    let isVerseAbove: Bool
    let strings: ListeningText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Label(strings.format("back_to_verse", verseLabel), systemImage: isVerseAbove ? "arrow.up" : "arrow.down")
                .font(.subheadline.weight(.semibold))
                .lineLimit(1)
                .foregroundStyle(.tint)
        }
        .floatingGlassButtonStyle()
    }
}

/// Says the sleep timer paused the chapter, for a few seconds over the text.
struct ListeningNotice: View {
    let text: String

    var body: some View {
        Label(text, systemImage: "moon.zzz.fill")
            .font(.subheadline.weight(.semibold))
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(.regularMaterial, in: Capsule())
            .shadow(color: .black.opacity(0.12), radius: 8, y: 2)
    }
}
