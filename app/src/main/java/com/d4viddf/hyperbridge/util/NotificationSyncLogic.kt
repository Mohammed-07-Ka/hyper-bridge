package com.d4viddf.hyperbridge.util

import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks recently removed source notification keys and their postTime so late-arriving
 * coroutines cannot re-post a dead notification, while a genuinely newer notification
 * with the same key (higher postTime) is still allowed.
 */
class RemovalTombstoneTracker {
    data class Tombstone(
        val removedAtMs: Long,
        val removedPostTimeMs: Long
    )

    private val tombstones = ConcurrentHashMap<String, Tombstone>()

    fun recordRemoval(key: String, removedAtMs: Long, sbnPostTimeMs: Long) {
        tombstones.compute(key) { _, existing ->
            if (existing == null || sbnPostTimeMs >= existing.removedPostTimeMs) {
                Tombstone(removedAtMs, sbnPostTimeMs)
            } else {
                existing
            }
        }
    }

    fun shouldBlockPost(key: String, sbnPostTimeMs: Long, nowMs: Long, graceMs: Long = 2000L): Boolean {
        val entry = tombstones[key] ?: return false
        if (sbnPostTimeMs < entry.removedPostTimeMs) return true
        if (sbnPostTimeMs == entry.removedPostTimeMs && (nowMs - entry.removedAtMs) < graceMs) return true
        return false
    }

    fun clear(key: String) {
        tombstones.remove(key)
    }

    fun pruneOlderThan(nowMs: Long, maxAgeMs: Long = 10_000L) {
        tombstones.entries.removeIf { nowMs - it.value.removedAtMs > maxAgeMs }
    }

    fun clearAll() {
        tombstones.clear()
    }
}

object BridgeNotificationFilter {
    fun isBridgeNotification(
        id: Int,
        flags: Int,
        permanentBridgeId: Int,
        widgetIdBase: Int,
        watchRelayIdBase: Int,
        flagGroupSummary: Int
    ): Boolean {
        if (id == permanentBridgeId) return false
        if (id >= widgetIdBase) return false
        if (id in (watchRelayIdBase - 0x0F)..watchRelayIdBase) return false
        if ((flags and flagGroupSummary) != 0) return false
        return true
    }
}
