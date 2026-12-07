package app.batstats.battery.util

import android.app.PendingIntent
import android.os.Bundle
import io.github.mikenrafter.selfadb.AdbBridge
import io.github.mikenrafter.selfadb.BridgeError
import io.github.mikenrafter.selfadb.BridgeOp
import io.github.mikenrafter.selfadb.EmbeddedRoute
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

internal fun AdbBridge.hasProvider(): Boolean = resolveRoute(true).kind != AdbBridge.Kind.EMBEDDED

internal suspend fun AdbBridge.grantPermissions(
    grants: List<BridgeOp>,
    builtIn: EmbeddedRoute?,
    approve: suspend (PendingIntent) -> Boolean,
): GrantFailure? {
    for (grant in grants) {
        val request = grant.toBundle()
        val first = submitGrant(request, builtIn)
        val result = if (first.bridgeError && first.code == BridgeError.NEEDS_APPROVAL && first.resolution != null) {
            if (!approve(first.resolution)) return GrantFailure.Declined
            submitGrant(request, builtIn)
        } else first
        if (result.code != 0) return grantFailureOf(builtIn != null, result.code.takeIf { result.bridgeError }, result.message)
    }
    return null
}

/** [code] is a [BridgeError] when [bridgeError] is set, else the exit code of the command, which can be any number. */
private data class GrantResult(
    val code: Int,
    val message: String?,
    val resolution: PendingIntent? = null,
    val bridgeError: Boolean = false,
)

private suspend fun AdbBridge.submitGrant(request: Bundle, builtIn: EmbeddedRoute?): GrantResult = suspendCancellableCoroutine { awaiting ->
    val id = submit(builtIn == null, request, builtIn, object : AdbBridge.Callback {
        override fun onResult(requestId: String, result: Bundle) {
            val exit = result.getInt("exitCode", -1)
            val error = result.getString("stderr")?.ifBlank { null } ?: "Could not grant the permission."
            awaiting.resume(GrantResult(exit, error))
        }

        override fun onError(requestId: String, code: Int, message: String, resolution: PendingIntent?) {
            awaiting.resume(GrantResult(code, message, resolution, bridgeError = true))
        }
    })
    awaiting.invokeOnCancellation { cancel(id) }
}
