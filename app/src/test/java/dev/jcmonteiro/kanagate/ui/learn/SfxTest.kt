package dev.jcmonteiro.kanagate.ui.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SfxTest {
    @Test fun eachSoundHasSamplesWithinRangeAndTheRequestedLength() {
        for (s in Sfx.Sound.values()) {
            val pcm = Sfx.render(s, 22050)
            assertTrue(s.name, pcm.size > 1000)
            assertTrue(s.name, pcm.any { it.toInt() != 0 })
            assertEquals(s.name, s.notes.sumOf { it.ms * 22050 / 1000 }, pcm.size)
        }
    }

    @Test fun soundsStartAndEndSilentSoTheyDoNotClick() {
        for (s in Sfx.Sound.values()) {
            val pcm = Sfx.render(s, 22050)
            assertTrue(s.name, kotlin.math.abs(pcm.first().toInt()) < 400)
            assertTrue(s.name, kotlin.math.abs(pcm.last().toInt()) < 400)
        }
    }

    @Test fun celebrationIsLongerThanRightAndWrongIsLower() {
        assertTrue(Sfx.Sound.CELEBRATE.notes.sumOf { it.ms } > Sfx.Sound.RIGHT.notes.sumOf { it.ms })
        assertTrue(Sfx.Sound.WRONG.notes.maxOf { it.hz } < Sfx.Sound.RIGHT.notes.minOf { it.hz })
    }
}
