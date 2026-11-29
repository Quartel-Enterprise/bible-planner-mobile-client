package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.donation.presentation.DonationType
import com.quare.bibleplanner.feature.donation.presentation.DonationUiState
import com.quare.bibleplanner.feature.donation.presentation.address

/*
 * Why: the mapping of DonationPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */

// Why: the addresses come from BuildKonfig and never change, so they are built once, not on every state emission.
private val donationAddresses: Array<JsDonationAddress> by lazy {
    DonationType.entries
        .map { type ->
            JsDonationAddress(
                type = type.key,
                address = type.address,
            )
        }.toTypedArray()
}

internal fun DonationUiState.toJs(): JsDonationState = JsDonationState(
    isBitcoinExpanded = isBitcoinExpanded,
    isUsdtExpanded = isUsdtExpanded,
    isPixExpanded = isPixExpanded,
    copiedType = copiedType?.key,
    sections = sections.map { section -> section.name.lowercase() }.toTypedArray(),
    addresses = donationAddresses,
)

internal fun String.toDonationTypeOrNull(): DonationType? =
    DonationType.entries.firstOrNull { type -> type.key == this }

private val DonationType.key: String
    get() = name.lowercase()
