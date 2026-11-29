import Observation
import Shared
import SwiftUI
import UIKit

/// The PIX QR code image, read and decoded once for the sheet: drawn by the view and shared as it is.
@Observable
final class PixQrImage {
    private(set) var image: UIImage?
    @ObservationIgnored private var loading: Task<Void, Never>?

    /// Runs on the main actor, which Kotlin suspend functions called from Swift require.
    @MainActor
    func load() async {
        if image != nil { return }
        if let loading {
            await loading.value
            return
        }
        let task = Task { @MainActor in
            if let data = try? await NativePixQrImage.shared.load() {
                self.image = UIImage(data: data)
            }
        }
        loading = task
        await task.value
        loading = nil
    }

    /// Shares the image the sheet shows; reads it through the shared share only if it never loaded.
    @MainActor
    func share(message: String) async {
        await load()
        if let image {
            ShareUtils_iosKt.shareContent(message: message, image: image)
        } else {
            try? await PixQrCode.shared.share(message: message)
        }
    }
}

/// The PIX QR code to scan with a banking app, dark on white in either appearance so the apps read it best.
struct PixQrView: View {
    private let codeSize: CGFloat = 232

    let qrImage: PixQrImage
    let onEvent: (any PixQrUiEvent) -> Void
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = DonationText(localization: localization)
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    qrCode(strings)
                    Text(strings.text("pix_qr_instruction"))
                        .font(.callout)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.center)
                }
                .padding(24)
                .frame(maxWidth: .infinity)
            }
            .navigationTitle(strings.text("pix_qr_title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.text("close")) {
                        onEvent(PixQrUiEventDismiss.shared)
                    }
                }
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        onEvent(PixQrUiEventShare.shared)
                    } label: {
                        Image(systemName: "square.and.arrow.up")
                    }
                    .accessibilityLabel(strings.text("share"))
                }
            }
        }
        .environment(\.locale, localization.locale)
        .task {
            await qrImage.load()
        }
    }

    private func qrCode(_ strings: DonationText) -> some View {
        Group {
            if let image = qrImage.image {
                // The code is a small bitmap; scaling it without smoothing keeps its modules sharp.
                Image(uiImage: image)
                    .interpolation(.none)
                    .resizable()
                    .scaledToFit()
            } else {
                ProgressView()
            }
        }
        .frame(width: codeSize, height: codeSize)
        .padding(16)
        .background(Color.white, in: RoundedRectangle(cornerRadius: 16))
        .accessibilityElement()
        .accessibilityLabel(strings.text("pix_qr_description"))
        .accessibilityAddTraits(.isImage)
    }
}
