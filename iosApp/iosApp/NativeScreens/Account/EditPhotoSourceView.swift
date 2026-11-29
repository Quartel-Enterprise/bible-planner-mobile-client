import Observation
import PhotosUI
import Shared
import SwiftUI
import UIKit
import UniformTypeIdentifiers

/// Keeps the profile photo ViewModel for the screen's lifetime, follows its state and actions, and opens the system
/// photo picker or the camera when it asks. Serves the photo source sheet, which closes once the photo changes, and
/// the expanded photo, which stays open under the crop screen and after a change, as their shared routes do.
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
    @ObservationIgnored weak var screenController: UIViewController?
    @ObservationIgnored private let routeExit = RouteExit()
    @ObservationIgnored private let staysOpen: Bool

    @ObservationIgnored private let connection = ViewModelConnection<ProfilePhotoViewModel> {
        try NativeViewModels.shared.createProfilePhoto()
    }

    /// The expanded photo while its route is on the back stack, which the crop screen it opens hands its message to.
    private(set) static weak var openExpandedPhoto: EditPhotoSourceScreenModel?

    init(staysOpen: Bool = false) {
        self.staysOpen = staysOpen
        if staysOpen {
            Self.openExpandedPhoto = self
        }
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

    /// The ViewModel offers the camera on every phone; a device without one (the simulator) hides it.
    var isCameraOffered: Bool {
        (state?.isCameraAvailable ?? false) && UIImagePickerController.isSourceTypeAvailable(.camera)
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
        routeExit.leave { NativeNavigator.shared.navigateBack() }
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

    func receiveCameraPhoto(_ image: UIImage?) {
        isCameraShown = false
        guard let image else { return }
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let url = PickedPhotoFile.write(image: image)
            DispatchQueue.main.async { self?.sendPicked(url) }
        }
    }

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
            if staysOpen {
                // The crop screen goes over the expanded photo, which comes back once it closes.
                NativeNavigator.shared.navigate(route: openCrop.route)
            } else {
                routeExit.leave { NativeNavigator.shared.navigateReplacingTop(route: openCrop.route) }
            }
        } else if action is ProfilePhotoUiActionPhotoChanged {
            guard !staysOpen else { return }
            routeExit.leave { NativeNavigator.shared.navigateBack() }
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
        // The expanded photo stays open over the root, which would hide the root's snackbar.
        if message.isShownAfterClosing, !staysOpen {
            let strings = AccountText(localization: NativeLocalization.current())
            AccountMessage.show(strings.editProfileMessage(message), isDismissible: true, besides: screenController)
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
                sourceButton(strings.text("edit_profile_photo_gallery"), systemImage: "photo.on.rectangle") {
                    model.send(ProfilePhotoUiEventOnPickFromGalleryClick.shared)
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
            .fullScreenCover(isPresented: $model.isCameraShown, onDismiss: model.pickerDidDismiss) {
                CameraPicker(onFinish: model.receiveCameraPhoto)
                    .ignoresSafeArea()
            }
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

/// The system photo picker for one image, returning its item provider or nil when cancelled.
struct PhotoLibraryPicker: UIViewControllerRepresentable {
    let onFinish: (NSItemProvider?) -> Void

    func makeUIViewController(context: Context) -> PHPickerViewController {
        var configuration = PHPickerConfiguration()
        configuration.filter = .images
        configuration.selectionLimit = 1
        let picker = PHPickerViewController(configuration: configuration)
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: PHPickerViewController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(onFinish: onFinish)
    }

    final class Coordinator: NSObject, PHPickerViewControllerDelegate {
        private let onFinish: (NSItemProvider?) -> Void

        init(onFinish: @escaping (NSItemProvider?) -> Void) {
            self.onFinish = onFinish
        }

        func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
            onFinish(results.first?.itemProvider)
        }
    }
}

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

/// Writes a picked photo to a temporary JPEG the crop screen and the share composer can read: upright, and no larger
/// than the crop screen decodes, so an HEIC or a rotated camera photo reads the same as on the other platforms.
enum PickedPhotoFile {
    /// The longest side the shared crop screen draws (`MAX_DIMENSION_PX` in `:core:image`'s `ImageBitmapDecoder.kt`).
    private static let maxDimension: CGFloat = 2048
    private static let jpegQuality: CGFloat = 0.9

    static func write(data: Data) -> URL? {
        if let image = UIImage(data: data), let url = write(image: image) {
            return url
        }
        // Not an image UIKit reads: the shared screens report it as unreadable.
        return save(data)
    }

    static func write(image: UIImage) -> URL? {
        let longestSide = max(image.size.width, image.size.height)
        guard longestSide > 0 else { return nil }
        let scale = min(1, maxDimension / longestSide)
        let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        // Drawing applies the photo's orientation, so the pixels come out upright.
        let upright = UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
        return upright.jpegData(compressionQuality: jpegQuality).flatMap(save)
    }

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
