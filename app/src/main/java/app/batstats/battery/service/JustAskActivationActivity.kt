package app.batstats.battery.service

import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import app.batstats.battery.BatteryGraph
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class JustAskActivationActivity : ComponentActivity() {
    private var activationStarted = false

    override fun onResume() {
        super.onResume()
        if (activationStarted) return
        activationStarted = true

        val mode = intent.getStringExtra("dev.justask.extra.TRAMPOLINE_MODE")
        val monitoring = BatteryGraph.repo.isMonitoringFlow
        if ((mode != null && mode != "start") || monitoring.value) {
            finish()
            return
        }

        lifecycleScope.launch {
            try {
                startForegroundService(Intent(this@JustAskActivationActivity, BatteryMonitorService::class.java))
                withTimeoutOrNull(5_000L) { monitoring.first { it } }
            } catch (error: IllegalStateException) {
                Log.w("JustAskActivation", "Could not start battery monitoring", error)
            } finally {
                finish()
            }
        }
    }
}
