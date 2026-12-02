import Observation
import Shared
import SwiftUI
import UniformTypeIdentifiers

/// A message the composer shows over itself, as the Compose composer shows a snackbar in its sheet.
enum ShareImageMessage: String {
    case saved = "share_image_saved"
    case saveFailed = "share_image_save_failed"
    case photoLoadFailed = "share_photo_load_failed"
}

/// Keeps the image composer's ViewModel for the sheet's lifetime, follows its state and actions, decodes the photo
/// background, loads the card's fonts and logo, and renders the card to the PNG the ViewModel shares or saves.
@Observable
final class ShareVerseImageScreenModel {
    private static let messageDuration: Duration = .seconds(3)

    private(set) var state: ShareVerseUiState? = nil
    /// The photo background decoded once, for the card and its swatch.
    private(set) var photo: PlatformImage? = nil
    private(set) var logo: PlatformImage? = nil
    /// Each share card font's PostScript name once registered, by `ShareCardFont` name.
    private(set) var fontPostScriptNames: [String: String] = [:]
    private(set) var message: ShareImageMessage? = nil
    /// The logo and the fonts are loaded (or failed to), so a capture draws them instead of the stand-ins.
    private(set) var areResourcesLoaded = false
    var isPhotoPickerShown = false

    @ObservationIgnored private let photoDecoder = EncodedPhotoDecoder()
    @ObservationIgnored private var messageTask: Task<Void, Never>? = nil
    @ObservationIgnored private let connection: ViewModelConnection<ShareVerseViewModel>

    init(route: ShareVerseImageNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createShareVerseImage(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
        Task { @MainActor [weak self] in await self?.loadResources() }
    }

    /// The card can only be captured once its passage, logo and fonts loaded and its photo decoded, or the image would
    /// go without them.
    var isCaptureReady: Bool {
        guard let state, state.isReady, areResourcesLoaded else { return false }
        return !(state.background is ShareCardBackgroundUiModelPhoto) || photo != nil
    }

    func send(_ event: any ShareVerseUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        messageTask?.cancel()
        connection.clear()
    }

    /// Renders the card at the screen's scale and hands the PNG to the ViewModel, which shares or saves it.
    @MainActor
    func capture(scale: CGFloat, strings: VerseText, toEvent: (KotlinByteArray) -> any ShareVerseUiEvent) {
        guard isCaptureReady, let state else { return }
        let card = ShareCardView(
            state: state,
            photo: photo,
            logo: logo,
            fontPostScriptName: fontPostScriptNames[state.font.name],
            strings: strings
        )
        let renderer = ImageRenderer(content: card)
        renderer.scale = scale
        guard let data = renderer.pngData else { return }
        send(toEvent(NativeBytes.shared.toByteArray(data: data)))
    }

    /// Hands the picked image to the ViewModel as a file, as the Compose picker does, nil when cancelled.
    func receiveLibraryPhoto(_ provider: NSItemProvider?) {
        isPhotoPickerShown = false
        guard let provider else {
            sendPicked(nil)
            return
        }
        provider.loadDataRepresentation(forTypeIdentifier: UTType.image.identifier) { [weak self] data, _ in
            let url = data.flatMap(PickedPhotoFile.write(data:))
            DispatchQueue.main.async { self?.sendPicked(url) }
        }
    }

    private func sendPicked(_ url: URL?) {
        send(ShareVerseUiEventOnPhotoPicked(file: url.map { NativePhotoPicker.shared.createPickedFile(url: $0) }))
    }

    /// The selected font first, so the preview takes its face as soon as it can, then the logo and the other fonts.
    @MainActor
    private func loadResources() async {
        let selectedName = state?.font.name
        let names = NativeShareCard.shared.fonts.map(\.name)
        if let selectedName {
            await loadFont(selectedName)
        }
        if let data = try? await NativeShareCard.shared.loadLogo() {
            logo = PlatformImage(data: data)
        }
        for name in names where name != selectedName {
            await loadFont(name)
        }
        areResourcesLoaded = true
    }

    @MainActor
    private func loadFont(_ name: String) async {
        fontPostScriptNames[name] = await ReaderFontRegistry.shared.shareCardPostScriptName(for: name)
    }

    private func receive(_ state: ShareVerseUiState) {
        self.state = state
        let bytes = (state.background as? ShareCardBackgroundUiModelPhoto)?.image.bytes
        // The header read but the pixels didn't: the ViewModel falls back to the free card and says so.
        let image = photoDecoder.image(for: bytes) { [weak self] in
            self?.send(ShareVerseUiEventOnPhotoDecodeFailed.shared)
        }
        if image !== photo {
            photo = image
        }
    }

    private func handle(_ action: any ShareVerseUiAction) {
        switch action {
        case let share as ShareVerseUiActionShareImage:
            // The shared share sheet the Compose composer opens, over the topmost controller (this sheet).
            PlatformActions.share(message: share.content.shareText, imageBytes: share.imageBytes)
        case let save as ShareVerseUiActionSaveImage:
            saveToPhotos(save)
        case is ShareVerseUiActionLaunchPhotoPicker:
            isPhotoPickerShown = true
        case is ShareVerseUiActionNotifyPhotoLoadFailed:
            show(.photoLoadFailed)
        default:
            // Sharing as text belongs to the first step's sheet.
            break
        }
    }

    /// Saves through the same FileKit gallery save as the Compose composer, with the ViewModel's file name.
    private func saveToPhotos(_ save: ShareVerseUiActionSaveImage) {
        #if os(macOS)
        // `ShareImageGallery` is iOS-only Kotlin; the macOS image saver reports a failure too (`ImageSaver.macos`).
        show(.saveFailed)
        #else
        Task { @MainActor [weak self] in
            let result = try? await ShareImageGallery.shared.save(imageBytes: save.imageBytes, fileName: save.fileName)
            // A cancelled save says nothing, as in Compose.
            if result == ImageSaveResult.saved {
                self?.show(.saved)
            } else if result != ImageSaveResult.cancelled {
                self?.show(.saveFailed)
            }
        }
        #endif
    }

    private func show(_ message: ShareImageMessage) {
        messageTask?.cancel()
        self.message = message
        messageTask = Task { @MainActor [weak self] in
            try? await Task.sleep(for: Self.messageDuration)
            guard !Task.isCancelled else { return }
            self?.message = nil
        }
    }
}
