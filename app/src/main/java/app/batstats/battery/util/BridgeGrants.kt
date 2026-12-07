package app.batstats.battery.util

import io.github.mikenrafter.selfadb.BridgeOp

internal object BridgeGrants {
    val permissions = listOf(
        "android.permission.BATTERY_STATS",
        "android.permission.DUMP",
        "android.permission.PACKAGE_USAGE_STATS",
        "android.permission.INTERACT_ACROSS_USERS",
    )

    fun <T> route(
        enabled: Boolean,
        providerPresent: () -> Boolean,
        builtIn: (List<BridgeOp>) -> T,
        central: (List<BridgeOp>) -> T,
    ): T {
        val grants = permissions.map(BridgeOp::pmGrant)
        return if (enabled && providerPresent()) central(grants) else builtIn(grants)
    }

    /**
     * Whether the press starts pairing before the grant. "Pair again" re-pairs even though the SDK still holds a key:
     * Android may have dropped it, and pairing reuses the stored key, so nothing is forgotten first.
     */
    fun needsPairing(useBuiltIn: Boolean, isPaired: () -> Boolean, pairAgain: Boolean): Boolean =
        useBuiltIn && (pairAgain || !isPaired())
}
