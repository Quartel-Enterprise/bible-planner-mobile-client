import AuthenticationServices
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// The sizes the Sign in with Apple button and the Google button share, so they read as one group.
private enum SignInButtonMetrics {
    #if os(iOS)
    static let height: CGFloat = 50
    static let googleLogoSize: CGFloat = 18
    static let spinnerSize = ControlSize.regular
    #else
    // AppKit draws Apple's button at its own height whatever frame it gets, so the Google button takes that height:
    // measured from the button itself, once, rather than a number that a system update could leave behind.
    static let height: CGFloat = ASAuthorizationAppleIDButton(
        authorizationButtonType: .continue,
        authorizationButtonStyle: .black
    ).fittingSize.height
    static let googleLogoSize: CGFloat = 14
    // The regular spinner is taller than the button on the Mac, so the Google button would grow while it loads.
    static let spinnerSize = ControlSize.small
    #endif
    static var titleFont: Font {
        #if os(iOS)
        .body.weight(.semibold)
        #else
        .callout.weight(.medium)
        #endif
    }

    /// Half the height: both buttons are capsules, like the app's other main buttons.
    static let cornerRadius: CGFloat = height / 2
}

/// The login sheet: a button per sign-in provider, the error of the last try, the terms and a way out.
struct LoginView: View {
    let model: LoginScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = LoginText(localization: localization)
        ScrollView {
            VStack(spacing: 14) {
                Text(strings.text("log_in"))
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                    .padding(.bottom, 2)
                if let state = model.state {
                    ForEach(state.enabledProviders, id: \.self) { provider in
                        providerButton(provider, isLoading: state.loadingProvider == provider, strings: strings)
                    }
                    if let error = state.error.flatMap({ LoginErrorKind($0) }) {
                        Text(strings.errorMessage(error))
                            .font(.callout)
                            .foregroundStyle(.red)
                            .multilineTextAlignment(.center)
                    }
                } else {
                    ProgressView()
                }
                Text(strings.termsAgreement)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .padding(.top, 4)
                Button {
                    model.close(with: LoginUiEventNotNowClick.shared)
                } label: {
                    Text(strings.text("not_now"))
                        .fontWeight(.semibold)
                }
                .buttonStyle(.borderless)
                .controlSize(.large)
                .disabled(model.isClosing)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 20)
        }
        .alert(
            strings.text("google_unavailable_title"),
            // Each button sends its own event, which hides the dialog in the shared state.
            isPresented: Binding(
                get: { model.state?.showGoogleSignInUnavailableDialog ?? false },
                set: { _ in }
            )
        ) {
            Button(strings.text("google_unavailable_dismiss"), role: .cancel) {
                model.send(LoginUiEventDismissAddGoogleAccountDialog.shared)
            }
            Button(strings.text("google_unavailable_confirm")) {
                model.send(LoginUiEventAddGoogleAccountConfirmClick.shared)
            }
        } message: {
            Text(strings.text("google_unavailable_message"))
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }

    @ViewBuilder
    private func providerButton(_ provider: LoginProvider, isLoading: Bool, strings: LoginText) -> some View {
        switch LoginProviderKind(provider) {
        case .apple:
            AppleSignInButton(action: { model.start(provider) })
                .frame(height: SignInButtonMetrics.height)
                .allowsHitTesting(!isLoading)
                .opacity(isLoading ? 0.7 : 1)
                .overlay {
                    if isLoading {
                        ProgressView()
                            .controlSize(SignInButtonMetrics.spinnerSize)
                    }
                }
        case .google:
            GoogleSignInButton(
                title: strings.text("continue_with_google"),
                isLoading: isLoading,
                action: { model.start(provider) }
            )
        case nil:
            EmptyView()
        }
    }
}

/// Apple's own Sign in with Apple button; a tap starts the shared sign-in flow, which runs the Apple request itself.
private struct AppleSignInButton: View {
    let action: () -> Void
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        // The button's style is fixed when it's created, so a new appearance builds a new one.
        AppleIDButtonRepresentable(style: colorScheme == .dark ? .white : .black, action: action)
            .id(colorScheme)
            // As wide as the Google button: AppKit would size it to its own width.
            .frame(maxWidth: .infinity)
    }
}

#if os(iOS)
private struct AppleIDButtonRepresentable: UIViewRepresentable {
    let style: ASAuthorizationAppleIDButton.Style
    let action: () -> Void

    func makeCoordinator() -> AppleIDButtonCoordinator {
        AppleIDButtonCoordinator(action: action)
    }

    func makeUIView(context: Context) -> ASAuthorizationAppleIDButton {
        let button = makeAppleIDButton(style: style)
        button.addTarget(context.coordinator, action: #selector(AppleIDButtonCoordinator.didTap), for: .touchUpInside)
        return button
    }

    func updateUIView(_ uiView: ASAuthorizationAppleIDButton, context: Context) {
        context.coordinator.action = action
    }
}
#else
private struct AppleIDButtonRepresentable: NSViewRepresentable {
    let style: ASAuthorizationAppleIDButton.Style
    let action: () -> Void

    func makeCoordinator() -> AppleIDButtonCoordinator {
        AppleIDButtonCoordinator(action: action)
    }

    func makeNSView(context: Context) -> ASAuthorizationAppleIDButton {
        let button = makeAppleIDButton(style: style)
        button.target = context.coordinator
        button.action = #selector(AppleIDButtonCoordinator.didTap)
        return button
    }

    func updateNSView(_ nsView: ASAuthorizationAppleIDButton, context: Context) {
        context.coordinator.action = action
    }

    /// As wide as it is offered, like the Google button under it, at AppKit's own height for it.
    func sizeThatFits(_ proposal: ProposedViewSize, nsView: ASAuthorizationAppleIDButton, context: Context) -> CGSize? {
        let fitting = nsView.fittingSize
        return CGSize(width: proposal.width ?? fitting.width, height: fitting.height)
    }
}
#endif

/// Apple's button, as both platforms draw it.
private func makeAppleIDButton(style: ASAuthorizationAppleIDButton.Style) -> ASAuthorizationAppleIDButton {
    let button = ASAuthorizationAppleIDButton(authorizationButtonType: .continue, authorizationButtonStyle: style)
    button.cornerRadius = SignInButtonMetrics.cornerRadius
    return button
}

/// Hands the Apple button's tap to SwiftUI.
private final class AppleIDButtonCoordinator: NSObject {
    var action: () -> Void

    init(action: @escaping () -> Void) {
        self.action = action
    }

    @objc func didTap() {
        action()
    }
}

/// A Google button sized and shaped like Apple's, with Google's logo.
private struct GoogleSignInButton: View {
    let title: String
    let isLoading: Bool
    let action: () -> Void

    var body: some View {
        // A capsule at any height: a large text size makes the button taller than Apple's.
        let shape = Capsule()
        Button(action: action) {
            HStack(spacing: 8) {
                if isLoading {
                    ProgressView()
                        .controlSize(SignInButtonMetrics.spinnerSize)
                } else {
                    Image("GoogleLogo")
                        .resizable()
                        .frame(width: SignInButtonMetrics.googleLogoSize, height: SignInButtonMetrics.googleLogoSize)
                        .accessibilityHidden(true)
                }
                Text(title)
                    .font(SignInButtonMetrics.titleFont)
            }
            .frame(maxWidth: .infinity, minHeight: SignInButtonMetrics.height)
            .foregroundStyle(.primary)
            .background(Color(uiColor: .systemBackground), in: shape)
            .overlay(shape.strokeBorder(Color(uiColor: .separator)))
            .contentShape(shape)
        }
        .buttonStyle(.plain)
        .disabled(isLoading)
        .opacity(isLoading ? 0.7 : 1)
    }
}
