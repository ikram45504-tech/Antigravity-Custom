package id.vern.antigravity.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DaemonWatchdogTest {

    @Test
    fun `parsePid supports plain int and json formats`() {
        assertEquals(25031, DaemonWatchdog.parsePid("25031"))
        assertEquals(25031, DaemonWatchdog.parsePid("  25031\n"))
        assertEquals(42, DaemonWatchdog.parsePid("""{"pid": 42}"""))
        assertNull(DaemonWatchdog.parsePid(""))
        assertNull(DaemonWatchdog.parsePid(null))
        assertNull(DaemonWatchdog.parsePid("0"))
        assertNull(DaemonWatchdog.parsePid("-5"))
        assertNull(DaemonWatchdog.parsePid("not-a-pid"))
        assertNull(DaemonWatchdog.parsePid("""{"pid": 0}"""))
    }

    @Test
    fun `isCmdlineMatchingDaemon matches agy-daemon across null-delimited argv`() {
        val real = "/data/user/0/id.ikram.antigravity/files/usr/bin/python3\u0000/data/user/0/id.ikram.antigravity/files/usr/bin/agy-daemon\u0000start"
        assertTrue(DaemonWatchdog.isCmdlineMatchingDaemon(real))
        assertFalse(DaemonWatchdog.isCmdlineMatchingDaemon("/system/bin/sh\u0000-c\u0000sleep 10"))
        assertFalse(DaemonWatchdog.isCmdlineMatchingDaemon(""))
        assertFalse(DaemonWatchdog.isCmdlineMatchingDaemon(null))
    }

    @Test
    fun `restart policy applies exponential backoff and exhausts after 5 attempts`() {
        val policy = DaemonRestartPolicy(maxAttempts = 5, baseBackoffMs = 5_000L, maxBackoffMs = 120_000L)
        var now = 1_000L

        val d1 = policy.onDead(now) as RestartDecision.RestartNow
        assertEquals(1, d1.attempt)
        assertEquals(5_000L, d1.nextBackoffMs)

        // Too soon -> wait
        val wait = policy.onDead(now + 2_000L) as RestartDecision.WaitBackoff
        assertEquals(3_000L, wait.remainingMs)

        now += 5_000L
        val d2 = policy.onDead(now) as RestartDecision.RestartNow
        assertEquals(2, d2.attempt)
        assertEquals(10_000L, d2.nextBackoffMs)

        now += 10_000L
        val d3 = policy.onDead(now) as RestartDecision.RestartNow
        assertEquals(3, d3.attempt)
        assertEquals(20_000L, d3.nextBackoffMs)

        now += 20_000L
        val d4 = policy.onDead(now) as RestartDecision.RestartNow
        assertEquals(4, d4.attempt)
        assertEquals(40_000L, d4.nextBackoffMs)

        now += 40_000L
        val d5 = policy.onDead(now) as RestartDecision.RestartNow
        assertEquals(5, d5.attempt)
        assertEquals(80_000L, d5.nextBackoffMs)

        now += 80_000L
        val exhausted = policy.onDead(now) as RestartDecision.Exhausted
        assertEquals(5, exhausted.attempts)
    }

    @Test
    fun `onHealthy and reset clear retry attempts and backoff`() {
        val policy = DaemonRestartPolicy(maxAttempts = 2, baseBackoffMs = 5_000L)
        val first = policy.onDead(1_000L) as RestartDecision.RestartNow
        assertEquals(1, first.attempt)

        policy.onHealthy()
        assertEquals(0, policy.currentAttempts())

        val afterHealthy = policy.onDead(1_500L) as RestartDecision.RestartNow
        assertEquals(1, afterHealthy.attempt)

        policy.onDead(6_500L)
        assertTrue(policy.onDead(20_000L) is RestartDecision.Exhausted)

        policy.reset()
        val afterReset = policy.onDead(20_000L) as RestartDecision.RestartNow
        assertEquals(1, afterReset.attempt)
    }

    @Test
    fun `computeBackoffMs caps at maxBackoffMs`() {
        assertEquals(5_000L, DaemonWatchdog.computeBackoffMs(1, 5_000L, 30_000L))
        assertEquals(10_000L, DaemonWatchdog.computeBackoffMs(2, 5_000L, 30_000L))
        assertEquals(20_000L, DaemonWatchdog.computeBackoffMs(3, 5_000L, 30_000L))
        assertEquals(30_000L, DaemonWatchdog.computeBackoffMs(4, 5_000L, 30_000L))
        assertEquals(30_000L, DaemonWatchdog.computeBackoffMs(10, 5_000L, 30_000L))
    }
}
