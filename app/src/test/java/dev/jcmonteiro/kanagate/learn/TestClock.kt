package dev.jcmonteiro.kanagate.learn

import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Relógio ajustável, em UTC-3. */
class TestClock(local: String = "2026-12-30T12:00") : Clock() {
    private val offset = ZoneOffset.ofHours(-3)
    private var now: Instant = LocalDateTime.parse(local).toInstant(offset)
    override fun getZone(): ZoneId = offset
    override fun withZone(zone: ZoneId): Clock = throw UnsupportedOperationException()
    override fun instant(): Instant = now
    fun set(local: String) { now = LocalDateTime.parse(local).toInstant(offset) }
    fun at(local: String): Long = LocalDateTime.parse(local).toInstant(offset).toEpochMilli()
}
