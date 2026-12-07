package app.batstats.battery.util

import io.github.mikenrafter.selfadb.BridgeError
import org.junit.Assert.assertEquals
import org.junit.Test

class GrantFailureTest {
    // why: review E1. Without this BatStats showed the SDK's exception text and never offered pairing again
    //      after Android dropped the key.
    // catches: showing the raw message, or treating NOT_CONNECTED like any other failure.
    @Test fun builtInNotConnectedMeansPairAgain() {
        val failure = grantFailureOf(true, BridgeError.NOT_CONNECTED, "the daemon refused the TLS handshake; this key is not paired")
        assertEquals(GrantFailure.PairAgain, failure)
        assertEquals("Pair BatStats with wireless debugging again.", failure.text)
    }

    // catches: sending the user to pairing when Wireless debugging is simply off.
    @Test fun builtInWirelessDebuggingOffGetsTheHint() {
        assertEquals("Turn on Wireless debugging, then try again.", grantFailureOf(true, BridgeError.WIRELESS_DEBUGGING_OFF, "x").text)
        assertEquals(GrantFailure.WirelessDebuggingOff, grantFailureOf(true, BridgeError.WIRELESS_DEBUGGING_OFF, null))
    }

    @Test fun builtInConnectionLostIsNotAPairingProblem() {
        assertEquals(GrantFailure.ConnectionLost, grantFailureOf(true, BridgeError.CONNECTION_LOST, "x"))
    }

    // why: aShell You's NOT_CONNECTED means the provider is not connected, not that BatStats' key is gone.
    // catches: offering "Pair again" for the central route.
    @Test fun centralNotConnectedKeepsTheProvidersMessage() {
        assertEquals(GrantFailure.Other("aShell You is not connected."), grantFailureOf(false, BridgeError.NOT_CONNECTED, "aShell You is not connected."))
    }

    // why: a `pm grant` that exits with code 4 is not BridgeError.NOT_CONNECTED (4), nor 14 WIRELESS_DEBUGGING_OFF.
    // catches: reading a command's exit code as a bridge error code.
    @Test fun aCommandExitCodeIsNeverABridgeCode() {
        assertEquals(GrantFailure.Other("Exception occurred while executing 'grant'"), grantFailureOf(true, null, "Exception occurred while executing 'grant'"))
        assertEquals(GrantFailure.Other("Could not grant the permission."), grantFailureOf(true, null, " "))
    }

    // catches: SDK internals reaching the screen for an unmapped built-in error.
    @Test fun unmappedBuiltInErrorsUsePlainText() {
        assertEquals("Could not grant permissions with ADB.", grantFailureOf(true, BridgeError.ADB_ERROR, "Invalid ADB shell channel.").text)
        assertEquals("Wireless debugging did not answer. Try again.", grantFailureOf(true, BridgeError.TIMEOUT, "ADB session timed out.").text)
    }

    @Test fun signerMismatchIsExplainedOnEitherRoute() {
        for (builtIn in listOf(true, false)) {
            assertEquals("aShell You has a different signing certificate.", grantFailureOf(builtIn, BridgeError.SIGNER_MISMATCH, "raw").text)
        }
    }
}
