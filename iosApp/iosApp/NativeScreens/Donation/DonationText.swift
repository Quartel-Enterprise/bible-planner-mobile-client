import Shared
import SwiftUI

/*
 * Kotlin enums reach Swift as classes, so these Swift enums mirror them by `name` to get exhaustive switches.
 * A name Kotlin adds later is left out of the sheet until it gets its own text and symbol here.
 */

enum DonationSectionKind: String {
    case bitcoin = "BITCOIN"
    case usdt = "USDT"
    case pix = "PIX"
    case github = "GITHUB"

    init?(_ section: DonationSection) {
        self.init(rawValue: section.name)
    }
}

enum DonationTypeKind: String {
    case btcOnchain = "BTC_ONCHAIN"
    case btcLightning = "BTC_LIGHTNING"
    case usdtErc20 = "USDT_ERC20"
    case usdtTrc20 = "USDT_TRC20"
    case pix = "PIX"

    /// The Kotlin entry this mirrors, which the ViewModel's events and the addresses need.
    var type: DonationType? {
        DonationType.entries.first { $0.name == rawValue }
    }
}

/// Maps the donation sheet's state to text in the in-app language.
struct DonationText: Equatable, LocalizedStringTable {
    static let table = "Donation"

    let localization: NativeLocalization

    func title(_ type: DonationTypeKind) -> String {
        switch type {
        case .btcOnchain: text("onchain")
        case .btcLightning: text("lightning")
        case .usdtErc20: text("erc20")
        case .usdtTrc20: text("trc20")
        case .pix: text("pix_random_key")
        }
    }
}

/// The brand color and SF Symbol of each way to give.
extension DonationSectionKind {
    var color: Color {
        switch self {
        case .bitcoin: Color(red: 0xF7 / 255, green: 0x93 / 255, blue: 0x1A / 255)
        case .usdt: Color(red: 0x44 / 255, green: 0xA1 / 255, blue: 0x86 / 255)
        case .pix: Color(red: 0x32 / 255, green: 0xBC / 255, blue: 0xAD / 255)
        case .github: Color(red: 0xEA / 255, green: 0x4A / 255, blue: 0xAA / 255)
        }
    }

    var systemImage: String {
        switch self {
        case .bitcoin: "bitcoinsign.circle.fill"
        case .usdt: "dollarsign.circle.fill"
        case .pix: "brazilianrealsign.circle.fill"
        case .github: "heart.fill"
        }
    }
}

extension DonationTypeKind {
    var systemImage: String? {
        switch self {
        case .btcOnchain: "link"
        case .btcLightning: "bolt.fill"
        case .usdtErc20: "diamond"
        case .usdtTrc20: "triangle"
        case .pix: nil
        }
    }
}
