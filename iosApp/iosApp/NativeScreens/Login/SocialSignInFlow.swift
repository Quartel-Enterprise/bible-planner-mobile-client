import AuthenticationServices
import CryptoKit
import Foundation
import GoogleSignIn
import Shared
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Gets an ID token from Sign in with Apple or Google Sign-In, then has supabase sign in with it through Kotlin.
enum SocialSignInFlow {
    /// Runs on the main actor, which the system sign-in sheets and Kotlin suspend functions called from Swift require.
    @MainActor
    static func signIn(with provider: LoginProvider) async -> SocialSignInResult {
        let idTokenSignIn = NativeSocialSignIn.shared.create()
        do {
            let result: SocialSignInResult?
            switch LoginProviderKind(provider) {
            case .apple:
                let token = try await AppleSignInRequest().perform()
                result = try await idTokenSignIn.signInWithApple(
                    idToken: token.idToken,
                    rawNonce: token.rawNonce,
                    fullName: token.fullName
                )
            case .google:
                let token = try await googleToken()
                result = try await idTokenSignIn.signInWithGoogle(
                    idToken: token.idToken,
                    accessToken: token.accessToken,
                    rawNonce: token.rawNonce
                )
            case nil:
                result = nil
            }
            return result ?? SocialSignInResultError(exception: nil)
        } catch let error as ASAuthorizationError where error.code == .canceled {
            return SocialSignInResultClosedByUser.shared
        } catch let error as URLError where error.code == .cancelled {
            return SocialSignInResultClosedByUser.shared
        } catch let error as GIDSignInError where error.code == .canceled {
            return SocialSignInResultClosedByUser.shared
        } catch is URLError {
            return SocialSignInResultNetworkError.shared
        } catch {
            return SocialSignInResultError(exception: KotlinThrowable(message: error.localizedDescription))
        }
    }

    /// Google Sign-In reads the app's client ID from `GIDClientID` in Info.plist. Without a nonce of ours, Google
    /// Sign-In puts one of its own in the token, which supabase can't check, so it gets the hash of ours, as Apple does.
    @MainActor
    private static func googleToken() async throws -> (idToken: String, accessToken: String, rawNonce: String) {
        guard let presenter = signInPresenter() else { throw SocialSignInError.noPresenter }
        let rawNonce = SignInNonce.random()
        let result = try await GIDSignIn.sharedInstance.signIn(
            withPresenting: presenter,
            hint: nil,
            additionalScopes: nil,
            nonce: SignInNonce.hash(rawNonce)
        )
        guard let idToken = result.user.idToken?.tokenString else { throw SocialSignInError.missingToken }
        return (idToken, result.user.accessToken.tokenString, rawNonce)
    }
}

#if os(iOS)
/// What Google Sign-In presents from: the screen on top.
@MainActor
private func signInPresenter() -> UIViewController? {
    topViewController()
}

/// The window Sign in with Apple shows over.
@MainActor
private func signInAnchor() -> ASPresentationAnchor? {
    topViewController()?.view.window
}
#else
/// What Google Sign-In presents from on the Mac: the login sheet's window, the key one while it shows, or a visible
/// one while the app is in the background, so a sign-in never waits on a window nobody sees.
@MainActor
private func signInPresenter() -> NSWindow? {
    let application = NSApplication.shared
    return application.keyWindow ?? application.mainWindow ?? application.windows.first { $0.isVisible }
}

/// The window Sign in with Apple shows over.
@MainActor
private func signInAnchor() -> ASPresentationAnchor? {
    signInPresenter()
}
#endif

/// The token carries the SHA-256 hash of the nonce, and supabase hashes the raw one to compare them.
private enum SignInNonce {
    static func random(length: Int = 32) -> String {
        let characters = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz-._")
        var generator = SystemRandomNumberGenerator()
        return String((0..<length).map { _ in characters[Int.random(in: 0..<characters.count, using: &generator)] })
    }

    static func hash(_ rawNonce: String) -> String {
        SHA256.hash(data: Data(rawNonce.utf8)).map { String(format: "%02x", $0) }.joined()
    }
}

private enum SocialSignInError: LocalizedError {
    case noPresenter
    case missingToken

    var errorDescription: String? {
        switch self {
        case .noPresenter: "No screen to present the sign-in from"
        case .missingToken: "The sign-in returned no ID token"
        }
    }
}

/// One Sign in with Apple request: Apple signs a hash of the nonce into the token, and supabase checks the raw one.
private final class AppleSignInRequest: NSObject, ASAuthorizationControllerDelegate,
    ASAuthorizationControllerPresentationContextProviding {
    private let rawNonce = SignInNonce.random()
    private var continuation: CheckedContinuation<ASAuthorizationAppleIDCredential, Error>?
    /// Kept until the request ends: the controller only holds its delegate weakly, and nothing else holds it.
    private var controller: ASAuthorizationController?

    @MainActor
    func perform() async throws -> (idToken: String, rawNonce: String, fullName: String?) {
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.fullName, .email]
        request.nonce = SignInNonce.hash(rawNonce)
        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = self
        self.controller = controller
        defer { self.controller = nil }
        let credential = try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
            controller.performRequests()
        }
        guard let tokenData = credential.identityToken,
              let idToken = String(data: tokenData, encoding: .utf8) else { throw SocialSignInError.missingToken }
        // Apple shares the name only the first time the user signs in to the app, and never in the token.
        let fullName = credential.fullName
            .map { PersonNameComponentsFormatter().string(from: $0) }
            .flatMap { $0.isEmpty ? nil : $0 }
        return (idToken, rawNonce, fullName)
    }

    func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization authorization: ASAuthorization
    ) {
        guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential else {
            resume(with: .failure(SocialSignInError.missingToken))
            return
        }
        resume(with: .success(credential))
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        resume(with: .failure(error))
    }

    /// The system asks on the main thread, so the main actor's window lookup is safe to call here.
    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        MainActor.assumeIsolated {
            signInAnchor() ?? ASPresentationAnchor()
        }
    }

    private func resume(with result: Result<ASAuthorizationAppleIDCredential, Error>) {
        continuation?.resume(with: result)
        continuation = nil
    }
}
