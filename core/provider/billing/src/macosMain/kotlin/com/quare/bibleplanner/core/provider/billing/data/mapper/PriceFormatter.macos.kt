package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.dto.PriceDto
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterCurrencyStyle

internal actual class PriceFormatter {
    actual fun format(price: PriceDto): String {
        val amount = price.amountMicros / MICROS_PER_UNIT
        val formatter = NSNumberFormatter().apply {
            numberStyle = NSNumberFormatterCurrencyStyle
            currencyCode = price.currency
        }
        return formatter.stringFromNumber(NSNumber(amount)) ?: "${price.currency} $amount"
    }

    private companion object {
        const val MICROS_PER_UNIT = 1_000_000.0
    }
}
