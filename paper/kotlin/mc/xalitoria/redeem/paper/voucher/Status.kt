package mc.xalitoria.redeem.paper.voucher

/** Whether a player can redeem a voucher now, and if not, what stands in the way. */
sealed interface Status {
    /** The player satisfies every requirement and can redeem now. */
    data object Ready : Status

    /** A voucher that has to be held, and the player holds none. */
    data object NotHeld : Status

    /** The player has already reached the voucher's maximum redemption count. */
    data object LimitReached : Status

    /** The voucher is still on cooldown for [remainingMillis] milliseconds. */
    data class Cooling(val remainingMillis: Long) : Status

    /** A condition of the voucher does not hold; [reason] is what the player is told. */
    data class Blocked(val reason: String) : Status
}
