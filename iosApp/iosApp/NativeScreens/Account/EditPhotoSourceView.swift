import Observation
import PhotosUI
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif
import UniformTypeIdentifiers

/// What differs between the two screens over the profile photo ViewModel, passed in as the shared entries pass their
/// navigation callbacks: the photo source sheet replaces itself with the crop screen, closes once the photo changes
/// and leaves its closing messages to the root, and the expanded photo pushes the crop screen, stays open after a
/// change and shows every message in itself.
struct PhotoScreenStrategy {
    /// The screen's own route, which its close pops only while it is on top.
    let route: any NavRoute
    /// Opens the crop screen the ViewModel asks for; `exit` leaves this screen's route at most once.
    let openCrop: (_ action: ProfilePhotoUiActionOpenCrop, _ exit: RouteExit) -> Void
    let onPhotoChanged: (_ exit: RouteExit) -> Void
    /// Shows a message that outlives the screen, given the screen's own controller; nil shows it in the screen.
    let showClosingMessage: ((_ text: String, _ screen: PlatformViewController?) -> Void)?

    static let photoSource = PhotoScreenStrategy(
        route: EditPhotoSourceNavRoute.shared,
        openCrop: { action, exit in
            exit.leave { NativeNavigator.shared.navigateReplacingTop(route: action.route) }
        },
        onPhotoChanged: { exit in
            exit.leave { NativeNavigator.shared.navigateBack() }
        },
        showClosingMessage: { text, screen in
            AccountMessage.show(text, isDismissible: true, besides: screen)
        }
    )

    /// The crop screen goes over the expanded photo, which comes back once it closes; the root's snackbar would sit
    /// under the expanded photo, so it shows its messages itself.
    static let expandedPhoto = PhotoScreenStrategy(
        route: ExpandedPhotoNavRoute.shared,
        openCrop: { action, _ in NativeNavigator.shared.navigate(route: action.route) },
        onPhotoChanged: { _ in },
        showClosingMessage: nil
    )
}

/// Keeps the profile photo ViewModel for the screen's lifetime, follows its state and actions, and opens the system
/// photo picker or the camera when it asks; `PhotoScreenStrategy` holds what the photo source sheet and the expanded
/// photo do differently.
@Observable
final class EditPhotoSourceScreenModel {
    private(set) var state: ProfilePhotoUiState? = nil
    var message: EditProfileMessageKind? = nil
    var isPhotoPickerShown = false
    var isCameraShown = false
    /// A picker is up or still sliding away: UIKit drops an alert presented over it, so a message waits for it.
    @ObservationIgnored private var isPickerOnScreen = false
    @ObservationIgnored private var pendingMessage: EditProfileMessageKind? = nil
    /// The dialog's or sheet's own controller, which a message sent as it closes doesn't count as covering the root.
    @ObservationIgnored weak var screenController: PlatformViewController?
    @ObservationIgnored private let routeExit = RouteExit()
    @ObservationIgnored private let strategy: PhotoScreenStrategy

    @ObservationIgnored private let connection = ViewModelConnection<ProfilePhotoViewModel> {
        try NativeViewModels.shared.createProfilePhoto()
    }

    /// The expanded photo while its route is on the back stack, which the crop screen it opens hands its message to.
    /// Set by the screen that builds it, and cleared when it goes away.
    static weak var openExpandedPhoto: EditPhotoSourceScreenModel?

    init(strategy: PhotoScreenStrategy) {
        self.strategy = strategy
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    var profile: UserProfile? {
        state.flatMap { NativeLoadable.shared.valueOrNull(loadable: $0.profile) as? UserProfile }
    }

    /// The ViewModel offers the camera on every phone; a device without one (the simulator, a Mac) hides it.
    var isCameraOffered: Bool {
        #if os(iOS)
        (state?.isCameraAvailable ?? false) && UIImagePickerController.isSourceTypeAvailable(.camera)
        #else
        false
        #endif
    }

    /// A picked photo goes to the crop screen, which the Mac can't decode yet (`AvatarImageCropper`), so the Mac only
    /// offers the account provider's photo and removing it.
    var isGalleryOffered: Bool {
        #if os(iOS)
        true
        #else
        false
        #endif
    }

    /// Whether the message's alert shows; the alert's own dismissal clears it.
    var isMessageShown: Bool {
        get { message != nil }
        set { if !newValue { message = nil } }
    }

    func send(_ event: ProfilePhotoUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The shared sheet closes itself, without telling its ViewModel.
    func close() {
        routeExit.leave(from: strategy.route)
    }

    /// Hands the picked image to the ViewModel as a file, which opens the shared crop screen.
    func receiveLibraryPhoto(_ provider: NSItemProvider?) {
        isPhotoPickerShown = false
        guard let provider else { return }
        provider.loadDataRepresentation(forTypeIdentifier: UTType.image.identifier) { [weak self] data, _ in
            let url = data.flatMap(PickedPhotoFile.write(data:))
            DispatchQueue.main.async { self?.sendPicked(url) }
        }
    }

    #if os(iOS)
    func receiveCameraPhoto(_ image: UIImage?) {
        isCameraShown = false
        guard let image else { return }
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let url = PickedPhotoFile.write(image: image)
            DispatchQueue.main.async { self?.sendPicked(url) }
        }
    }
    #endif

    /// A picker finished sliding away: the message that came while it moved can show now.
    func pickerDidDismiss() {
        isPickerOnScreen = false
        if let pendingMessage {
            message = pendingMessage
            self.pendingMessage = nil
        }
    }

    func clear() {
        if Self.openExpandedPhoto === self {
            Self.openExpandedPhoto = nil
        }
        connection.clear()
    }

    /// A message from the crop screen this one opened, shown once this screen is back on top.
    func showReturned(_ message: EditProfileMessageKind) {
        show(message)
    }

    private func sendPicked(_ url: URL?) {
        send(ProfilePhotoUiEventOnImagePicked(file: url.map { NativePhotoPicker.shared.createPickedFile(url: $0) }))
    }

    private func handle(_ action: any ProfilePhotoUiAction) {
        if let openCrop = action as? ProfilePhotoUiActionOpenCrop {
            strategy.openCrop(openCrop, routeExit)
        } else if action is ProfilePhotoUiActionPhotoChanged {
            strategy.onPhotoChanged(routeExit)
        } else if action is ProfilePhotoUiActionLaunchGalleryPicker {
            isPickerOnScreen = true
            isPhotoPickerShown = true
        } else if action is ProfilePhotoUiActionLaunchCameraPicker {
            isPickerOnScreen = true
            isCameraShown = true
        } else if let snackbar = action as? ProfilePhotoUiActionShowSnackbar {
            show(EditProfileMessageKind(snackbar.message))
        }
    }

    private func show(_ message: EditProfileMessageKind?) {
        guard let message else { return }
        if message.isShownAfterClosing, let showClosingMessage = strategy.showClosingMessage {
            let strings = AccountText(localization: NativeLocalization.current())
            showClosingMessage(strings.editProfileMessage(message), screenController)
        } else if isPickerOnScreen {
            pendingMessage = message
        } else {
            self.message = message
        }
    }
}

/// The profile photo sheet: the account provider's photo, the photo library, the camera, or removing the photo.
struct EditPhotoSourceView: View {
    @Bindable var model: EditPhotoSourceScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        SheetNavigation(
            title: strings.text("edit_profile_photo_title"),
            doneTitle: strings.text("done"),
            onDone: model.close
        ) {
            List {
                if let profile = model.profile, profile.hasProviderPhoto, !profile.isUsingProviderPhoto {
                    sourceButton(strings.text("edit_profile_photo_use_provider"), systemImage: "person.crop.circle") {
                        model.send(ProfilePhotoUiEventOnUseProviderPhotoClick.shared)
                    }
                }
                if model.isGalleryOffered {
                    sourceButton(strings.text("edit_profile_photo_gallery"), systemImage: "photo.on.rectangle") {
                        model.send(ProfilePhotoUiEventOnPickFromGalleryClick.shared)
                    }
                }
                if model.isCameraOffered {
                    sourceButton(strings.text("edit_profile_photo_camera"), systemImage: "camera") {
                        model.send(ProfilePhotoUiEventOnTakePhotoClick.shared)
                    }
                }
                if model.profile?.hasVisiblePhoto == true {
                    Button(role: .destructive) {
                        model.send(ProfilePhotoUiEventOnRemovePhotoClick.shared)
                    } label: {
                        Label(strings.text("edit_profile_photo_remove"), systemImage: "trash")
                    }
                }
            }
        }
        .profilePhotoPickers(model: model, strings: strings, localization: $localization)
    }

    private func sourceButton(_ title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(title, systemImage: systemImage)
        }
    }
}

extension View {
    /// The photo library, the camera and the message alert the profile photo screens open from their model, in the
    /// in-app language they follow.
    func profilePhotoPickers(
        model: EditPhotoSourceScreenModel,
        strings: AccountText,
        localization: Binding<NativeLocalization>
    ) -> some View {
        modifier(ProfilePhotoPickers(model: model, strings: strings, localization: localization))
    }
}

private struct ProfilePhotoPickers: ViewModifier {
    @Bindable var model: EditPhotoSourceScreenModel
    let strings: AccountText
    @Binding var localization: NativeLocalization

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $model.isPhotoPickerShown, onDismiss: model.pickerDidDismiss) {
                PhotoLibraryPicker(onFinish: model.receiveLibraryPhoto)
                    .ignoresSafeArea()
            }
            #if os(iOS)
            .fullScreenCover(isPresented: $model.isCameraShown, onDismiss: model.pickerDidDismiss) {
                CameraPicker(onFinish: model.receiveCameraPhoto)
                    .ignoresSafeArea()
            }
            #endif
            // Waits for the screen to be on screen: a message from the crop screen arrives as it slides back in.
            .dialogAlert(model.message.map(strings.editProfileMessage) ?? "", isPresented: $model.isMessageShown) {
                Button(strings.text("ok"), role: .cancel) {}
            } message: {
                EmptyView()
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}

// The system photo picker for one image, returning its item provider or nil when cancelled.
#if os(iOS)
struct PhotoLibraryPicker: UIViewControllerRepresentable {
    let onFinish: (NSItemProvider?) -> Void

    func makeUIViewController(context: Context) -> PHPickerViewController {
        PhotoLibraryPickerCoordinator.makePicker(delegate: context.coordinator)
    }

    func updateUIViewController(_ uiViewController: PHPickerViewController, context: Context) {}

    func makeCoordinator() -> PhotoLibraryPickerCoordinator {
        PhotoLibraryPickerCoordinator(onFinish: onFinish)
    }
}
#else
struct PhotoLibraryPicker: NSViewControllerRepresentable {
    let onFinish: (NSItemProvider?) -> Void

    func makeNSViewController(context: Context) -> PHPickerViewController {
        PhotoLibraryPickerCoordinator.makePicker(delegate: context.coordinator)
    }

    func updateNSViewController(_ nsViewController: PHPickerViewController, context: Context) {}

    func makeCoordinator() -> PhotoLibraryPickerCoordinator {
        PhotoLibraryPickerCoordinator(onFinish: onFinish)
    }
}
#endif

final class PhotoLibraryPickerCoordinator: NSObject, PHPickerViewControllerDelegate {
    private let onFinish: (NSItemProvider?) -> Void

    init(onFinish: @escaping (NSItemProvider?) -> Void) {
        self.onFinish = onFinish
    }

    static func makePicker(delegate: PhotoLibraryPickerCoordinator) -> PHPickerViewController {
        var configuration = PHPickerConfiguration()
        configuration.filter = .images
        configuration.selectionLimit = 1
        let picker = PHPickerViewController(configuration: configuration)
        picker.delegate = delegate
        return picker
    }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        onFinish(results.first?.itemProvider)
    }
}

#if os(iOS)
/// The system camera, front-facing like the shared screen's, returning the photo or nil when cancelled.
struct CameraPicker: UIViewControllerRepresentable {
    let onFinish: (UIImage?) -> Void

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        if UIImagePickerController.isCameraDeviceAvailable(.front) {
            picker.cameraDevice = .front
        }
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(onFinish: onFinish)
    }

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        private let onFinish: (UIImage?) -> Void

        init(onFinish: @escaping (UIImage?) -> Void) {
            self.onFinish = onFinish
        }

        func imagePickerController(
            _ picker: UIImagePickerController,
            didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]
        ) {
            onFinish(info[.originalImage] as? UIImage)
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            onFinish(nil)
        }
    }
}

#endif

/// Writes a picked photo to a temporary JPEG the crop screen and the share composer can read: upright, and no larger
/// than the crop screen decodes, so an HEIC or a rotated camera photo reads the same as on the other platforms.
enum PickedPhotoFile {
    /// The longest side the shared crop screen draws (`MAX_DIMENSION_PX` in `:core:image`'s `ImageBitmapDecoder.kt`).
    private static let maxDimension: CGFloat = 2048
    private static let jpegQuality: CGFloat = 0.9

    static func write(data: Data) -> URL? {
        if let image = PlatformImage(data: data), let url = write(image: image) {
            return url
        }
        // Not an image UIKit reads: the shared screens report it as unreadable.
        return save(data)
    }

    static func write(image: PlatformImage) -> URL? {
        let pixels = pixelSize(of: image)
        let longestSide = max(pixels.width, pixels.height)
        guard longestSide > 0 else { return nil }
        let scale = min(1, maxDimension / longestSide)
        let size = CGSize(width: pixels.width * scale, height: pixels.height * scale)
        return jpegData(of: image, size: size).flatMap(save)
    }

    /// The photo's size in pixels. A UIImage read from data has a scale of 1, so its size is in pixels already; an
    /// NSImage's size is in points from the file's resolution (a 144 dpi photo reads at half its pixels).
    private static func pixelSize(of image: PlatformImage) -> CGSize {
        #if os(iOS)
        return image.size
        #else
        var largest = CGSize.zero
        for representation in image.representations {
            let width = CGFloat(representation.pixelsWide)
            let height = CGFloat(representation.pixelsHigh)
            if width * height > largest.width * largest.height {
                largest = CGSize(width: width, height: height)
            }
        }
        return largest.width > 0 && largest.height > 0 ? largest : image.size
        #endif
    }

    #if os(iOS)
    private static func jpegData(of image: UIImage, size: CGSize) -> Data? {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        // Drawing applies the photo's orientation, so the pixels come out upright.
        let upright = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
        return upright.jpegData(compressionQuality: jpegQuality)
    }
    #else
    private static func jpegData(of image: NSImage, size: CGSize) -> Data? {
        guard let bitmap = NSBitmapImageRep(
            bitmapDataPlanes: nil,
            pixelsWide: Int(size.width),
            pixelsHigh: Int(size.height),
            bitsPerSample: 8,
            samplesPerPixel: 4,
            hasAlpha: true,
            isPlanar: false,
            colorSpaceName: .deviceRGB,
            bytesPerRow: 0,
            bitsPerPixel: 0
        ) else { return nil }
        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: bitmap)
        image.draw(in: CGRect(origin: .zero, size: size))
        NSGraphicsContext.restoreGraphicsState()
        return bitmap.representation(using: .jpeg, properties: [.compressionFactor: jpegQuality])
    }
    #endif

    private static let filePrefix = "profile-photo-"

    /// The crop screen reads the file after this sheet is gone, so the photos picked before are deleted here instead.
    private static func save(_ data: Data) -> URL? {
        deleteEarlierFiles()
        let url = FileManager.default.temporaryDirectory
            .appendingPathComponent("\(filePrefix)\(UUID().uuidString)")
            .appendingPathExtension("jpg")
        do {
            try data.write(to: url, options: .atomic)
            return url
        } catch {
            return nil
        }
    }
}

private extension PickedPhotoFile {
    static func deleteEarlierFiles() {
        let fileManager = FileManager.default
        let directory = fileManager.temporaryDirectory
        let names = (try? fileManager.contentsOfDirectory(atPath: directory.path)) ?? []
        for name in names where name.hasPrefix(filePrefix) {
            try? fileManager.removeItem(at: directory.appendingPathComponent(name))
        }
    }
}
