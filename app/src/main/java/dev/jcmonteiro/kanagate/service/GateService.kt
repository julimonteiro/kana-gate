package dev.jcmonteiro.kanagate.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import dev.jcmonteiro.kanagate.gate.Decision
import dev.jcmonteiro.kanagate.gate.GateRuntime
import dev.jcmonteiro.kanagate.ui.gate.GateActivity

class GateService : AccessibilityService() {
    override fun onServiceConnected() {
        try { GateRuntime.init(this) } catch (e: Exception) { Log.e(TAG, "init falhou, apps abrem normalmente", e) }
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            runCatching { GateRuntime.policy.onScreenOff() }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOff) }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Falha aberta: qualquer erro aqui deixa o app abrir normalmente.
        try {
            if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
            val pkg = event.packageName?.toString() ?: return
            GateRuntime.init(this)
            val settings = GateRuntime.settingsStore.load()
            val decision = GateRuntime.policy.onForeground(pkg, settings)
            Log.d(TAG, "pkg=$pkg decisao=$decision")
            if (decision == Decision.GATE) {
                Log.i(TAG, "evento pkg=$pkg t=${SystemClock.elapsedRealtime()}")
                startActivity(
                    Intent(this, GateActivity::class.java)
                        .putExtra(GateActivity.EXTRA_PACKAGE, pkg)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "falha aberta", e)
            // Um quiz que não abriu não pode deixar o app preso como "gate aberto".
            runCatching { GateRuntime.policy.onGateDismissed(event?.packageName?.toString().orEmpty()) }
        }
    }

    override fun onInterrupt() = Unit

    companion object { const val TAG = "KanaGate" }
}
