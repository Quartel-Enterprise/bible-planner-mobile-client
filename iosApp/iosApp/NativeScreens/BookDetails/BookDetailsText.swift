import Shared

/// Maps the book details state to text in the in-app language. Book names, group titles and synopses come from the
/// shared Compose resources through `NativeBookNames`.
struct BookDetailsText: Equatable, LocalizedStringTable {
    static let table = "BookDetails"

    let localization: NativeLocalization
    /// Book names by `BookId` name.
    let bookNames: [String: String]
    /// Book group titles by `NativeBookNames.getGroupKey`.
    let groupTitles: [String: String]

    func bookName(_ id: BookId) -> String {
        bookNames[id.name] ?? ""
    }

    func groupTitle(_ group: any BookGroup) -> String {
        groupTitles[NativeBookNames.shared.getGroupKey(group: group)] ?? ""
    }

    func readCount(read: Int32, total: Int32) -> String {
        format("read_count", Int(read), Int(total))
    }

    func toggleAllTitle(areAllChaptersRead: Bool) -> String {
        areAllChaptersRead ? text("mark_all_as_unread") : text("mark_all_as_read")
    }
}
