import AuthenticationServices
import CryptoKit
import Foundation
import GoogleSignIn
import Shared
import UIKit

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
                result = try await idTokenSignIn.signInWithApple(idToken: token.idToken, rawNonce: token.rawNonce)
            case .google:
                let token = try await googleToken()
                result = try await idTokenSignIn.signInWithGoogle(
                    idToken: token.idToken,
                    accessToken: token.accessToken
                )
            case nil:
                result = nil
            }
            return result ?? SocialSignInResultError(exception: nil)
        } catch let error as ASAuthorizationError where error.code == .canceled {
            return SocialSignInResultClosedByUser.shared
        } catch let error as GIDSignInError where error.code == .canceled {
            return SocialSignInResultClosedByUser.shared
        } catch let error as URLError where error.code != .cancelled {
            return SocialSignInResultNetworkError.shared
        } catch {
            return SocialSignInResultError(exception: KotlinThrowable(message: error.localizedDescription))
        }
    }

    /// Google Sign-In reads the app's client ID from `GIDClientID` in Info.plist.
    @MainActor
    private static func googleToken() async throws -> (idToken: String, accessToken: String) {
        guard let presenter = topViewController() else { throw SocialSignInError.noPresenter }
        let result = try await GIDSignIn.sharedInstance.signIn(withPresenting: presenter)
        guard let idToken = result.user.idToken?.tokenString else { throw SocialSignInError.missingToken }
        return (idToken, result.user.accessToken.tokenString)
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
    private let rawNonce = AppleSignInRequest.randomNonce()
    private var continuation: CheckedContinuation<String, Error>?

    @MainActor
    func perform() async throws -> (idToken: String, rawNonce: String) {
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.fullName, .email]
        request.nonce = SHA256.hash(data: Data(rawNonce.utf8)).map { String(format: "%02x", $0) }.joined()
        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = self
        let idToken = try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
            controller.performRequests()
        }
        return (idToken, rawNonce)
    }

    func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization authorization: ASAuthorization
    ) {
        guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
              let tokenData = credential.identityToken,
              let idToken = String(data: tokenData, encoding: .utf8) else {
            resume(with: .failure(SocialSignInError.missingToken))
            return
        }
        resume(with: .success(idToken))
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        resume(with: .failure(error))
    }

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        topViewController()?.view.window ?? ASPresentationAnchor()
    }

    private func resume(with result: Result<String, Error>) {
        continuation?.resume(with: result)
        continuation = nil
    }

    private static func randomNonce(length: Int = 32) -> String {
        let characters = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz-._")
        var generator = SystemRandomNumberGenerator()
        return String((0..<length).map { _ in characters[Int.random(in: 0..<characters.count, using: &generator)] })
    }
}
