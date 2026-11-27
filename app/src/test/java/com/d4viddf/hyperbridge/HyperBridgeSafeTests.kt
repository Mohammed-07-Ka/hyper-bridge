package com.d4viddf.hyperbridge

import com.d4viddf.hyperbridge.util.EngineResolver
import com.d4viddf.hyperbridge.util.LiveUpdateTextResolver
import com.d4viddf.hyperbridge.util.ProgressThrottle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HyperBridgeSafeTests {

    @Test
    fun progressThrottle_fakeClock_20HzFor60s_postsAtMostOncePerSecond() {
        val throttle = ProgressThrottle(minIntervalMs = 1000L)
        val key = "whatsapp_video_upload"
        var postedCount = 0
        var nowMs = 0L

        // 20 updates/sec for 60s = 1200 updates (50ms step)
        val totalUpdates = 20 * 60
        for (i in 0 until totalUpdates) {
            val percent = (i * 99) / totalUpdates
            if (throttle.shouldPost(key, nowMs, percent, isIndeterminate = false, isCompleted = false)) {
                postedCount++
            }
            nowMs += 50L
        }

        // At most ~1 post/second over 60 seconds
        assertTrue("Expected <= 61 posts, got $postedCount", postedCount <= 61)
        assertTrue("Expected >= 55 posts, got $postedCount", postedCount >= 55)

        // Final 100% completion must never be dropped even right after a post
        assertTrue(throttle.shouldPost(key, nowMs, percent = 100, isIndeterminate = false, isCompleted = true))
    }

    @Test
    fun progressThrottle_dropsSamePercentAndAllowsIndeterminateChange() {
        val throttle = ProgressThrottle(minIntervalMs = 1000L)
        val key = "dl"

        assertTrue(throttle.shouldPost(key, nowMs = 100L, percent = 10, isIndeterminate = true, isCompleted = false))
        // Indeterminate -> determinate change is never dropped
        assertTrue(throttle.shouldPost(key, nowMs = 150L, percent = 10, isIndeterminate = false, isCompleted = false))
        // Same percent after 1000ms is dropped
        assertFalse(throttle.shouldPost(key, nowMs = 1200L, percent = 10, isIndeterminate = false, isCompleted = false))
        // >= 1% change after 1000ms is allowed
        assertTrue(throttle.shouldPost(key, nowMs = 1200L, percent = 11, isIndeterminate = false, isCompleted = false))

        throttle.clear(key)
        assertTrue(throttle.shouldPost(key, nowMs = 1250L, percent = 11, isIndeterminate = false, isCompleted = false))
    }

    @Test
    fun liveUpdateTextResolver_avoidsZeroPercentBug() {
        assertNull(LiveUpdateTextResolver.resolveProgressPercent(0, 100, true, "Sending video", "Preparing..."))
        assertEquals(
            "Sending video",
            LiveUpdateTextResolver.resolveCriticalShortText("Sending video", "Preparing...", 0, 100, true)
        )

        assertEquals(42, LiveUpdateTextResolver.resolveProgressPercent(0, 100, false, "Sending video", "Uploading 42%"))
        assertEquals(
            "42%",
            LiveUpdateTextResolver.resolveCriticalShortText("Sending video", "Uploading 42%", 0, 100, false)
        )

        assertEquals(75, LiveUpdateTextResolver.resolveProgressPercent(75, 100, false, "Downloading", "75%"))
        assertEquals(
            "75%",
            LiveUpdateTextResolver.resolveCriticalShortText("Downloading", "75%", 75, 100, false)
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
}
