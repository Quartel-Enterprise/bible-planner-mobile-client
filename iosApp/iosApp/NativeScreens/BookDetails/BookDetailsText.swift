import Shared

/// Maps the book details state to text in the in-app language. Book names, group titles and synopses come from the
/// shared Compose resources through `NativeBookNames`.
struct BookDetailsText: Equatable, LocalizedStringTable {
    static let table = "BookDetails"

    let localization: NativeLocalization
    /// The book's name, empty until it loads.
    let bookName: String
    /// The book's group title, empty until it loads.
    let groupTitle: String

    func readCount(read: Int32, total: Int32) -> String {
        format("read_count", Int(read), Int(total))
    }

    func toggleAllTitle(areAllChaptersRead: Bool) -> String {
        areAllChaptersRead ? text("mark_all_as_unread") : text("mark_all_as_read")
    }
}
