package com.d4viddf.hyperbridge.util

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Simple drop-based throttle for PROGRESS/DOWNLOAD updates.
 * No coroutines, no timers, no flush jobs.
 */
class ProgressThrottle(
    private val minIntervalMs: Long = 1000L
) {
    data class State(
        val lastPostTimeMs: Long,
        val lastPercent: Int?,
        val lastIndeterminate: Boolean
    )

    private val states = ConcurrentHashMap<String, State>()

    fun shouldPost(
        key: String,
        nowMs: Long,
        percent: Int?,
        isIndeterminate: Boolean,
        isCompleted: Boolean
    ): Boolean {
        val prev = states[key]
        if (prev == null || isCompleted || prev.lastIndeterminate != isIndeterminate) {
            states[key] = State(nowMs, percent, isIndeterminate)
            return true
        }

        if (nowMs - prev.lastPostTimeMs < minIntervalMs) {
            return false
        }

        if (percent != null && prev.lastPercent != null && abs(percent - prev.lastPercent) < 1) {
            return false
        }

        states[key] = State(nowMs, percent, isIndeterminate)
        return true
    }

    fun clear(key: String) {
        states.remove(key)
    }

    fun clearAll() {
        states.clear()
    }
}
