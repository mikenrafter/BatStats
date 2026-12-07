package app.batstats.battery.util

import io.github.mikenrafter.selfadb.BridgeError
import org.junit.Assert.assertEquals
import org.junit.Test

class BridgeGrantsTest {
    // catches: making the user copy commands when aShell You is absent or disabled.
    @Test fun builtInGetsAllFourGrants() {
        for (enabled in listOf(true, false)) {
            val grants = BridgeGrants.route(
                enabled, { check(enabled); false },
                { it.map { grant -> grant.render("org.mlm.batstats.dev", null) } },
                { error("provider unavailable") },
            )
            assertEquals(listOf(
                "pm grant 'org.mlm.batstats.dev' 'android.permission.BATTERY_STATS'",
                "pm grant 'org.mlm.batstats.dev' 'android.permission.DUMP'",
                "pm grant 'org.mlm.batstats.dev' 'android.permission.PACKAGE_USAGE_STATS'",
                "pm grant 'org.mlm.batstats.dev' 'android.permission.INTERACT_ACROSS_USERS'",
            ), grants)
        }
    }

    // why: opting out runs grants locally without querying the provider.
    // catches: submitting even with the toggle off.
    @Test fun disabledUsesBuiltInWithoutLookingUpProvider() {
        assertEquals("built-in", BridgeGrants.route(false, { error("provider lookup") }, { "built-in" }, { "central" }))
    }

    // why: an absent provider routes the grant to this phone.
    // catches: trying to bind to a missing provider.
    @Test fun missingProviderUsesBuiltIn() {
        assertEquals("built-in", BridgeGrants.route(true, { false }, { "built-in" }, { "central" }))
    }

    // why: this button grants the four permissions documented in the copy card.
    // catches: omitting a permission or replacing pm grant with an app-op.
    @Test fun mapsEveryGrant() {
        val commands = BridgeGrants.route(true, { true }, { emptyList() }) { grants ->
            grants.map { it.render("org.mlm.batstats.dev", null) }
        }
        assertEquals(listOf(
            "pm grant 'org.mlm.batstats.dev' 'android.permission.BATTERY_STATS'",
            "pm grant 'org.mlm.batstats.dev' 'android.permission.DUMP'",
            "pm grant 'org.mlm.batstats.dev' 'android.permission.PACKAGE_USAGE_STATS'",
            "pm grant 'org.mlm.batstats.dev' 'android.permission.INTERACT_ACROSS_USERS'",
        ), commands)
    }

    // why: denied or untrusted providers have to surface their own error.
    // catches: hiding the provider error by calling the built-in route.
    @Test fun providerFailureReachesScreen() {
        for (code in listOf(BridgeError.DENIED, BridgeError.SIGNER_MISMATCH)) {
            assertEquals(code, BridgeGrants.route(true, { true }, { -1 }, { code }))
        }
    }

    // why: after a rejected key the SDK still holds the key, so isPaired is true. "Pair again" must pair anyway.
    // catches: gating pairing on isPaired alone, which leaves the button stuck on PEER_NOT_VERIFIED.
    @Test fun pairAgainPairsEvenWhenAKeyIsStored() {
        assertEquals(true, BridgeGrants.needsPairing(true, { true }, pairAgain = true))
        assertEquals(true, BridgeGrants.needsPairing(true, { false }, pairAgain = false))
        assertEquals(false, BridgeGrants.needsPairing(true, { true }, pairAgain = false))
        assertEquals(false, BridgeGrants.needsPairing(false, { error("no key lookup") }, pairAgain = true))
    }
}
