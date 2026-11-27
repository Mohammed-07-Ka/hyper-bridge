package com.d4viddf.hyperbridge

import com.d4viddf.hyperbridge.util.BridgeNotificationFilter
import com.d4viddf.hyperbridge.util.EngineResolver
import com.d4viddf.hyperbridge.util.LiveUpdateTextResolver
import com.d4viddf.hyperbridge.util.ProgressThrottle
import com.d4viddf.hyperbridge.util.RemovalTombstoneTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HyperBridgeFixesTest {

    @Test
    fun progressThrottle_leadingTrailingAndBypass() {
        val throttle = ProgressThrottle(minIntervalMs = 500L)
        val key = "whatsapp_upload"

        // Leading edge always allowed
        assertTrue(throttle.shouldPostNow(key, nowMs = 1000L, percent = 1, isIndeterminate = false, isCompleted = false))

        // Rapid updates within 500ms are throttled
        assertFalse(throttle.shouldPostNow(key, nowMs = 1100L, percent = 2, isIndeterminate = false, isCompleted = false))
        assertFalse(throttle.shouldPostNow(key, nowMs = 1499L, percent = 15, isIndeterminate = false, isCompleted = false))

        // At 500ms with >=1% change, allowed
        assertTrue(throttle.shouldPostNow(key, nowMs = 1500L, percent = 15, isIndeterminate = false, isCompleted = false))

        // Same percent at 500ms is skipped until 2*minIntervalMs
        assertFalse(throttle.shouldPostNow(key, nowMs = 2000L, percent = 15, isIndeterminate = false, isCompleted = false))
        assertTrue(throttle.shouldPostNow(key, nowMs = 2500L, percent = 15, isIndeterminate = false, isCompleted = false))

        // 100% completion always bypasses throttle
        assertTrue(throttle.shouldPostNow(key, nowMs = 2550L, percent = 100, isIndeterminate = false, isCompleted = true))
    }

    @Test
    fun progressThrottle_indeterminateToDeterminateBypass() {
        val throttle = ProgressThrottle(minIntervalMs = 500L)
        val key = "upload"

        assertTrue(throttle.shouldPostNow(key, nowMs = 100L, percent = null, isIndeterminate = true, isCompleted = false))
        assertFalse(throttle.shouldPostNow(key, nowMs = 200L, percent = null, isIndeterminate = true, isCompleted = false))
        // Transition from indeterminate -> determinate bypasses throttle
        assertTrue(throttle.shouldPostNow(key, nowMs = 250L, percent = 5, isIndeterminate = false, isCompleted = false))
    }

    @Test
    fun liveUpdateTextResolver_avoidsZeroPercentBug() {
        // Indeterminate with no text % must NOT return "0%"
        assertNull(LiveUpdateTextResolver.resolveProgressPercent(0, 100, true, "Sending video", "Preparing..."))
        assertEquals(
            "Sending video",
            LiveUpdateTextResolver.resolveCriticalShortText("Sending video", "Preparing...", 0, 100, true)
        )

        // progress=0, max=100, but text has "42%" -> prefer textPercent
        assertEquals(42, LiveUpdateTextResolver.resolveProgressPercent(0, 100, false, "Sending video", "Uploading 42%"))
        assertEquals(
            "42%",
            LiveUpdateTextResolver.resolveCriticalShortText("Sending video", "Uploading 42%", 0, 100, false)
        )

        // Normal determinate progress
        assertEquals(75, LiveUpdateTextResolver.resolveProgressPercent(75, 100, false, "Downloading", "75 MB / 100 MB"))
        assertEquals(
            "75%",
            LiveUpdateTextResolver.resolveCriticalShortText("Downloading", "75 MB / 100 MB", 75, 100, false)
        )
    }

    @Test
    fun engineResolver_followsHierarchy() {
        assertTrue(EngineResolver.resolveUseNativeEngine(true, false, false, false))
        assertFalse(EngineResolver.resolveUseNativeEngine(null, false, true, true))
        assertTrue(EngineResolver.resolveUseNativeEngine(null, null, true, false))
        assertFalse(EngineResolver.resolveUseNativeEngine(null, null, null, false))
        assertTrue(EngineResolver.resolveUseNativeEngine(null, null, null, true))
    }

    @Test
    fun removalTombstone_blocksStaleAllowsNewer() {
        val tracker = RemovalTombstoneTracker()
        tracker.recordRemoval("k1", removedAtMs = 5000L, sbnPostTimeMs = 4000L)

        // Older or equal postTime within grace window is blocked
        assertTrue(tracker.shouldBlockPost("k1", sbnPostTimeMs = 3900L, nowMs = 5100L))
        assertTrue(tracker.shouldBlockPost("k1", sbnPostTimeMs = 4000L, nowMs = 5500L))

        // Genuinely newer notification with same key is allowed
        assertFalse(tracker.shouldBlockPost("k1", sbnPostTimeMs = 5001L, nowMs = 5100L))
    }

    @Test
    fun bridgeNotificationFilter_excludesSpecialIds() {
        assertFalse(BridgeNotificationFilter.isBridgeNotification(9999, 0, 9999, 9000, -20000, 0x200))
        assertFalse(BridgeNotificationFilter.isBridgeNotification(9001, 0, 9999, 9000, -20000, 0x200))
        assertFalse(BridgeNotificationFilter.isBridgeNotification(-20005, 0, 9999, 9000, -20000, 0x200))
        assertFalse(BridgeNotificationFilter.isBridgeNotification(12345, 0x200, 9999, 9000, -20000, 0x200))
        assertTrue(BridgeNotificationFilter.isBridgeNotification(12345, 0, 9999, 9000, -20000, 0x200))
    }
}
