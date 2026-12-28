package com.waveskein.data.playback

import com.waveskein.domain.model.AlertVoice
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionAnnouncerTest {
    private val said = mutableListOf<Announcement>()
    private var isOnline = true
    private var isMuted = false
    private var voice = AlertVoice.FEMALE
    private var isRecordingStuck = false

    @Test
    fun `the radio is muted until the last phrase ends`() = runTest {
        val announcer = announcer()
        announcer.loseConnection()
        advanceTimeBy(2.seconds)
        assertEquals(listOf(Announcement.CONNECTION_LOST), said)
        assertTrue(isMuted)

        advanceTimeBy(30.seconds)
        isOnline = true
        announcer.onRadioChange("a", RadioSound.PLAYING)
        advanceTimeBy(1.seconds)
        assertEquals(listOf(Announcement.CONNECTION_LOST, Announcement.CONNECTION_BACK), said)
        assertTrue(isMuted)

        advanceTimeBy(2.seconds)
        assertFalse(isMuted)
    }

    @Test
    fun `the radio that returns during the first phrase waits for its end`() = runTest {
        val announcer = announcer()
        announcer.loseConnection()
        advanceTimeBy(2.seconds)

        announcer.onRadioChange("a", RadioSound.PLAYING)
        runCurrent()
        assertTrue(isMuted)
        advanceTimeBy(2.seconds)

        assertFalse(isMuted)
        assertEquals(listOf(Announcement.CONNECTION_LOST), said)
    }

    @Test
    fun `a short break and a slow station are not announced`() = runTest {
        val announcer = announcer()
        announcer.onRadioChange("a", RadioSound.PLAYING)
        announcer.onRadioChange("a", RadioSound.WAITING)
        advanceTimeBy(1.minutes)
        announcer.onRadioChange("a", RadioSound.PLAYING)
        advanceTimeBy(1.minutes)

        announcer.loseConnection()
        advanceTimeBy(1.seconds)
        announcer.onRadioChange("a", RadioSound.PLAYING)
        advanceTimeBy(1.minutes)

        assertEquals(emptyList<Announcement>(), said)
        assertFalse(isMuted)
    }

    @Test
    fun `a station that has not started is not announced`() = runTest {
        val announcer = announcer()
        isOnline = false
        announcer.onRadioChange("a", RadioSound.WAITING)
        advanceTimeBy(1.minutes)

        assertEquals(emptyList<Announcement>(), said)
    }

    @Test
    fun `a pause and another station stop the phrase`() = runTest {
        val announcer = announcer()
        announcer.loseConnection()
        advanceTimeBy(2.seconds)
        announcer.onRadioChange("a", RadioSound.IDLE)
        runCurrent()
        assertFalse(isMuted)

        advanceTimeBy(4.minutes)
        announcer.loseConnection()
        advanceTimeBy(2.seconds)
        assertTrue(isMuted)
        announcer.onRadioChange("b", RadioSound.WAITING)
        runCurrent()
        assertFalse(isMuted)
        announcer.onRadioChange("b", RadioSound.PLAYING)
        advanceTimeBy(10.seconds)

        assertEquals(listOf(Announcement.CONNECTION_LOST, Announcement.CONNECTION_LOST), said)
    }

    @Test
    fun `an unstable network does not repeat the phrase for three minutes`() = runTest {
        val announcer = announcer()
        repeat(3) {
            announcer.loseConnection()
            advanceTimeBy(10.seconds)
            announcer.onRadioChange("a", RadioSound.PLAYING)
            advanceTimeBy(10.seconds)
        }
        assertEquals(1, said.count { it == Announcement.CONNECTION_LOST })
        assertFalse(isMuted)

        advanceTimeBy(3.minutes)
        announcer.loseConnection()
        advanceTimeBy(2.seconds)

        assertEquals(2, said.count { it == Announcement.CONNECTION_LOST })
    }

    @Test
    fun `nothing is said or muted when the voice is off`() = runTest {
        voice = AlertVoice.OFF
        announcer().loseConnection()
        advanceTimeBy(1.minutes)

        assertEquals(emptyList<Announcement>(), said)
        assertFalse(isMuted)
    }

    @Test
    fun `a recording that never ends does not keep the radio muted`() = runTest {
        isRecordingStuck = true
        val announcer = announcer()
        announcer.loseConnection()
        advanceTimeBy(2.seconds)
        announcer.onRadioChange("a", RadioSound.PLAYING)
        advanceTimeBy(10.seconds)

        assertFalse(isMuted)
    }

    private fun ConnectionAnnouncer.loseConnection() {
        onRadioChange("a", RadioSound.PLAYING)
        isOnline = false
        onRadioChange("a", RadioSound.WAITING)
    }

    private fun TestScope.announcer() = ConnectionAnnouncer(
        scope = backgroundScope,
        isOnline = { isOnline },
        voice = { voice },
        say = { _, announcement ->
            said += announcement
            if (isRecordingStuck) awaitCancellation() else delay(2.seconds)
        },
        setMuted = { isMuted = it },
        clock = testTimeSource,
    )
}
