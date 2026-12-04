import Shared
import SwiftUI

/// A book in the list layout: its status, name, chapter progress, and a favorite button.
struct BookRow: View {
    let book: BookPresentationModel
    let searchQuery: String
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    @ScaledMetric(relativeTo: .title3) private var statusColumnWidth: CGFloat = 28

    var body: some View {
        HStack(spacing: 12) {
            Button {
                onEvent(BooksUiEventOnBookClick(book: book))
            } label: {
                HStack(spacing: 12) {
                    BookStatusIcon(book: book, strings: strings)
                        .font(.title3)
                        .frame(width: statusColumnWidth)
                    VStack(alignment: .leading, spacing: 6) {
                        strings.highlightedName(book.name, query: searchQuery)
                            .font(.headline)
                        BookProgress(book: book)
                    }
                    Image(systemName: "chevron.forward")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(book.name)
            .accessibilityValue(strings.progressAccessibilityValue(book))
            .accessibilityAddTraits(.isButton)
            BookFavoriteButton(book: book, strings: strings, onEvent: onEvent)
                .font(.title3)
        }
        .swipeActions(edge: .trailing) {
            Button {
                onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
            } label: {
                Label(
                    strings.favoriteActionTitle(isFavorite: book.isFavorite),
                    systemImage: strings.favoriteActionSymbol(isFavorite: book.isFavorite)
                )
            }
            .tint(.accentColor)
        }
    }
}

/// A group's books in two cards side by side, the first half in the leading one.
struct BookColumns: View {
    let books: [BookPresentationModel]
    let searchQuery: String
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        let leadingCount = (books.count + 1) / 2
        HStack(alignment: .top, spacing: 16) {
            card(Array(books.prefix(leadingCount)))
            if books.count > 1 {
                card(Array(books.dropFirst(leadingCount)))
            } else {
                Color.clear
                    .frame(maxWidth: .infinity, maxHeight: 0)
            }
        }
    }

    private func card(_ books: [BookPresentationModel]) -> some View {
        VStack(spacing: 0) {
            ForEach(books, id: \.id) { book in
                BookRow(book: book, searchQuery: searchQuery, strings: strings, onEvent: onEvent)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    // On the row, so the menu's lifted preview is the row on its card and the padding takes the press.
                    .background(Color(uiColor: .secondarySystemGroupedBackground))
                    .contentShape(Rectangle())
                    // A list row offers the favorite on a swipe; outside a list it is the row's menu.
                    .contextMenu {
                        Button {
                            onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
                        } label: {
                            Label(
                                strings.favoriteActionTitle(isFavorite: book.isFavorite),
                                systemImage: strings.favoriteActionSymbol(isFavorite: book.isFavorite)
                            )
                        }
                    }
                if book.id != books.last?.id {
                    Divider()
                        .padding(.leading, 16)
                }
            }
        }
        .frame(maxWidth: .infinity)
        .background(Color(uiColor: .secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
    }
}

/// A book in the grid layout: a card with its status, name and chapter progress, and a favorite button.
struct BookCard: View {
    let book: BookPresentationModel
    let searchQuery: String
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(BooksUiEventOnBookClick(book: book))
        } label: {
            VStack(alignment: .leading, spacing: 10) {
                BookStatusIcon(book: book, strings: strings)
                    .font(.title2)
                strings.highlightedName(book.name, query: searchQuery)
                    .font(.headline)
                    .lineLimit(2, reservesSpace: true)
                    .multilineTextAlignment(.leading)
                BookProgress(book: book)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding()
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color(uiColor: .secondarySystemGroupedBackground))
            )
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(book.name)
        .accessibilityValue(strings.progressAccessibilityValue(book))
        .accessibilityAddTraits(.isButton)
        .accessibilityAction(named: Text(strings.favoriteActionTitle(isFavorite: book.isFavorite))) {
            onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
        }
        // Outside the card's button, so a tap on the heart doesn't open the book too.
        .overlay(alignment: .topTrailing) {
            BookFavoriteButton(book: book, strings: strings, onEvent: onEvent)
                .font(.title3)
                .padding(12)
        }
        .contextMenu {
            Button {
                onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
            } label: {
                Label(
                    strings.favoriteActionTitle(isFavorite: book.isFavorite),
                    systemImage: strings.favoriteActionSymbol(isFavorite: book.isFavorite)
                )
            }
        }
    }
}

private struct BookStatusIcon: View {
    let book: BookPresentationModel
    let strings: BooksText

    var body: some View {
        Image(systemName: strings.statusSymbol(isCompleted: book.isCompleted))
            .foregroundStyle(Color.accentColor)
            .accessibilityHidden(true)
    }
}

/// The chapters read, the percentage and a bar, as the shared screen shows them.
private struct BookProgress: View {
    let book: BookPresentationModel

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            ProgressView(value: Double(book.progress))
                .tint(.accentColor)
            HStack {
                Text(book.chapterProgressText)
                Spacer(minLength: 8)
                Text(book.percentageText)
            }
            .font(.footnote.monospacedDigit())
            .foregroundStyle(.secondary)
        }
    }
}

private struct BookFavoriteButton: View {
    let book: BookPresentationModel
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(BooksUiEventOnToggleFavorite(bookId: book.id))
        } label: {
            Image(systemName: strings.favoriteSymbol(isFavorite: book.isFavorite))
                .foregroundStyle(book.isFavorite ? Color.accentColor : Color.secondary)
                .contentTransition(.symbolEffect(.replace))
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(strings.text("favorite"))
        .accessibilityAddTraits(book.isFavorite ? [.isSelected] : [])
    }
}
