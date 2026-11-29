import Foundation
import Shared

/// A Bible version's download as a Swift enum, since `DownloadStatusModel` is a sealed interface Swift sees as a
/// protocol.
enum BibleDownloadKind: Equatable {
    case notStarted
    case downloading(progress: Double)
    case paused(progress: Double)
    case downloaded

    init(_ status: DownloadStatusModel) {
        switch status {
        case let downloading as DownloadStatusModelInProgressDownloading:
            self = .downloading(progress: Double(downloading.progress))
        case let paused as DownloadStatusModelInProgressPaused:
            self = .paused(progress: Double(paused.progress))
        case is DownloadStatusModelDownloaded:
            self = .downloaded
        default:
            self = .notStarted
        }
    }

    /// The share downloaded so far, from 0 to 1, while a download is under way.
    var progress: Double? {
        switch self {
        case let .downloading(progress), let .paused(progress): progress
        case .notStarted, .downloaded: nil
        }
    }
}

/// Maps the Bible version sheets' state to text in the in-app language.
struct BibleVersionText: Equatable, LocalizedStringTable {
    static let table = "BibleVersion"

    let localization: NativeLocalization

    /// What the row says under the version's name: its download, its size and whether it has an update.
    func status(_ download: BibleDownloadKind, hasPendingUpdate: Bool, size: Int64?) -> String {
        switch download {
        case .downloaded:
            withSize(text(hasPendingUpdate ? "update_available" : "downloaded"), size: size)
        case let .downloading(progress):
            withDownloadedSize(format("downloading_progress", percentText(progress)), progress: progress, size: size)
        case let .paused(progress):
            withDownloadedSize(format("paused_progress", percentText(progress)), progress: progress, size: size)
        case .notStarted:
            size.map(sizeText) ?? text("tap_to_download")
        }
    }

    /// A file size in the user's locale, such as "8.2 MB".
    func sizeText(_ bytes: Int64) -> String {
        bytes.formatted(.byteCount(style: .file).locale(locale))
    }

    func updateTitle(selectedCount: Int) -> String {
        selectedCount > 1 ? format("update_count", selectedCount) : text("update")
    }

    private func percentText(_ progress: Double) -> String {
        progress.formatted(.percent.precision(.fractionLength(0)).locale(locale))
    }

    private func withSize(_ status: String, size: Int64?) -> String {
        guard let size else { return status }
        return format("status_with_size", status, sizeText(size))
    }

    private func withDownloadedSize(_ status: String, progress: Double, size: Int64?) -> String {
        guard let size else { return status }
        let downloaded = format("size_progress", sizeText(Int64(Double(size) * progress)), sizeText(size))
        return format("status_with_size", status, downloaded)
    }
}

/// Builds the Bible version sheet and the pending updates sheet, each with its own screen model.
enum BibleVersionScreens {
    static func bibleVersion() -> any NativeSheetScreen {
        let model = BibleVersionScreenModel()
        return SwiftUISheetScreen(
            rootView: BibleVersionView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(BibleVersionUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func pendingUpdates() -> any NativeSheetScreen {
        let model = PendingBibleUpdatesScreenModel()
        return SwiftUISheetScreen(
            rootView: PendingBibleUpdatesView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel, model.dismiss),
            onDispose: model.clear
        )
    }
}
