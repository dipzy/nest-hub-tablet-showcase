package pt.nesthub.tablet.data.alarms

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatTest {
    @Test
    fun formatMillis_formatsMinutesAndSeconds() {
        assertEquals("05:00", formatRemaining(300_000))
        assertEquals("00:45", formatRemaining(45_000))
    }
}

private fun formatRemaining(ms: Long): String {
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}