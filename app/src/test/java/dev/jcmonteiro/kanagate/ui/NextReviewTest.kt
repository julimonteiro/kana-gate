package dev.jcmonteiro.kanagate.ui

import dev.jcmonteiro.kanagate.ui.learn.NextReview
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class NextReviewTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val keys = mapOf(
        NextReview.Unit.NOW to "next_now", NextReview.Unit.MINUTES to "next_minutes", NextReview.Unit.HOURS to "next_hours",
        NextReview.Unit.TOMORROW to "next_tomorrow", NextReview.Unit.DAYS to "next_days",
    )

    private fun ms(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()
    private fun text(folder: String, now: String, due: String): String {
        val next = NextReview.of(ms(due), ms(now), zone)
        return loadStrings(folder).getValue(keys.getValue(next.unit)).format(next.count)
    }
    private fun pt(now: String, due: String) = text("values-pt", now, due)

    @Test
    fun overdueIsNow() {
        assertEquals("agora", pt("2026-12-30T12:00:00", "2026-12-30T12:00:00"))
        assertEquals("agora", pt("2026-12-30T12:00:00", "2026-12-29T04:00:00"))
    }

    @Test
    fun minutesRoundUp() {
        assertEquals("daqui a 1 min", pt("2026-12-30T12:00:00", "2026-12-30T12:00:01"))
        assertEquals("daqui a 10 min", pt("2026-12-30T12:00:00", "2026-12-30T12:10:00"))
    }

    @Test
    fun minutesWinOverTomorrowNearMidnight() =
        assertEquals("daqui a 10 min", pt("2026-12-30T23:55:00", "2026-12-31T00:05:00"))

    @Test
    fun hoursOnTheSameDay() {
        assertEquals("daqui a 1 h", pt("2026-12-30T12:00:00", "2026-12-30T13:00:00"))
        assertEquals("daqui a 3 h", pt("2026-12-30T01:00:00", "2026-12-30T04:00:00"))
        assertEquals("in 3 h", text("values", "2026-12-30T01:00:00", "2026-12-30T04:00:00"))
    }

    @Test
    fun nextDateIsTomorrowAndCrossesTheYear() {
        assertEquals("amanhã", pt("2026-12-30T22:00:00", "2026-12-31T04:00:00"))
        assertEquals("amanhã", pt("2026-12-31T08:00:00", "2027-01-01T04:00:00"))
    }

    @Test
    fun daysCountCalendarDates() =
        assertEquals("daqui a 3 dias", pt("2026-12-30T22:00:00", "2027-01-02T04:00:00"))
}
