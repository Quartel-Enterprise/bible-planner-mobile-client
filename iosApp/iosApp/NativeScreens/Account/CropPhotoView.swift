import Observation
import Shared
import SwiftUI

/// Keeps the crop screen's ViewModel for the screen's lifetime, follows its state, decodes the picked photo once, and
/// shows the message it emits as it closes once the screen is gone and the sheet below it is back.
@Observable
final class CropPhotoScreenModel {
    private(set) var state: CropPhotoUiState? = nil
    private(set) var photo: PlatformImage? = nil

    @ObservationIgnored private let photoDecoder = EncodedPhotoDecoder()
    @ObservationIgnored private let connection: ViewModelConnection<CropPhotoViewModel>
    /// The message the screen sent as it closes, shown once it is gone.
    @ObservationIgnored private var closingMessage: String? = nil

    init(route: CropPhotoNavRoute) {
        connection = ViewModelConnection { try NativeViewModels.shared.createCropPhoto(route: route) }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: any CropPhotoUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
        guard let text = closingMessage else { return }
        closingMessage = nil
        // The crop is an entry of its own, not a sheet: the sheet below it (account details) comes back as it goes,
        // and Compose asks for it only after this screen is disposed, so the message waits a turn, then for that sheet
        // to be on screen, and shows over it instead of on a snackbar it would cover.
        DispatchQueue.main.async {
            NativeSheetPresenter.afterArrivingSheets {
                AccountMessage.show(text, isDismissible: true, besides: nil)
            }
        }
    }

    private func receive(_ state: CropPhotoUiState) {
        self.state = state
        // A failed load clears the image as the screen closes; the photo decoded before stays until then.
        guard let loaded = state.image as? ImageResultLoaded else { return }
        // The ViewModel only read the header: pixels that don't decode close the screen as unreadable.
        let image = photoDecoder.image(for: loaded.image.bytes) { [weak self] in
            self?.send(CropPhotoUiEventOnPhotoDecodeFailed.shared)
        }
        if image !== photo {
            photo = image
        }
    }

    /// The screen is closing as it reports, so the message goes to the expanded photo it was opened from, which shows
    /// it as an alert, or waits until this screen is disposed (see `clear`).
    private func handle(_ action: any CropPhotoUiAction) {
        guard let snackbar = action as? CropPhotoUiActionShowSnackbar,
              let message = EditProfileMessageKind(snackbar.message) else { return }
        if let expandedPhoto = EditPhotoSourceScreenModel.openExpandedPhoto {
            expandedPhoto.showReturned(message)
            return
        }
        let strings = AccountText(localization: NativeLocalization.current())
        closingMessage = strings.editProfileMessage(message)
    }
}

/// Frames the picked photo in the avatar's circle: drag and pinch or the slider to zoom, flip and rotate, then save.
struct CropPhotoView: View {
    private static let circleWidthRatio: CGFloat = 0.9
    private static let maxCircleDiameter: CGFloat = 360
    private static let screenBackground = Color(red: 0x0B / 255, green: 0x0B / 255, blue: 0x0F / 255)

    let model: CropPhotoScreenModel
    @State private var localization = NativeLocalization.current()
    /// The gesture's value at its last step; gesture state resets however the gesture ends, cancelled included.
    @GestureState private var lastTranslation: CGSize = .zero
    @GestureState private var lastMagnification: CGFloat = 1

    var body: some View {
        let strings = AccountText(localization: localization)
        ZStack {
            Self.screenBackground.ignoresSafeArea()
            if let state = model.state, let loaded = state.image as? ImageResultLoaded {
                VStack(spacing: 0) {
                    header(strings: strings)
                    cropArea(state: state, loaded: loaded)
                    zoomControl(state: state, strings: strings)
                    orientationRow(strings: strings)
                    actionRow(strings: strings)
                }
            }
        }
        .environment(\.colorScheme, .dark)
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }

    private func header(strings: AccountText) -> some View {
        ZStack {
            Text(strings.text("edit_profile_crop_title"))
                .font(.headline)
                .foregroundStyle(.white)
            HStack {
                Button {
                    model.send(CropPhotoUiEventOnCancelClick.shared)
                } label: {
                    Image(systemName: "xmark")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.white)
                        .frame(width: 44, height: 44)
                }
                .accessibilityLabel(strings.text("edit_profile_close"))
                Spacer()
            }
        }
        .frame(height: 56)
        .padding(.horizontal, 8)
    }

    private func cropArea(state: CropPhotoUiState, loaded: ImageResultLoaded) -> some View {
        GeometryReader { proxy in
            let size = proxy.size
            let diameter = Self.circleDiameter(in: size)
            let baseScale = CGFloat(NativeCropPhoto.shared.getCoverScale(image: loaded.image, circleDiameter: Float(diameter)))
            let orientation = state.orientation
            ZStack {
                if let photo = model.photo {
                    Image(platformImage: photo)
                        .resizable()
                        .frame(
                            width: CGFloat(loaded.image.width) * baseScale,
                            height: CGFloat(loaded.image.height) * baseScale
                        )
                        // The order of the shared screen's graphics layer: scale and flip, rotate, then pan.
                        .scaleEffect(
                            x: CGFloat(state.zoom * orientation.horizontalScale),
                            y: CGFloat(state.zoom * orientation.verticalScale)
                        )
                        .rotationEffect(.degrees(Double(orientation.rotationDegrees)))
                        .offset(x: CGFloat(state.offsetX), y: CGFloat(state.offsetY))
                }
                CropCircleOverlay(diameter: diameter)
            }
            .frame(width: size.width, height: size.height)
            .clipped()
            .contentShape(Rectangle())
            .gesture(dragGesture.simultaneously(with: magnifyGesture))
            .onAppear { reportViewport(size) }
            .onChange(of: size) { _, newSize in reportViewport(newSize) }
        }
        .accessibilityHidden(true)
    }

    /// Reports each step's change, as the shared screen's transform gestures do, so the ViewModel clamps every step.
    private var dragGesture: some Gesture {
        DragGesture(minimumDistance: 0)
            .updating($lastTranslation) { gesture, last, _ in
                let panX = gesture.translation.width - last.width
                let panY = gesture.translation.height - last.height
                last = gesture.translation
                model.send(CropPhotoUiEventOnTransform(panX: Float(panX), panY: Float(panY), zoomChange: 1))
            }
    }

    private var magnifyGesture: some Gesture {
        MagnifyGesture()
            .updating($lastMagnification) { value, last, _ in
                let change = value.magnification / last
                last = value.magnification
                model.send(CropPhotoUiEventOnTransform(panX: 0, panY: 0, zoomChange: Float(change)))
            }
    }

    private func zoomControl(state: CropPhotoUiState, strings: AccountText) -> some View {
        let minZoom = NativeCropPhoto.shared.getMinZoom(state: state)
        let maxZoom = NativeCropPhoto.shared.getMaxZoom(state: state)
        let zoom = Binding<Float>(
            get: { state.zoom },
            set: { model.send(CropPhotoUiEventOnZoomChanged(zoom: $0)) }
        )
        return VStack(spacing: 6) {
            HStack(spacing: 14) {
                Image(systemName: "photo")
                    .font(.system(size: 14))
                Slider(value: zoom, in: minZoom...maxZoom)
                    .tint(.white)
                    .accessibilityLabel(strings.text("edit_profile_crop_zoom"))
                Image(systemName: "photo")
                    .font(.system(size: 20))
            }
            .foregroundStyle(.white.opacity(0.7))
            Text(strings.text("edit_profile_crop_hint"))
                .font(.caption)
                .foregroundStyle(.white.opacity(0.55))
        }
        .padding(.horizontal, 24)
        .padding(.top, 18)
    }

    private func orientationRow(strings: AccountText) -> some View {
        HStack(spacing: 10) {
            orientationChip(
                strings.text("edit_profile_crop_flip_horizontal"),
                systemImage: "arrow.left.and.right.righttriangle.left.righttriangle.right"
            ) {
                model.send(CropPhotoUiEventOnFlipHorizontalClick.shared)
            }
            orientationChip(
                strings.text("edit_profile_crop_flip_vertical"),
                systemImage: "arrow.up.and.down.righttriangle.up.righttriangle.down"
            ) {
                model.send(CropPhotoUiEventOnFlipVerticalClick.shared)
            }
            orientationChip(strings.text("edit_profile_crop_rotate"), systemImage: "rotate.right") {
                model.send(CropPhotoUiEventOnRotateClick.shared)
            }
        }
        .padding(.horizontal, 24)
        .padding(.top, 14)
        .padding(.bottom, 12)
    }

    private func orientationChip(_ title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(title, systemImage: systemImage)
                .font(.footnote)
                .foregroundStyle(.white)
                .padding(.horizontal, 14)
                .frame(height: 38)
                .background(.white.opacity(0.12), in: Capsule())
        }
        .buttonStyle(.plain)
    }

    private func actionRow(strings: AccountText) -> some View {
        HStack(spacing: 12) {
            Button {
                model.send(CropPhotoUiEventOnCancelClick.shared)
            } label: {
                Text(strings.text("edit_profile_cancel"))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)
            .tint(.white)
            Button {
                model.send(CropPhotoUiEventOnConfirmClick.shared)
            } label: {
                Text(strings.text("edit_profile_crop_confirm"))
                    .fontWeight(.semibold)
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
        }
        .controlSize(.large)
        .padding(.horizontal, 20)
        .padding(.top, 8)
        .padding(.bottom, 24)
    }

    private func reportViewport(_ size: CGSize) {
        guard size.width > 0, size.height > 0 else { return }
        model.send(
            CropPhotoUiEventOnViewportMeasured(
                areaWidth: Float(size.width),
                areaHeight: Float(size.height),
                circleDiameter: Float(Self.circleDiameter(in: size))
            )
        )
    }

    /// The shared screen's circle: 90% of the width, capped by the area's height and 360 points.
    private static func circleDiameter(in size: CGSize) -> CGFloat {
        min(size.width * circleWidthRatio, size.height, maxCircleDiameter)
    }
}

/// Dims the photo outside the avatar's circle and outlines the circle.
private struct CropCircleOverlay: View {
    let diameter: CGFloat

    var body: some View {
        ZStack {
            Rectangle()
                .fill(Color(red: 0x0B / 255, green: 0x0B / 255, blue: 0x0F / 255).opacity(0.72))
            Circle()
                .frame(width: diameter, height: diameter)
                .blendMode(.destinationOut)
        }
        .compositingGroup()
        .overlay {
            Circle()
                .stroke(Color.white.opacity(0.9), lineWidth: 2)
                .frame(width: diameter, height: diameter)
        }
        .allowsHitTesting(false)
    }
}

/// Hosts the SwiftUI crop screen in place of the shared entry; Compose disposes it when the entry leaves the back
/// stack.
final class SwiftUICropPhotoScreen: NativeScreen {
    let viewController: PlatformViewController
    private let model: CropPhotoScreenModel

    init(route: CropPhotoNavRoute) {
        let model = CropPhotoScreenModel(route: route)
        self.model = model
        viewController = PlatformHostingController(rootView: CropPhotoView(model: model))
    }

    func dispose() {
        model.clear()
    }
}
