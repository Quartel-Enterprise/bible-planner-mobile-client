import Shared
import SwiftUI

/// A book: its reading progress, its synopsis and group, and its chapters, each opening the reader.
struct BookDetailsView: View {
    let model: BookDetailsScreenModel
    /// Read once: the app language screen opens only from the Profile tab, which this screen covers, so the language
    /// can't change while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var bookName = ""
    @State private var groupTitle = ""
    @State private var synopsis = ""

    /// On the Mac a book beside the Books list leaves the window's toolbar to the list and draws its own header.
    private var showsBarItems: Bool {
        #if os(macOS)
        !model.isBesideList
        #else
        true
        #endif
    }

    var body: some View {
        let strings = BookDetailsText(localization: localization, bookName: bookName, groupTitle: groupTitle)
        let success = model.state as? BookDetailsUiStateSuccess
        Group {
            if let success {
                BookDetailsList(state: success, synopsis: synopsis, strings: strings, onEvent: model.send)
                    #if os(macOS)
                    .safeAreaInset(edge: .top, spacing: 0) {
                        if model.isBesideList {
                            BookPaneHeader(state: success, strings: strings, onEvent: model.send)
                        }
                    }
                    #endif
            } else {
                BookDetailsSkeleton(label: strings.text("loading"))
            }
        }
        .navigationTitle(strings.bookName)
        .inlineNavigationTitle()
        .toolbar {
            if showsBarItems {
                ToolbarItem(placement: .leadingBar) {
                    Button {
                        model.send(BookDetailsUiEventOnBackClick.shared)
                    } label: {
                        Image(systemName: model.isBesideList ? "xmark" : "chevron.backward")
                    }
                    .accessibilityLabel(strings.text(model.isBesideList ? "close" : "back"))
                }
                ToolbarItem(placement: .trailingBar) {
                    if let success {
                        Button {
                            model.send(BookDetailsUiEventOnToggleFavorite.shared)
                        } label: {
                            Image(systemName: success.isFavorite ? "heart.fill" : "heart")
                                .foregroundStyle(success.isFavorite ? Color.accentColor : Color.primary)
                                .contentTransition(.symbolEffect(.replace))
                        }
                        .accessibilityLabel(strings.text("favorite"))
                        .accessibilityAddTraits(success.isFavorite ? [.isSelected] : [])
                    }
                }
            }
        }
        .environment(\.locale, localization.locale)
        .task(id: success?.id.name) {
            guard let success else { return }
            let id = success.id
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let name = try? await NativeBookNames.shared.loadBookName(bookId: id) {
                bookName = name
            }
            if let title = try? await NativeBookNames.shared.loadGroupTitle(group: success.bookGroup) {
                groupTitle = title
            }
            do {
                synopsis = try await NativeBookNames.shared.loadSynopsis(bookId: id)
            } catch {
                dlog("Failed to load the synopsis of \(id.name): \(error)", tag: "BOOK_DETAILS")
            }
        }
    }
}

#if os(macOS)
/// The book's header beside the Books list on the Mac, where the window's toolbar stays the list's: its name, the
/// favorite button and the close button.
private struct BookPaneHeader: View {
    let state: BookDetailsUiStateSuccess
    let strings: BookDetailsText
    let onEvent: (any BookDetailsUiEvent) -> Void

    var body: some View {
        HStack(spacing: 12) {
            Text(strings.bookName)
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 8)
            Button {
                onEvent(BookDetailsUiEventOnToggleFavorite.shared)
            } label: {
                Image(systemName: state.isFavorite ? "heart.fill" : "heart")
                    .foregroundStyle(state.isFavorite ? Color.accentColor : Color.primary)
            }
            .accessibilityLabel(strings.text("favorite"))
            .accessibilityAddTraits(state.isFavorite ? [.isSelected] : [])
            Button {
                onEvent(BookDetailsUiEventOnBackClick.shared)
            } label: {
                Image(systemName: "xmark")
            }
            .accessibilityLabel(strings.text("close"))
        }
        .buttonStyle(.borderless)
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(.bar)
    }
}
#endif

/// Keeps the chapters grid and the synopsis from stretching across a wide iPad screen.
private let bookDetailsMaxWidth: CGFloat = 760

private struct BookDetailsList: View {
    let state: BookDetailsUiStateSuccess
    let synopsis: String
    let strings: BookDetailsText
    let onEvent: (any BookDetailsUiEvent) -> Void

    @State private var isConfirmingUnmarkAll = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif

    /// An iPhone on its side: the chapters stand beside the progress and the synopsis, which would fill the short
    /// screen by themselves.
    private var isShort: Bool {
        #if os(iOS)
        verticalSizeClass == .compact
        #else
        false
        #endif
    }

    var body: some View {
        // Why: a real container, not a Group, which hands its modifiers to each branch: the alert would then belong to
        // the list that turning an iPhone removes, and come back on the other one with a confirm button that does
        // nothing.
        ZStack {
            if isShort {
                HStack(spacing: 0) {
                    List {
                        progressSection
                        synopsisSection
                    }
                    List {
                        chaptersSection
                    }
                }
                .compactListSections(true)
            } else {
                List {
                    progressSection
                    synopsisSection
                    chaptersSection
                }
            }
        }
        .groupedList()
        // Not where the two columns already share the width.
        .readableColumn(maxWidth: bookDetailsMaxWidth, isEnabled: !isShort)
        .alert(strings.text("unmark_all_title"), isPresented: $isConfirmingUnmarkAll) {
            Button(strings.text("cancel"), role: .cancel) {}
            Button(strings.text("unmark_all_confirm"), role: .destructive) {
                // The book may have changed while the alert stood: only a complete book is unmarked.
                if state.areAllChaptersRead {
                    onEvent(BookDetailsUiEventOnToggleAllChapters.shared)
                }
            }
        } message: {
            Text(strings.unmarkAllMessage(chapters: state.totalChaptersCount))
        }
        .onChange(of: state.areAllChaptersRead) { _, areAllChaptersRead in
            // Nothing left to confirm once the book stops being complete, as another device's sync can make it.
            if !areAllChaptersRead {
                isConfirmingUnmarkAll = false
            }
        }
        .animation(.default, value: state.isSynopsisExpanded)
    }

    // MARK: Progress

    private var progressSection: some View {
        let read = state.readChaptersCount
        let total = state.totalChaptersCount
        let percentage = Int(state.readPercentage)
        return Section(strings.text("reading_progress")) {
            VStack(alignment: .leading, spacing: 12) {
                HStack(alignment: .firstTextBaseline) {
                    Text(strings.readCount(read: read, total: total))
                        .font(.title3.weight(.semibold))
                        .contentTransition(.numericText())
                    Spacer(minLength: 8)
                    Text(percentage.formatted(.percent))
                        .font(.title2.bold())
                        .foregroundStyle(Color.accentColor)
                        .contentTransition(.numericText())
                }
                .monospacedDigit()
                ProgressView(value: Double(state.progress))
                    .tint(.accentColor)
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
                Text(strings.groupTitle)
                    .font(.caption.weight(.semibold))
                    .textCase(nil)
                    // Neutral: the group is a label, not state, and the screen's tint belongs to what was read.
                    .foregroundStyle(.secondary)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 3)
                    .background(.fill.tertiary, in: Capsule())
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
                    // Marking a book as read is one tap to undo; unmarking it throws away what was read, so it asks.
                    if state.areAllChaptersRead {
                        isConfirmingUnmarkAll = true
                    } else {
                        onEvent(BookDetailsUiEventOnToggleAllChapters.shared)
                    }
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
            // Why: the square takes the column's width from the shape. A text given a flexible width and an aspect
            // ratio keeps its own small size inside a lazy grid, which offers its cells no height.
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(chapter.isRead ? Color.accentColor.opacity(0.15) : Color(uiColor: .tertiarySystemFill))
                .aspectRatio(1, contentMode: .fit)
                .overlay {
                    Text("\(chapter.number)")
                        .font(.body.weight(.medium).monospacedDigit())
                        .foregroundStyle(chapter.isRead ? Color.accentColor : Color.primary)
                        // The square doesn't grow with the text, so a large text size shrinks to fit it.
                        .lineLimit(1)
                        .minimumScaleFactor(0.5)
                        .padding(.horizontal, 4)
                }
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

/// The book while it loads: its progress, its synopsis and its chapters.
private struct BookDetailsSkeleton: View {
    let label: String

    var body: some View {
        SkeletonPage(label: label, maxWidth: bookDetailsMaxWidth, spacing: 22) {
            SkeletonBlock(height: 110, cornerRadius: GroupedCard.cornerRadius)
            SkeletonBlock(height: 170, cornerRadius: GroupedCard.cornerRadius)
            SkeletonBlock(height: 260, cornerRadius: GroupedCard.cornerRadius)
        }
    }
}
