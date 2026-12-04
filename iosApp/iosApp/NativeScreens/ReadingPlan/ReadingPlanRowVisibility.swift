import Combine

/// Which rows of the reading plan are on screen, and whether that includes the active day's row.
///
/// Each concrete row has its own id, so a row that scrolls in or out only adds or removes itself and the set can't get
/// stuck the way a counter can. It lives outside the list's state and publishes only the derived
/// `isActiveRowVisible`, so a row scrolling in or out doesn't rebuild every week section.
final class ReadingPlanRowVisibility: ObservableObject {
    /// What decides which rows count as the active one; the list sets it from the state and its layout.
    struct ActiveRow: Equatable {
        var isLoaded: Bool
        var activeWeekNumber: Int32?
        /// Split, the hero sits in its own list that never scrolls away, so only the weeks list decides.
        var countsHero: Bool
        /// The layout whose rows count: see `layout(isSplit:)`.
        var layout: String
    }

    static let heroRowID = "hero"

    @Published private(set) var isActiveRowVisible = true

    /// The rows on screen, by the layout that drew them.
    private var visibleRowIDsByLayout: [String: Set<String>] = [:]
    private var activeRow = ActiveRow(
        isLoaded: false,
        activeWeekNumber: nil,
        countsHero: true,
        layout: ReadingPlanRowVisibility.layout(isSplit: false)
    )

    /// One name per arrangement of the lists. Turning an iPhone swaps one list for two with the same rows, and the
    /// new rows may appear before the old ones disappear: kept apart, an old row leaving can't remove a new one.
    static func layout(isSplit: Bool) -> String {
        isSplit ? "split" : "single"
    }

    /// The id of a week's label or one of its days. The section is part of it, so a week moving to another section
    /// appears there under a new id before its old copy disappears, instead of the old copy removing it.
    static func weekRowID(section: String, weekNumber: Int32, row: String) -> String {
        "\(section)|week_\(weekNumber)|\(row)"
    }

    func setRowVisible(_ rowID: String, _ isVisible: Bool, layout: String) {
        if isVisible {
            visibleRowIDsByLayout[layout, default: []].insert(rowID)
        } else {
            visibleRowIDsByLayout[layout]?.remove(rowID)
        }
        publish()
    }

    func update(activeRow: ActiveRow) {
        self.activeRow = activeRow
        publish()
    }

    private func publish() {
        let isVisible = computeIsActiveRowVisible()
        if isVisible != isActiveRowVisible {
            isActiveRowVisible = isVisible
        }
    }

    private func computeIsActiveRowVisible() -> Bool {
        guard activeRow.isLoaded else { return true }
        let visibleRowIDs = visibleRowIDsByLayout[activeRow.layout] ?? []
        if activeRow.countsHero, visibleRowIDs.contains(Self.heroRowID) { return true }
        guard let activeWeekNumber = activeRow.activeWeekNumber else { return false }
        let weekComponent = "week_\(activeWeekNumber)"
        return visibleRowIDs.contains { rowID in
            let components = rowID.split(separator: "|")
            return components.count > 1 && components[1] == weekComponent
        }
    }
}
