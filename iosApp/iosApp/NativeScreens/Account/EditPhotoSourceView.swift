import Observation
import PhotosUI
import Shared
import SwiftUI
import UIKit

/// Keeps the profile photo ViewModel for the sheet's lifetime, follows its state and actions, and opens the system
/// photo picker or the camera when it asks.
@Observable
final class EditPhotoSourceScreenModel {
    private(set) var state: ProfilePhotoUiState? = nil
    var message: EditProfileMessageKind? = nil
    var isPhotoPickerShown = false
    var isCameraShown = false
    var pickedItem: PhotosPickerItem? = nil

    @ObservationIgnored private let connection = ViewModelConnection<ProfilePhotoViewModel> {
        try NativeViewModels.shared.createProfilePhoto()
    }

    init() {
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
        NativeNavigator.shared.navigateBack()
    }

    /// Hands the picked image to the ViewModel as a file, which opens the shared crop screen.
    func receivePickedItem() {
        guard let item = pickedItem else { return }
        pickedItem = nil
        Task { @MainActor [weak self] in
            let data = try? await item.loadTransferable(type: Data.self)
            let url = await Task.detached(priority: .userInitiated) { data.flatMap(PickedPhotoFile.write(data:)) }.value
            self?.sendPicked(url)
        }
    }

    func receiveCameraPhoto(_ image: UIImage?) {
        isCameraShown = false
        guard let image else { return }
        Task { @MainActor [weak self] in
            let url = await Task.detached(priority: .userInitiated) { PickedPhotoFile.write(image: image) }.value
            self?.sendPicked(url)
        }
    }

    func clear() {
        connection.clear()
    }

    private func sendPicked(_ url: URL?) {
        send(ProfilePhotoUiEventOnImagePicked(file: url.map { NativePhotoPicker.shared.createPickedFile(url: $0) }))
    }

    private func handle(_ action: any ProfilePhotoUiAction) {
        if let openCrop = action as? ProfilePhotoUiActionOpenCrop {
            NativeNavigator.shared.navigateReplacingTop(route: openCrop.route)
        } else if action is ProfilePhotoUiActionPhotoChanged {
            NativeNavigator.shared.navigateBack()
        } else if action is ProfilePhotoUiActionLaunchGalleryPicker {
            isPhotoPickerShown = true
        } else if action is ProfilePhotoUiActionLaunchCameraPicker {
            isCameraShown = true
        } else if let snackbar = action as? ProfilePhotoUiActionShowSnackbar {
            show(EditProfileMessageKind(snackbar.message))
        }
    }

    private func show(_ message: EditProfileMessageKind?) {
        guard let message else { return }
        if message.isShownAfterClosing {
            let strings = AccountText(localization: NativeLocalization.current())
            NativeSnackbar.shared.show(text: strings.editProfileMessage(message), isDismissible: true)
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
        .photosPicker(isPresented: $model.isPhotoPickerShown, selection: $model.pickedItem, matching: .images)
        .onChange(of: model.pickedItem) { _, _ in model.receivePickedItem() }
        .fullScreenCover(isPresented: $model.isCameraShown) {
            CameraPicker(onFinish: model.receiveCameraPhoto)
                .ignoresSafeArea()
        }
        .alert(model.message.map(strings.editProfileMessage) ?? "", isPresented: $model.isMessageShown) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }

    private func sourceButton(_ title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(title, systemImage: systemImage)
        }
    }
}

/// The system camera, front-facing like the shared screen's, returning the photo or nil when cancelled.
private struct CameraPicker: UIViewControllerRepresentable {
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

/// Writes a picked photo to a temporary JPEG the shared crop screen can read: upright, and no larger than the crop
/// screen decodes, so an HEIC or a rotated camera photo reads the same as on the other platforms.
enum PickedPhotoFile {
    /// The longest side the shared crop screen keeps (`DecodeImageBitmapImpl.MAX_DIMENSION_PX`).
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

    private static func save(_ data: Data) -> URL? {
        let url = FileManager.default.temporaryDirectory
            .appendingPathComponent("profile-photo-\(UUID().uuidString)")
            .appendingPathExtension("jpg")
        do {
            try data.write(to: url, options: .atomic)
            return url
        } catch {
            return nil
        }
    }
}
