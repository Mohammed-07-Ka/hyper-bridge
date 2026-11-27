package com.d4viddf.hyperbridge.util

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Leading-edge + trailing-flush throttle for progress/download notifications.
 * Pure Kotlin (no Android dependencies) so it can be unit-tested directly.
 */
class ProgressThrottle(
    private val minIntervalMs: Long = 500L
) {
    data class State(
        val lastPostTimeMs: Long,
        val lastPercent: Int?,
        val lastIndeterminate: Boolean
    )

    private val states = ConcurrentHashMap<String, State>()

    fun shouldPostNow(
        key: String,
        nowMs: Long,
        percent: Int?,
        isIndeterminate: Boolean,
        isCompleted: Boolean
    ): Boolean {
        val prev = states[key]
        if (prev == null || isCompleted || (prev.lastIndeterminate && !isIndeterminate)) {
            states[key] = State(nowMs, percent, isIndeterminate)
            return true
        }

        val elapsed = nowMs - prev.lastPostTimeMs
        if (elapsed < minIntervalMs) {
            return false
        }

        val percentChanged = percent == null ||
            prev.lastPercent == null ||
            abs(percent - prev.lastPercent) >= 1

        if (percentChanged || elapsed >= minIntervalMs * 2) {
            states[key] = State(nowMs, percent, isIndeterminate)
            return true
        }
        return false
    }

    fun remainingDelayMs(key: String, nowMs: Long): Long {
        val prev = states[key] ?: return 0L
        return (minIntervalMs - (nowMs - prev.lastPostTimeMs)).coerceAtLeast(0L)
    }

    fun clear(key: String) {
        states.remove(key)
    }

    fun clearAll() {
        states.clear()
    }
}
