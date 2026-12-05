import Shared
import SwiftUI

/// The Books tab: the books by group and testament, with search, filters, sorting and a list or grid layout.
struct BooksView: View {
    let model: BooksScreenModel
    @State private var localization = NativeLocalization.current()
    @State private var groupTitles: [String: String] = [:]
    @State private var testamentTitles: [String: String] = [:]
    @State private var searchText = ""

    var body: some View {
        let strings = BooksText(localization: localization, groupTitles: groupTitles, testamentTitles: testamentTitles)
        BooksContent(
            state: model.state,
            scrollToTopRequest: model.scrollToTopRequest,
            strings: strings,
            onEvent: { event in
                // One book beside the list: the open one leaves before another opens, and stays on a tap on its row.
                if let click = event as? BooksUiEventOnBookClick,
                   !BooksSidePane.shared.willOpen(bookId: click.book.id.name) {
                    return
                }
                model.send(event)
            }
        )
        .navigationTitle(strings.text("title"))
        #if os(iOS)
        // The tab bar names the tab, and the search field is the first thing under the bar's buttons.
        .toolbar(removing: .title)
        #endif
        .searchable(
            text: $searchText,
            placement: .alwaysShown,
            prompt: Text(strings.text("search_prompt"))
        )
        .onChange(of: searchText) { _, query in
            model.send(BooksUiEventOnSearchQueryChange(query: query))
        }
        .environment(\.locale, localization.locale)
        .task(id: localization.languageTag) {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            // On a failure the headers stay empty instead of the screen failing.
            do {
                groupTitles = try await NativeBookNames.shared.loadGroupTitles()
            } catch {
                dlog("Failed to load the book group titles: \(error)", tag: "BOOKS")
            }
            do {
                testamentTitles = try await NativeBookNames.shared.loadTestamentTitles()
            } catch {
                dlog("Failed to load the testament titles: \(error)", tag: "BOOKS")
            }
        }
        .followingAppLanguage($localization)
    }
}

private enum RowID {
    static let top = "books_top"
}

private struct BooksContent: View {
    /// Keeps the grid's cards and the list's rows from stretching across a wide iPad screen.
    private let regularContentMaxWidth: CGFloat = 900

    let state: (any BooksUiState)?
    let scrollToTopRequest: Int
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    @State private var usesTwoColumnList = false
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        // Success with no books at all means the books aren't loaded yet (the database is still being seeded).
        if let success = state as? BooksUiStateSuccess, !success.books.isEmpty {
            ScrollViewReader { proxy in
                layout(state: success)
                    .overlay {
                        if isEmpty(success) {
                            ContentUnavailableView(
                                strings.text("empty_title"),
                                systemImage: "book.closed",
                                description: Text(strings.text("empty_message"))
                            )
                        }
                    }
                    .onChange(of: scrollToTopRequest) {
                        // Next turn of the main queue, so the list already has the rows the same state swapped in.
                        DispatchQueue.main.async {
                            withAnimation {
                                proxy.scrollTo(RowID.top, anchor: .top)
                            }
                        }
                    }
            }
            .toolbar { toolbarContent(state: success) }
        } else {
            BooksSkeleton(label: strings.text("loading"), maxWidth: regularContentMaxWidth)
        }
    }

    private func isEmpty(_ state: BooksUiStateSuccess) -> Bool {
        state.shouldShowTestamentToggle ? state.visibleGroups.isEmpty : state.filteredBooks.isEmpty
    }

    /// From this width a list row would stretch, so the list lays its books out in two columns.
    private let twoColumnListMinWidth: CGFloat = 600

    private func layout(state: BooksUiStateSuccess) -> some View {
        Group {
            switch BookLayoutKind(state.layoutFormat) {
            case .list:
                // An accessibility text size needs the whole width for a row.
                if usesTwoColumnList, !dynamicTypeSize.isAccessibilitySize {
                    twoColumnList(state: state)
                } else {
                    list(state: state)
                }
            case .grid:
                grid(state: state)
            }
        }
        .onGeometryChange(for: Bool.self) { geometry in
            geometry.size.width >= twoColumnListMinWidth
        } action: { isWide in
            usesTwoColumnList = isWide
        }
    }

    // MARK: Two-column list

    /// The list on a wide screen: each group's books in two cards side by side, read down the first and then the
    /// second, so a row stays short enough to read its name and its progress together.
    private func twoColumnList(state: BooksUiStateSuccess) -> some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 12) {
                if state.shouldShowTestamentToggle {
                    testamentPicker(state: state)
                        .frame(maxWidth: 420)
                        .id(RowID.top)
                    ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                        gridHeader(strings.groupTitle(presentationGroup.group))
                        BookColumns(books: presentationGroup.books, searchQuery: state.searchQuery, strings: strings, onEvent: onEvent)
                    }
                } else if !state.filteredBooks.isEmpty {
                    gridHeader(strings.booksCount(state.filteredBooks.count))
                        .id(RowID.top)
                    BookColumns(books: state.filteredBooks, searchQuery: state.searchQuery, strings: strings, onEvent: onEvent)
                }
            }
            .padding()
            .frame(maxWidth: regularContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }

    // MARK: List

    private func list(state: BooksUiStateSuccess) -> some View {
        List {
            if state.shouldShowTestamentToggle {
                Section {
                    testamentPicker(state: state)
                        .id(RowID.top)
                }
                ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                    Section(strings.groupTitle(presentationGroup.group)) {
                        bookRows(presentationGroup.books, state: state)
                    }
                }
            } else if !state.filteredBooks.isEmpty {
                Section {
                    bookRows(state.filteredBooks, state: state)
                } header: {
                    Text(strings.booksCount(state.filteredBooks.count))
                        .id(RowID.top)
                }
            }
        }
        .groupedList()
    }

    private func bookRows(_ books: [BookPresentationModel], state: BooksUiStateSuccess) -> some View {
        ForEach(books, id: \.id) { book in
            BookRow(book: book, searchQuery: state.searchQuery, strings: strings, onEvent: onEvent)
        }
    }

    // MARK: Grid

    private func grid(state: BooksUiStateSuccess) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if state.shouldShowTestamentToggle {
                    testamentPicker(state: state)
                        .id(RowID.top)
                } else if !state.filteredBooks.isEmpty {
                    gridHeader(strings.booksCount(state.filteredBooks.count))
                        .id(RowID.top)
                }
                LazyVGrid(
                    columns: [GridItem(.adaptive(minimum: 150), spacing: 12)],
                    alignment: .leading,
                    spacing: 12
                ) {
                    if state.shouldShowTestamentToggle {
                        ForEach(state.visibleGroups, id: \.groupKey) { presentationGroup in
                            Section {
                                bookCards(presentationGroup.books, state: state)
                            } header: {
                                gridHeader(strings.groupTitle(presentationGroup.group))
                            }
                        }
                    } else {
                        bookCards(state.filteredBooks, state: state)
                    }
                }
            }
            .padding()
            .frame(maxWidth: regularContentMaxWidth)
            .frame(maxWidth: .infinity)
        }
        .background(Color(uiColor: .systemGroupedBackground))
    }

    private func bookCards(_ books: [BookPresentationModel], state: BooksUiStateSuccess) -> some View {
        ForEach(books, id: \.id) { book in
            BookCard(book: book, searchQuery: state.searchQuery, strings: strings, onEvent: onEvent)
        }
    }

    private func gridHeader(_ title: String) -> some View {
        Text(title)
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 12)
            .accessibilityAddTraits(.isHeader)
    }

    // MARK: Testament

    private func testamentPicker(state: BooksUiStateSuccess) -> some View {
        let selectedFilter = state.selectedTestamentFilter
        let selection = Binding<BookTestamentFilter>(
            get: { selectedFilter },
            set: { filter in
                if filter != selectedFilter {
                    onEvent(BooksUiEventOnTestamentSelect(testamentFilter: filter))
                }
            }
        )
        return Picker(strings.text("testament"), selection: selection) {
            ForEach(BookTestamentFilter.entries, id: \.self) { filter in
                Text(strings.testamentTitle(filter))
                    .tag(filter)
            }
        }
        .adaptiveSegmentedPickerStyle()
    }

    // MARK: Toolbar

    @ToolbarContentBuilder
    private func toolbarContent(state: BooksUiStateSuccess) -> some ToolbarContent {
        ToolbarItemGroup(placement: .trailingBar) {
            filterMenu(state: state)
            viewOptionsMenu(state: state)
        }
    }

    private func filterMenu(state: BooksUiStateSuccess) -> some View {
        let isFiltering = state.filterOptions.contains { $0.isSelected }
        return Menu {
            ForEach(state.filterOptions, id: \.type) { option in
                if let kind = BookFilterKind(option.type) {
                    Toggle(isOn: Binding(
                        get: { option.isSelected },
                        set: { _ in onEvent(BooksUiEventOnToggleFilter(filterType: option.type)) }
                    )) {
                        Label(strings.filterTitle(kind), systemImage: strings.filterSymbol(kind))
                    }
                }
            }
        } label: {
            Label(strings.text("filter"), systemImage: BarSymbol.filter(isActive: isFiltering))
        }
    }

    private func viewOptionsMenu(state: BooksUiStateSuccess) -> some View {
        let selectedLayout = state.layoutFormat
        let layoutSelection = Binding<BookLayoutFormat>(
            get: { selectedLayout },
            set: { format in
                if format != selectedLayout {
                    onEvent(BooksUiEventOnLayoutFormatSelect(layoutFormat: format))
                }
            }
        )
        return Menu {
            Picker(strings.text("layout"), selection: layoutSelection) {
                ForEach(BookLayoutFormat.entries, id: \.self) { format in
                    let kind = BookLayoutKind(format)
                    Label(strings.layoutTitle(kind), systemImage: strings.layoutSymbol(kind))
                        .tag(format)
                }
            }
            .pickerStyle(.inline)
            Section(strings.text("sort_by")) {
                ForEach(BookSortOrder.entries, id: \.self) { order in
                    sortToggle(order: order, selectedOrder: state.sortOrder)
                }
            }
        } label: {
            Label(strings.text("view_options"), systemImage: BarSymbol.more)
        }
    }

    @ViewBuilder
    private func sortToggle(order: BookSortOrder, selectedOrder: BookSortOrder?) -> some View {
        if let kind = BookSortKind(order) {
            // Picking the selected order again clears it, back to the canonical order.
            Toggle(isOn: Binding(
                get: { order == selectedOrder },
                set: { _ in onEvent(BooksUiEventOnSortOrderSelect(sortOrder: order)) }
            )) {
                Label(strings.sortTitle(kind), systemImage: strings.sortSymbol(kind))
            }
        }
    }
}
