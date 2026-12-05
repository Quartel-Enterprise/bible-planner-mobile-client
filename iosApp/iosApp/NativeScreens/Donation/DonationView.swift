import Shared
import SwiftUI

/// The ways to support the project: crypto addresses and the PIX key to copy, the PIX QR code, and GitHub Sponsors.
struct DonationView: View {
    let model: NativeScreenModel<DonationViewModel, DonationUiState, any DonationUiEvent>
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = DonationText(localization: localization)
        Group {
            if let state = model.state {
                DonationList(state: state, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .environment(\.locale, localization.locale)
    }
}

private struct DonationList: View {
    let state: DonationUiState
    let strings: DonationText
    let onEvent: (any DonationUiEvent) -> Void

    var body: some View {
        List {
            Section {
                SheetIconHeader(
                    systemImage: "heart",
                    title: strings.text("donation_title"),
                    message: strings.text("donation_description")
                )
                .padding(.top, 16)
                .listRowBackground(Color.clear)
            }
            ForEach(state.sections, id: \.self) { section in
                if let kind = DonationSectionKind(section) {
                    sectionView(kind)
                }
            }
            Section {
                Button {
                    onEvent(DonationUiEventDismiss.shared)
                } label: {
                    WideButtonLabel(title: strings.text("maybe_later"))
                }
                .buttonStyle(.borderless)
                .listRowBackground(Color.clear)
            }
        }
        .groupedList()
        .animation(.default, value: state)
    }

    @ViewBuilder
    private func sectionView(_ kind: DonationSectionKind) -> some View {
        switch kind {
        case .bitcoin:
            expandableSection(
                kind,
                title: strings.text("bitcoin"),
                description: strings.text("bitcoin_description"),
                isExpanded: state.isBitcoinExpanded,
                toggle: DonationUiEventToggleBitcoin.shared
            ) {
                copyRow(.btcOnchain)
                copyRow(.btcLightning)
            }
        case .usdt:
            expandableSection(
                kind,
                title: strings.text("usdt"),
                description: strings.text("usdt_description"),
                isExpanded: state.isUsdtExpanded,
                toggle: DonationUiEventToggleUsdt.shared
            ) {
                copyRow(.usdtErc20)
                copyRow(.usdtTrc20)
            }
        case .pix:
            expandableSection(
                kind,
                title: strings.text("pix"),
                description: strings.text("pix_description"),
                isExpanded: state.isPixExpanded,
                toggle: DonationUiEventTogglePix.shared
            ) {
                copyRow(.pix)
                Button {
                    onEvent(DonationUiEventOpenPixQr.shared)
                } label: {
                    Label(strings.text("pix_qr_code"), systemImage: "qrcode")
                }
            }
        case .github:
            Section {
                Button {
                    onEvent(DonationUiEventOpenGitHubSponsors.shared)
                } label: {
                    HStack {
                        DonationMethodHeader(
                            kind: kind,
                            title: strings.text("gh_sponsors"),
                            description: strings.text("gh_sponsors_description")
                        )
                        Spacer()
                        Image(systemName: "arrow.up.right.square")
                            .foregroundStyle(.secondary)
                    }
                }
                .buttonStyle(.plain)
            }
        }
    }

    private func expandableSection<Rows: View>(
        _ kind: DonationSectionKind,
        title: String,
        description: String,
        isExpanded: Bool,
        toggle: any DonationUiEvent,
        @ViewBuilder rows: () -> Rows
    ) -> some View {
        Section {
            Button {
                onEvent(toggle)
            } label: {
                HStack {
                    DonationMethodHeader(kind: kind, title: title, description: description)
                    Spacer()
                    Image(systemName: "chevron.down")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.secondary)
                        .rotationEffect(.degrees(isExpanded ? 180 : 0))
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if isExpanded {
                rows()
            }
        }
    }

    @ViewBuilder
    private func copyRow(_ kind: DonationTypeKind) -> some View {
        if let type = kind.type {
            let isCopied = state.copiedType == type
            Button {
                onEvent(DonationUiEventCopy(type: type))
            } label: {
                HStack(spacing: 12) {
                    if let systemImage = kind.systemImage {
                        Image(systemName: systemImage)
                            .foregroundStyle(.secondary)
                            .frame(width: 24)
                            .accessibilityHidden(true)
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text(strings.title(kind))
                        if isCopied {
                            Text(strings.text("address_copied"))
                                .font(.footnote.weight(.semibold))
                                .foregroundStyle(.tint)
                        } else {
                            Text(type.address)
                                .font(.footnote.monospaced())
                                .foregroundStyle(.secondary)
                                .lineLimit(1)
                                .truncationMode(.middle)
                        }
                    }
                    Spacer(minLength: 8)
                    Image(systemName: isCopied ? "checkmark.circle" : "doc.on.doc")
                        .foregroundStyle(isCopied ? Color.accentColor : Color.secondary)
                        .accessibilityHidden(true)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityHint(strings.text("copy_hint"))
        }
    }
}

private struct DonationMethodHeader: View {
    private let symbolWidth: CGFloat = 28

    let kind: DonationSectionKind
    let title: String
    let description: String

    var body: some View {
        HStack(spacing: 12) {
            // In the tint, not each service's brand color: the app has one accent.
            Image(systemName: kind.systemImage)
                .font(.title3)
                .foregroundStyle(Color.accentColor)
                .frame(width: symbolWidth)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.body)
                Text(description)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
    }
}
