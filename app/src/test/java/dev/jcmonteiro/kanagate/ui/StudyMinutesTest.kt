package dev.jcmonteiro.kanagate.ui

import dev.jcmonteiro.kanagate.ui.home.studyMinutes
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyMinutesTest {
    @Test fun growsWithTheSession() {
        assertEquals(1, studyMinutes(reviews = 1, fresh = 0))
        assertEquals(5, studyMinutes(reviews = 20, fresh = 0))
        assertEquals(8, studyMinutes(reviews = 10, fresh = 5))
    }
}
