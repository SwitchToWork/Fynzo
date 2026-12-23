package com.pebblify.youtube.ui.components.donation

import androidx.annotation.StringRes
import com.pebblify.youtube.R

internal const val OPEN_COLLECTIVE_URL = "https://github.com/SwitchToWork/PebbleTube"
internal const val PATREON_URL = "https://github.com/SwitchToWork/PebbleTube"

internal class CryptoWallet(
    @StringRes val name: Int,
    val ticker: String,
    val address: String,
)

/** The wallets the donations page lists; the donation prompt names the same ones. */
internal val DonationWallets: List<CryptoWallet> =
    // Empty on purpose: the addresses that shipped here belonged to the upstream project, and a
    // fork that kept them would be sending its listeners' money to someone else.
    emptyList()
