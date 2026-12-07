package app.batstats.battery.util

import io.github.mikenrafter.selfadb.BridgeError

/** Why "Grant with ADB" stopped, in the terms the screen acts on. */
internal sealed interface GrantFailure {
    val text: String

    data object Declined : GrantFailure {
        override val text = "aShell You approval was declined."
    }

    /** Android no longer accepts this app's key, or another service rejected it. The next press pairs again. */
    data object PairAgain : GrantFailure {
        override val text = "Pair BatStats with wireless debugging again."
    }

    data object WirelessDebuggingOff : GrantFailure {
        override val text = "Turn on Wireless debugging, then try again."
    }

    data object ConnectionLost : GrantFailure {
        override val text = "Lost the connection to wireless debugging. Try again."
    }

    data class Other(override val text: String) : GrantFailure
}

/**
 * [bridgeCode] is null when the command ran and failed, so [message] is its output. On the built-in route the
 * SDK's own codes mean something to the user; the provider's messages are shown as they come.
 */
internal fun grantFailureOf(builtIn: Boolean, bridgeCode: Int?, message: String?): GrantFailure {
    val fallback = GrantFailure.Other("Could not grant permissions with ADB.")
    if (bridgeCode == null) return message?.ifBlank { null }?.let { GrantFailure.Other(it) } ?: GrantFailure.Other("Could not grant the permission.")
    if (bridgeCode == BridgeError.SIGNER_MISMATCH) return GrantFailure.Other("aShell You has a different signing certificate.")
    if (!builtIn) return message?.ifBlank { null }?.let { GrantFailure.Other(it) } ?: fallback
    return when (bridgeCode) {
        BridgeError.NOT_CONNECTED -> GrantFailure.PairAgain
        BridgeError.WIRELESS_DEBUGGING_OFF -> GrantFailure.WirelessDebuggingOff
        BridgeError.PEER_NOT_VERIFIED -> GrantFailure.Other(message?.takeIf { it.isNotBlank() }
            ?: "Could not verify the Wireless debugging peer.")
        BridgeError.CONNECTION_LOST -> GrantFailure.ConnectionLost
        BridgeError.TIMEOUT -> GrantFailure.Other("Wireless debugging did not answer. Try again.")
        else -> fallback
    }
}
