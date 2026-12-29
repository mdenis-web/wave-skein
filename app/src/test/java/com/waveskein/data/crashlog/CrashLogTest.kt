package com.waveskein.data.crashlog

import com.waveskein.MutableClock
import com.waveskein.domain.repository.CrashRecord
import java.io.File
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashLogTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = MutableClock(Instant.parse("2026-12-29T12:00:00Z"))
    private val path by lazy { File(folder.root, "crashes.json") }
    private val file by lazy { CrashFile(path, clock) }
    private var exits = emptyList<CrashRecord>()
    private val repository by lazy {
        DeviceCrashLogRepository(file) { timeMs -> exits.filter { it.time.toEpochMilli() > timeMs } }
    }

    private fun crash(error: Throwable, next: Thread.UncaughtExceptionHandler? = null) =
        CrashHandler(file, "1.0 (1)", next).uncaughtException(Thread.currentThread(), error)

    @Test
    fun `a crash is saved without messages and goes on to the system`() = runTest {
        val error = IllegalStateException("http://secret", IllegalArgumentException("my query"))
        var received: Throwable? = null

        crash(error) { _, e -> received = e }

        assertEquals(error, received)
        val record = repository.getAll().single()
        assertEquals("java.lang.IllegalStateException", record.type)
        assertEquals(clock.now, record.time)
        assertTrue(record.place, record.place.contains("    at ${CrashLogTest::class.java.name}"))
        assertTrue(record.place, record.place.contains("\nCaused by: java.lang.IllegalArgumentException\n"))
        assertFalse(path.readText().contains("secret") || path.readText().contains("my query"))
    }

    @Test
    fun `the system gets the crash even when it cannot be saved`() {
        path.mkdirs()
        File(path, "file").createNewFile()
        var received: Throwable? = null

        crash(OutOfMemoryError()) { _, e -> received = e }

        assertTrue(received is OutOfMemoryError)
    }

    @Test
    fun `a crash is new only once and disappears after a month`() = runTest {
        assertFalse(repository.takeNew())
        crash(IllegalStateException())
        assertTrue(repository.takeNew())
        assertFalse(repository.takeNew())
        assertEquals(1, repository.getAll().size)

        clock.now += Duration.ofDays(31)
        assertEquals(emptyList<CrashRecord>(), repository.getAll())
    }

    @Test
    fun `a freeze reported by the system is taken once, even after clearing`() = runTest {
        exits = listOf(CrashRecord(clock.now, "1.0 (1)", "ANR", ""))
        assertTrue(repository.takeNew())
        assertEquals(exits, repository.getAll())

        repository.clear()
        assertFalse(repository.takeNew())
        assertEquals(emptyList<CrashRecord>(), repository.getAll())
    }

    @Test
    fun `only the last three crashes are kept`() = runTest {
        repeat(4) {
            clock.now += Duration.ofMinutes(1)
            crash(IllegalStateException())
        }

        assertEquals(3, repository.getAll().size)
        assertEquals(clock.now, repository.getAll().first().time)
    }

    @Test
    fun `a damaged file does not break the app`() = runTest {
        path.writeText("{")

        assertEquals(emptyList<CrashRecord>(), repository.getAll())
        crash(IllegalStateException())
        assertEquals(1, repository.getAll().size)
    }

    @Test
    fun `only code of the main thread is taken from the system trace`() {
        val trace = """
            Cmd line: com.waveskein
            "Signal Catcher" daemon prio=10
              at other.Thread.run(Other.java:1)

            "main" prio=5 tid=1 Sleeping
              | group="main" sCount=1
              at java.lang.Thread.sleep(Native method)
              - sleeping on <0x0f> (a java.lang.Object)
              at com.waveskein.Main.onCreate(Main.kt:5)

            "worker" prio=5
              at other.Worker.run(Worker.java:1)
        """.trimIndent()

        assertEquals(
            "    at java.lang.Thread.sleep(Native method)\n    at com.waveskein.Main.onCreate(Main.kt:5)",
            trace.lineSequence().mainThreadLines(),
        )
    }
}
