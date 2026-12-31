package dev.jcmonteiro.kanagate.ui.learn

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.jcmonteiro.kanagate.R
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Quando será a próxima revisão, já arredondado para exibir. [count] só vale em MINUTES, HOURS e DAYS. */
data class NextReview(val unit: Unit, val count: Int = 0) {
    enum class Unit(@StringRes val text: Int) {
        NOW(R.string.next_now), MINUTES(R.string.next_minutes), HOURS(R.string.next_hours),
        TOMORROW(R.string.next_tomorrow), DAYS(R.string.next_days),
    }

    companion object {
        fun of(dueAt: Long, now: Long, zone: ZoneId): NextReview {
            if (dueAt <= now) return NextReview(Unit.NOW)
            val minutes = (dueAt - now + 59_999) / 60_000
            if (minutes < 60) return NextReview(Unit.MINUTES, minutes.toInt())
            fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
            return when (val days = ChronoUnit.DAYS.between(day(now), day(dueAt)).toInt()) {
                0 -> NextReview(Unit.HOURS, ((minutes + 30) / 60).toInt())
                1 -> NextReview(Unit.TOMORROW)
                else -> NextReview(Unit.DAYS, days)
            }
        }
    }
}

@Composable
fun nextReviewText(dueAt: Long): String {
    val next = NextReview.of(dueAt, System.currentTimeMillis(), ZoneId.systemDefault())
    return stringResource(next.unit.text, next.count)
}
