import Shared
import SwiftUI
import UIKit

/// The profile photo enlarged over the blurred screens below, with shortcuts to the account provider's photo, the
/// camera, the photo library and removing it. A tap outside the photo or the close button closes it.
struct ExpandedPhotoView: View {
    private static let compactAvatarSize: CGFloat = 200
    private static let expandedAvatarSize: CGFloat = 260
    private static let expandedBreakpoint: CGFloat = 600
    private static let closeButtonSize: CGFloat = 44
    private static let backdrop = Color(red: 0x08 / 255, green: 0x08 / 255, blue: 0x0E / 255).opacity(0.28)
    private static let neutralShortcut = Color.white.opacity(0.16)
    private static let destructiveShortcut = Color(red: 1, green: 0x78 / 255, blue: 0x78 / 255).opacity(0.22)
    private static let destructiveContent = Color(red: 1, green: 0x9A / 255, blue: 0x9A / 255)

    @Bindable var model: EditPhotoSourceScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        GeometryReader { proxy in
            let avatarSize = proxy.size.width >= Self.expandedBreakpoint ? Self.expandedAvatarSize : Self.compactAvatarSize
            ZStack(alignment: .topTrailing) {
                Rectangle()
                    .fill(.ultraThinMaterial)
                    .overlay(Self.backdrop)
                    .ignoresSafeArea()
                    .onTapGesture(perform: model.close)
                    .accessibilityHidden(true)
                VStack(spacing: 28) {
                    ProfileAvatarPhoto(profile: model.profile, initialsFont: .system(size: avatarSize / 3, weight: .semibold))
                        .frame(width: avatarSize, height: avatarSize)
                        .clipShape(Circle())
                        .shadow(color: .black.opacity(0.35), radius: 20, y: 8)
                        .accessibilityHidden(true)
                    shortcuts(strings: strings)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                Button(action: model.close) {
                    Image(systemName: "xmark")
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(.white)
                        .frame(width: Self.closeButtonSize, height: Self.closeButtonSize)
                        .background(Color.black.opacity(0.32), in: Circle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.text("edit_profile_close"))
                .padding(14)
            }
        }
        .sheet(isPresented: $model.isPhotoPickerShown, onDismiss: model.pickerDidDismiss) {
            PhotoLibraryPicker(onFinish: model.receiveLibraryPhoto)
                .ignoresSafeArea()
        }
        .fullScreenCover(isPresented: $model.isCameraShown, onDismiss: model.pickerDidDismiss) {
            CameraPicker(onFinish: model.receiveCameraPhoto)
                .ignoresSafeArea()
        }
        .alert(model.message.map(strings.editProfileMessage) ?? "", isPresented: $model.isMessageShown) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }

    private func shortcuts(strings: AccountText) -> some View {
        HStack(alignment: .top, spacing: 22) {
            if let profile = model.profile, profile.hasProviderPhoto, !profile.isUsingProviderPhoto {
                PhotoShortcutButton(
                    label: strings.text("edit_profile_photo_short_provider"),
                    background: .white,
                    labelColor: .white
                ) {
                    model.send(ProfilePhotoUiEventOnUseProviderPhotoClick.shared)
                } icon: {
                    Image("GoogleLogo")
                        .resizable()
                        .scaledToFit()
                }
            }
            if model.isCameraOffered {
                PhotoShortcutButton(
                    label: strings.text("edit_profile_photo_short_camera"),
                    background: Self.neutralShortcut,
                    labelColor: .white
                ) {
                    model.send(ProfilePhotoUiEventOnTakePhotoClick.shared)
                } icon: {
                    Image(systemName: "camera.fill").foregroundStyle(.white)
                }
            }
            PhotoShortcutButton(
                label: strings.text("edit_profile_photo_short_gallery"),
                background: Self.neutralShortcut,
                labelColor: .white
            ) {
                model.send(ProfilePhotoUiEventOnPickFromGalleryClick.shared)
            } icon: {
                Image(systemName: "photo.on.rectangle").foregroundStyle(.white)
            }
            if model.profile?.hasVisiblePhoto == true {
                PhotoShortcutButton(
                    label: strings.text("edit_profile_photo_short_remove"),
                    background: Self.destructiveShortcut,
                    labelColor: Self.destructiveContent
                ) {
                    model.send(ProfilePhotoUiEventOnRemovePhotoClick.shared)
                } icon: {
                    Image(systemName: "trash.fill").foregroundStyle(Self.destructiveContent)
                }
            }
        }
    }
}

/// A round shortcut over its name.
private struct PhotoShortcutButton<Icon: View>: View {
    private let circleSize: CGFloat = 58
    private let iconSize: CGFloat = 26
    private let labelWidth: CGFloat = 76

    let label: String
    let background: Color
    let labelColor: Color
    let action: () -> Void
    @ViewBuilder let icon: Icon

    var body: some View {
        Button(action: action) {
            VStack(spacing: 8) {
                icon
                    .font(.system(size: 22))
                    .frame(width: iconSize, height: iconSize)
                    .frame(width: circleSize, height: circleSize)
                    .background(background, in: Circle())
                Text(label)
                    .font(.footnote.weight(.medium))
                    .foregroundStyle(labelColor)
                    .multilineTextAlignment(.center)
            }
            .frame(width: labelWidth)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
