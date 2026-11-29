/*
 * The shapes of the shared library's donation types that the sheet reads (JsDonationState and the rest of
 * DonationPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface DonationAddress {
  /** The DonationType key ("btc_onchain", "btc_lightning", "usdt_erc20", "usdt_trc20", "pix"). */
  readonly type: string
  readonly address: string
}

export interface DonationState {
  readonly isBitcoinExpanded: boolean
  readonly isUsdtExpanded: boolean
  readonly isPixExpanded: boolean
  /** The DonationType key just copied, null when none is. */
  readonly copiedType: string | null | undefined
  /** The DonationSection keys ("bitcoin", "usdt", "pix", "github"), in the order to show them. */
  readonly sections: readonly string[]
  readonly addresses: readonly DonationAddress[]
}

/** The events the sheet sends: DonationPresenter's handle methods, or a test's fake. */
export interface DonationEvents {
  handleCopy(type: string): void
  handleToggleBitcoin(): void
  handleToggleUsdt(): void
  handleTogglePix(): void
  handleOpenPixQr(): void
  handleOpenGitHubSponsors(): void
  handleDismiss(): void
}
