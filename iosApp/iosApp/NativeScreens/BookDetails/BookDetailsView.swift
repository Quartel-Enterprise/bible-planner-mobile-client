import Shared
import SwiftUI

/// A book: its reading progress, its synopsis and group, and its chapters, each opening the reader.
struct BookDetailsView: View {
    let model: BookDetailsScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]
    @State private var groupTitles: [String: String] = [:]
    @State private var synopsis = ""

    var body: some View {
        let strings = BookDetailsText(localization: localization, bookNames: bookNames, groupTitles: groupTitles)
        let success = model.state as? BookDetailsUiStateSuccess
        Group {
            if let success {
                BookDetailsList(state: success, synopsis: synopsis, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .navigationTitle(success.map { strings.bookName($0.id) } ?? "")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button {
                    model.send(BookDetailsUiEventOnBackClick.shared)
                } label: {
                    Image(systemName: "chevron.backward")
                }
                .accessibilityLabel(strings.text("back"))
            }
            ToolbarItem(placement: .topBarTrailing) {
                if let success {
                    Button {
                        model.send(BookDetailsUiEventOnToggleFavorite.shared)
                    } label: {
                        Image(systemName: success.isFavorite ? "heart.fill" : "heart")
                            .foregroundStyle(success.isFavorite ? Color.pink : Color.primary)
                            .contentTransition(.symbolEffect(.replace))
                    }
                    .accessibilityLabel(strings.text("favorite"))
                    .accessibilityAddTraits(success.isFavorite ? [.isSelected] : [])
                }
            }
        }
        .environment(\.locale, localization.locale)
        .task {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let names = try? await NativeBookNames.shared.load() {
                bookNames = names
            }
            if let titles = try? await NativeBookNames.shared.loadGroupTitles() {
                groupTitles = titles
            }
        }
        .task(id: success?.id.name) {
            guard let id = success?.id else { return }
            do {
                synopsis = try await NativeBookNames.shared.loadSynopsis(bookId: id)
            } catch {
                dlog("Failed to load the synopsis of \(id.name): \(error)", tag: "BOOK_DETAILS")
            }
        }
    }
}

private struct BookDetailsList: View {
    /// Keeps the chapters grid and the synopsis from stretching across a wide iPad screen.
    private let regularContentMaxWidth: CGFloat = 760

    let state: BookDetailsUiStateSuccess
    let synopsis: String
    let strings: BookDetailsText
    let onEvent: (any BookDetailsUiEvent) -> Void

    @State private var contentWidth: CGFloat = 0

    var body: some View {
        List {
            progressSection
            synopsisSection
            chaptersSection
        }
        .listStyle(.insetGrouped)
        .contentMargins(.horizontal, max((contentWidth - regularContentMaxWidth) / 2, 0), for: .scrollContent)
        .onGeometryChange(for: CGFloat.self) { geometry in
            geometry.size.width
        } action: { width in
            contentWidth = width
        }
        .animation(.default, value: state.isSynopsisExpanded)
    }

    // MARK: Progress

    private var progressSection: some View {
        let read = state.readChaptersCount
        let total = state.totalChaptersCount
        let percentage = total > 0 ? Int(read) * 100 / Int(total) : 0
        return Section(strings.text("reading_progress")) {
            VStack(alignment: .leading, spacing: 12) {
                HStack(alignment: .firstTextBaseline) {
                    Text(strings.readCount(read: read, total: total))
                        .font(.title3.weight(.semibold))
                        .contentTransition(.numericText())
                    Spacer(minLength: 8)
                    Text(percentage.formatted(.percent))
                        .font(.title2.bold())
                        .foregroundStyle(state.areAllChaptersRead ? Color.green : Color.accentColor)
                        .contentTransition(.numericText())
                }
                .monospacedDigit()
                ProgressView(value: Double(state.progress))
                    .tint(state.areAllChaptersRead ? Color.green : Color.accentColor)
            }
            .padding(.vertical, 4)
            .accessibilityElement(children: .combine)
            .animation(.default, value: read)
        }
    }

    // MARK: Synopsis

    private var synopsisSection: some View {
        Section {
            Text(synopsis)
                .foregroundStyle(.secondary)
                .lineLimit(state.isSynopsisExpanded ? nil : 4)
            Button(state.isSynopsisExpanded ? strings.text("show_less") : strings.text("show_more")) {
                onEvent(BookDetailsUiEventOnToggleSynopsisExpanded.shared)
            }
        } header: {
            HStack {
                Text(strings.text("synopsis"))
                Spacer(minLength: 8)
                Text(strings.groupTitle(state.bookGroup))
                    .font(.caption.weight(.semibold))
                    .textCase(nil)
                    .foregroundStyle(Color.accentColor)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 3)
                    .background(Color.accentColor.opacity(0.15), in: Capsule())
            }
        }
    }

    // MARK: Chapters

    private var chaptersSection: some View {
        Section {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 48), spacing: 8)], spacing: 8) {
                ForEach(state.chapters, id: \.number) { chapter in
                    ChapterCell(
                        chapter: chapter,
                        strings: strings,
                        action: { onEvent(BookDetailsUiEventOnChapterClick(chapterNumber: chapter.number)) }
                    )
                }
            }
            .padding(.vertical, 4)
        } header: {
            HStack {
                Text(strings.text("chapters"))
                Spacer(minLength: 8)
                Button(strings.toggleAllTitle(areAllChaptersRead: state.areAllChaptersRead)) {
                    onEvent(BookDetailsUiEventOnToggleAllChapters.shared)
                }
                .font(.footnote.weight(.semibold))
                .textCase(nil)
            }
        }
    }
}

/// A chapter of the book: its number, tinted with a check mark once read.
private struct ChapterCell: View {
    let chapter: BookChapterModel
    let strings: BookDetailsText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text("\(chapter.number)")
                .font(.body.weight(.medium).monospacedDigit())
                .foregroundStyle(chapter.isRead ? Color.accentColor : Color.primary)
                .frame(maxWidth: .infinity)
                .aspectRatio(1, contentMode: .fit)
                .background(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(chapter.isRead ? Color.accentColor.opacity(0.15) : Color(uiColor: .tertiarySystemFill))
                )
                .overlay(alignment: .topTrailing) {
                    if chapter.isRead {
                        Image(systemName: "checkmark")
                            .font(.system(size: 9, weight: .bold))
                            .foregroundStyle(Color.accentColor)
                            .padding(5)
                            .transition(.scale.combined(with: .opacity))
                    }
                }
                .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
        .animation(.default, value: chapter.isRead)
        .accessibilityLabel(Text("\(chapter.number)"))
        .accessibilityValue(chapter.isRead ? strings.text("chapter_read") : strings.text("chapter_unread"))
    }
}
