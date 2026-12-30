package dev.jcmonteiro.kanagate.gate

import dev.jcmonteiro.kanagate.data.Settings
import java.time.Clock
import java.time.Duration
import java.time.Instant

enum class Decision { GATE, ALLOW, IGNORE }

class GatePolicy(
    private val ignored: Set<String>,
    private val neverGate: Set<String>,
    private val clock: Clock,
) {
    // Apps liberados: null = em primeiro plano agora; Instant = quando saiu.
    private val released = mutableMapOf<String, Instant?>()
    private var foreground: String? = null
    private var gateOpenFor: String? = null

    @Synchronized
    fun onForeground(pkg: String, settings: Settings): Decision {
        if (pkg in ignored) return Decision.IGNORE
        if (pkg in neverGate || pkg !in settings.apps) {
            leave()
            return Decision.ALLOW
        }
        if (foreground != pkg) leave()
        if (released.containsKey(pkg)) {
            val leftAt = released[pkg]
            if (leftAt == null) {
                foreground = pkg
                return Decision.ALLOW
            }
            val grace = Duration.ofSeconds(settings.graceSeconds.toLong())
            if (!grace.isZero && Duration.between(leftAt, clock.instant()) <= grace) {
                released[pkg] = null
                foreground = pkg
                return Decision.ALLOW
            }
            released.remove(pkg)
        }
        if (gateOpenFor == pkg) return Decision.IGNORE
        gateOpenFor = pkg
        return Decision.GATE
    }

    @Synchronized
    fun onPassed(pkg: String) {
        released[pkg] = null
        foreground = pkg
        if (gateOpenFor == pkg) gateOpenFor = null
    }

    @Synchronized
    fun onGateDismissed(pkg: String) {
        // Qualquer quiz encerrado libera a trava: um gate de outro app nunca pode ficar preso.
        gateOpenFor = null
    }

    /** Tela apagada conta como sair do app: ao voltar, vale a carência. */
    @Synchronized
    fun onScreenOff() = leave()

    private fun leave() {
        val fg = foreground ?: return
        if (released.containsKey(fg)) released[fg] = clock.instant()
        foreground = null
    }
}
