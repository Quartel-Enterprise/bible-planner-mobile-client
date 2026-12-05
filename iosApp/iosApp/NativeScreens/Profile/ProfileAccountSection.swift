import Shared
import SwiftUI

/// The account at the top of the profile: who is signed in, or the way to sign in.
struct ProfileAccountSection: View {
    let account: AccountStatusModel
    /// Marks the card while the account details are open beside the profile on a wide window.
    var isAccountDetailsOpen = false
    let strings: ProfileText
    let onEvent: (ProfileUiEvent) -> Void

    var body: some View {
        ProfileSection {
            switch account {
            case let loggedIn as AccountStatusModelLoggedIn:
                loggedInRow(profile: loggedIn.profile)
                    .profileCardRowInsets()
                    .listRowBackground(isAccountDetailsOpen ? ProfileRow.selectedBackground : nil)
            case is AccountStatusModelLoading:
                statusRow(symbol: "person", tint: .secondary)
                    .profileCardRowInsets()
                    .redacted(reason: .placeholder)
            case is AccountStatusModelError:
                // No Sign in here: the shared state also reports an error while the session is still signed in (its
                // profile failed to load), where the button would open the login over a live session.
                statusRow(symbol: "exclamationmark", tint: .red)
                    .profileCardRowInsets()
            default:
                statusRow(symbol: "person", tint: .secondary)
                    .profileCardRowInsets()
                // The signed-out profile's one filled control.
                signInButton
                    .buttonStyle(.borderedProminent)
                    .profileCardRowInsets()
            }
        }
    }

    private var signInButton: some View {
        Button {
            onEvent(ProfileUiEventOnLoginClick.shared)
        } label: {
            Text(strings.text("sign_in"))
                .fontWeight(.semibold)
                .frame(maxWidth: .infinity)
        }
        .buttonBorderShape(.capsule)
        .controlSize(.large)
        .listRowSeparator(.hidden)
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
                Image(systemName: "pencil")
                    .font(.body.weight(.semibold))
                    .foregroundStyle(Color.secondary)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(strings.text("edit_profile"))
        }
        .padding(.vertical, 4)
    }

    private func statusRow(symbol: String, tint: Color) -> some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .font(.title3.weight(.semibold))
                .foregroundStyle(tint)
                .frame(width: 52, height: 52)
                .background(.fill.tertiary, in: Circle())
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
    @ScaledMetric(relativeTo: .headline) private var size: CGFloat = 52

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
            Image(platformImage: image)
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
        // Neutral, like a contact without a photo: the accent is for what can be tapped.
        return ZStack {
            Circle().fill(.fill.tertiary)
            if letters.isEmpty {
                Image(systemName: "person.fill")
                    .font(initialsFont)
                    .foregroundStyle(.secondary)
            } else {
                Text(String(letters).uppercased())
                    .font(initialsFont.weight(.semibold))
                    .foregroundStyle(.primary)
            }
        }
    }
}
