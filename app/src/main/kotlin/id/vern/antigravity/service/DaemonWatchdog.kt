package id.vern.antigravity.service

import org.json.JSONObject

sealed interface RestartDecision {
    data class WaitBackoff(val remainingMs: Long) : RestartDecision
    data class RestartNow(val attempt: Int, val nextBackoffMs: Long) : RestartDecision
    data class Exhausted(val attempts: Int) : RestartDecision
}

/**
 * Pure Kotlin PID parsing and exponential-backoff restart policy for agy-daemon.
 * Tested directly on the JVM without Android framework dependencies.
 */
object DaemonWatchdog {
    const val CHECK_INTERVAL_MS = 30_000L
    const val MAX_RESTART_ATTEMPTS = 5
    const val BASE_BACKOFF_MS = 5_000L
    const val MAX_BACKOFF_MS = 120_000L

    fun parsePid(raw: String?): Int? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        trimmed.toIntOrNull()?.let { pid ->
            return pid.takeIf { it > 0 }
        }
        return runCatching {
            val obj = JSONObject(trimmed)
            obj.optInt("pid", -1).takeIf { it > 0 }
        }.getOrNull()
    }

    fun isCmdlineMatchingDaemon(rawCmdline: String?): Boolean {
        if (rawCmdline.isNullOrBlank()) return false
        val normalized = rawCmdline.replace('\u0000', ' ').lowercase()
        return normalized.contains("agy-daemon")
    }

    fun computeBackoffMs(
        attempt: Int,
        baseBackoffMs: Long = BASE_BACKOFF_MS,
        maxBackoffMs: Long = MAX_BACKOFF_MS
    ): Long {
        if (attempt <= 1) return baseBackoffMs.coerceAtMost(maxBackoffMs)
        var delay = baseBackoffMs
        repeat(attempt - 1) {
            delay = if (delay >= maxBackoffMs / 2) maxBackoffMs else delay * 2
        }
        return delay.coerceAtMost(maxBackoffMs)
    }
}

class DaemonRestartPolicy(
    private val maxAttempts: Int = DaemonWatchdog.MAX_RESTART_ATTEMPTS,
    private val baseBackoffMs: Long = DaemonWatchdog.BASE_BACKOFF_MS,
    private val maxBackoffMs: Long = DaemonWatchdog.MAX_BACKOFF_MS
) {
    private var attempts: Int = 0
    private var nextAllowedRestartAtMs: Long = 0L

    @Synchronized
    fun onHealthy() {
        attempts = 0
        nextAllowedRestartAtMs = 0L
    }

    @Synchronized
    fun reset() {
        attempts = 0
        nextAllowedRestartAtMs = 0L
    }

    @Synchronized
    fun currentAttempts(): Int = attempts

    @Synchronized
    fun onDead(nowMs: Long): RestartDecision {
        if (attempts >= maxAttempts) {
            return RestartDecision.Exhausted(attempts)
        }
        if (nowMs < nextAllowedRestartAtMs) {
            return RestartDecision.WaitBackoff(nextAllowedRestartAtMs - nowMs)
        }
        attempts += 1
        val nextDelay = DaemonWatchdog.computeBackoffMs(attempts, baseBackoffMs, maxBackoffMs)
        nextAllowedRestartAtMs = nowMs + nextDelay
        return RestartDecision.RestartNow(attempt = attempts, nextBackoffMs = nextDelay)
    }
}
