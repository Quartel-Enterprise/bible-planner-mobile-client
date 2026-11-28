import Shared

/// One row of the text's list: `scrollPosition` reports the topmost one, so every row has a stable identity.
enum ReadItemID: Hashable {
    case loadingPrevious
    case loadingNext
    case header(ReadChapterKey)
    case verse(ReadChapterKey, Int32)
    case study(ReadChapterKey)
    case end(ReadChapterKey)

    var chapter: ReadChapterKey? {
        switch self {
        case .loadingPrevious, .loadingNext: nil
        case let .header(chapter), let .verse(chapter, _), let .study(chapter), let .end(chapter): chapter
        }
    }
}

struct ReadRow: Identifiable {
    enum Kind {
        case loading
        case header(ReadChapterUiModel)
        case verse(ReadChapterUiModel, VerseUiModel)
        case study(ReadChapterUiModel)
        case end(ReadChapterUiModel)
    }

    let id: ReadItemID
    let kind: Kind

    /// Flattens the chapters into the rows the list draws, in the shared reader's order: the chapter's header, its
    /// verses, the study card when the study doesn't open beside the reader, and the chapter's end.
    static func rows(state: ReadUiState, chapters: [ReadChapterUiModel]) -> [ReadRow] {
        var rows: [ReadRow] = []
        if state.isLoadingPreviousChapter {
            rows.append(ReadRow(id: .loadingPrevious, kind: .loading))
        }
        for chapter in chapters {
            let key = ReadChapterKey(chapter)
            rows.append(ReadRow(id: .header(key), kind: .header(chapter)))
            for verse in chapter.verses {
                rows.append(ReadRow(id: .verse(key, verse.number), kind: .verse(chapter, verse)))
            }
            if !state.isChapterStudyBeside {
                rows.append(ReadRow(id: .study(key), kind: .study(chapter)))
            }
            rows.append(ReadRow(id: .end(key), kind: .end(chapter)))
        }
        if state.isLoadingNextChapter {
            rows.append(ReadRow(id: .loadingNext, kind: .loading))
        }
        return rows
    }
}
