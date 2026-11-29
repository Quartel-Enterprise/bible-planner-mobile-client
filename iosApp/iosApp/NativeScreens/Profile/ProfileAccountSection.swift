import Shared
import SwiftUI
import UIKit

/// The account at the top of the profile: who is signed in, or the way to sign in.
struct ProfileAccountSection: View {
    let account: AccountStatusModel
    let strings: ProfileText
    let onEvent: (ProfileUiEvent) -> Void

    var body: some View {
        Section {
            switch account {
            case let loggedIn as AccountStatusModelLoggedIn:
                loggedInRow(profile: loggedIn.profile)
            case is AccountStatusModelLoading:
                statusRow(symbol: "person.crop.circle.fill", tint: .secondary)
                    .redacted(reason: .placeholder)
            case is AccountStatusModelError:
                statusRow(symbol: "exclamationmark.circle.fill", tint: .red)
            default:
                statusRow(symbol: "person.crop.circle.fill", tint: .secondary)
                Button {
                    onEvent(ProfileUiEventOnLoginClick.shared)
                } label: {
                    Text(strings.text("sign_in"))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets())
            }
        }
    }

    /// The avatar, the account and the edit button are each their own tap target, so the row isn't one button.
    private func loggedInRow(profile: UserProfile) -> some View {
        HStack(spacing: 12) {
            Button {
                onEvent(ProfileUiEventOnAvatarClick.shared)
            } label: {
                ProfileAvatar(profile: profile)
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(strings.text("photo"))
            Button {
                onEvent(ProfileUiEventOnAccountCardClick.shared)
            } label: {
                HStack {
                    accountText
                    Spacer(minLength: 8)
                    ProfileChevron()
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .foregroundStyle(.primary)
            Button {
                onEvent(ProfileUiEventOnEditProfileClick.shared)
            } label: {
                Image(systemName: "pencil.circle.fill")
                    .font(.title2)
                    .symbolRenderingMode(.hierarchical)
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(strings.text("edit_profile"))
        }
        .padding(.vertical, 4)
    }

    private func statusRow(symbol: String, tint: Color) -> some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .font(.system(size: 44))
                .foregroundStyle(tint)
                .accessibilityHidden(true)
            accountText
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }

    private var accountText: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(strings.accountTitle(account))
                .font(.headline)
                .lineLimit(1)
            Text(strings.accountSubtitle(account))
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .lineLimit(1)
        }
    }
}

/// The account's photo at the size of a row's avatar.
private struct ProfileAvatar: View {
    let profile: UserProfile
    @ScaledMetric(relativeTo: .headline) private var size: CGFloat = 48

    var body: some View {
        ProfileAvatarPhoto(profile: profile, initialsFont: .headline)
            .frame(width: size, height: size)
            .clipShape(Circle())
    }
}

/// The account's photo: one picked and not uploaded yet, the remote one, or the name's initials. Fills the frame its
/// parent gives it; the parent clips it to its shape.
struct ProfileAvatarPhoto: View {
    let profile: UserProfile?
    let initialsFont: Font
    /// Decodes a picked photo once per photo, not on every body run: a new profile state keeps the same bytes.
    @State private var photoDecoder = EncodedPhotoDecoder()

    var body: some View {
        if let image = photoDecoder.image(for: pendingPhotoBytes, onFailure: {}) {
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
        } else if let profile,
                  let url = NativeAvatar.shared.getPhotoUrl(avatar: profile.avatar).flatMap(URL.init(string:)) {
            AsyncImage(url: url) { phase in
                if let image = phase.image {
                    image
                        .resizable()
                        .scaledToFill()
                } else {
                    initials
                }
            }
        } else {
            initials
        }
    }

    /// The photo picked and not uploaded yet, as encoded bytes.
    private var pendingPhotoBytes: KotlinByteArray? {
        (profile?.avatar as? AvatarSourcePending)?.bytes
    }

    private var initials: some View {
        let letters = (profile?.displayName ?? "")
            .split(separator: " ")
            .prefix(2)
            .compactMap(\.first)
        return ZStack {
            Circle().fill(Color.accentColor.gradient)
            if letters.isEmpty {
                Image(systemName: "person.fill")
                    .font(initialsFont)
                    .foregroundStyle(.white)
            } else {
                Text(String(letters).uppercased())
                    .font(initialsFont)
                    .foregroundStyle(.white)
            }
        }
    }
}
