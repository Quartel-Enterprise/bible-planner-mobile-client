import Shared
import SwiftUI
import UIKit

/// The PIX QR code to scan with a banking app, dark on white in either appearance so the apps read it best.
struct PixQrView: View {
    private let codeSize: CGFloat = 232

    let onEvent: (any PixQrUiEvent) -> Void
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()
    @State private var image: UIImage?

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
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let data = try? await NativePixQrImage.shared.load() {
                image = UIImage(data: data)
            }
        }
    }

    private func qrCode(_ strings: DonationText) -> some View {
        Group {
            if let image {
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
