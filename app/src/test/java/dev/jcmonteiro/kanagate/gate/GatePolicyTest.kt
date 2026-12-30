package dev.jcmonteiro.kanagate.gate

import dev.jcmonteiro.kanagate.data.Settings
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

private class TestClock(private var now: Instant = Instant.parse("2026-12-29T12:00:00Z")) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId?): Clock = this
    override fun instant(): Instant = now
    fun advance(d: Duration) { now = now.plus(d) }
}

class GatePolicyTest {
    private val clock = TestClock()
    private val ignored = setOf("com.android.systemui", "com.keyboard", "dev.jcmonteiro.kanagate")
    private val neverGate = setOf("com.launcher", "com.android.settings", "com.dialer")
    private val policy = GatePolicy(ignored, neverGate, clock)
    private val a = "com.a"
    private val b = "com.b"
    private val settings = Settings(apps = setOf(a, b), graceMinutes = 5)

    private fun min(m: Long) = clock.advance(Duration.ofMinutes(m))

    @Test
    fun emptyAppListNeverGates() {
        assertEquals(Decision.ALLOW, policy.onForeground(a, Settings()))
    }

    @Test
    fun listedAppGatesOnFirstOpen() {
        assertEquals(Decision.GATE, policy.onForeground(a, settings))
    }

    @Test
    fun passedAppAllowedWhileForeground() {
        policy.onForeground(a, settings)
        policy.onPassed(a)
        assertEquals(Decision.ALLOW, policy.onForeground(a, settings))
        min(60)
        assertEquals(Decision.ALLOW, policy.onForeground(a, settings))
    }

    @Test
    fun returnWithinGraceAllowed() {
        policy.onForeground(a, settings); policy.onPassed(a)
        policy.onForeground("com.launcher", settings)
        min(4)
        assertEquals(Decision.ALLOW, policy.onForeground(a, settings))
    }

    @Test
    fun returnAfterGraceGates() {
        policy.onForeground(a, settings); policy.onPassed(a)
        policy.onForeground("com.launcher", settings)
        min(6)
        assertEquals(Decision.GATE, policy.onForeground(a, settings))
    }

    @Test
    fun homeCountsAsLeaving() {
        policy.onForeground(a, settings); policy.onPassed(a)
        assertEquals(Decision.ALLOW, policy.onForeground("com.launcher", settings))
        min(6)
        assertEquals(Decision.GATE, policy.onForeground(a, settings))
    }

    @Test
    fun switchingToAnotherListedAppCountsAsLeaving() {
        policy.onForeground(a, settings); policy.onPassed(a)
        assertEquals(Decision.GATE, policy.onForeground(b, settings))
        policy.onPassed(b)
        min(6)
        assertEquals(Decision.GATE, policy.onForeground(a, settings))
    }

    @Test
    fun neverGatePackageInListIsAllowed() {
        val s = Settings(apps = setOf("com.android.settings", a))
        assertEquals(Decision.ALLOW, policy.onForeground("com.android.settings", s))
    }

    @Test
    fun systemUiAndImeEventsAreIgnored() {
        policy.onForeground(a, settings); policy.onPassed(a)
        min(10)
        assertEquals(Decision.IGNORE, policy.onForeground("com.android.systemui", settings))
        assertEquals(Decision.IGNORE, policy.onForeground("com.keyboard", settings))
        assertEquals(Decision.ALLOW, policy.onForeground(a, settings))
    }

    @Test
    fun ignoredEventDoesNotTriggerGate() {
        assertEquals(Decision.IGNORE, policy.onForeground("com.android.systemui", settings))
        assertEquals(Decision.IGNORE, policy.onForeground("dev.jcmonteiro.kanagate", settings))
    }

    @Test
    fun duplicateEventsWhileGateShowing() {
        assertEquals(Decision.GATE, policy.onForeground(a, settings))
        assertEquals(Decision.IGNORE, policy.onForeground(a, settings))
        assertEquals(Decision.IGNORE, policy.onForeground(a, settings))
        policy.onGateDismissed(a)
        assertEquals(Decision.GATE, policy.onForeground(a, settings))
    }
}
