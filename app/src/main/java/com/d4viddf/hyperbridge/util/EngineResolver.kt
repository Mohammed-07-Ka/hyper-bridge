package com.d4viddf.hyperbridge.util

/**
 * Shared engine resolution hierarchy:
 * Theme App Override -> User App Override -> Theme Global Override -> User Global Fallback.
 */
object EngineResolver {
    fun resolveUseNativeEngine(
        themeAppOverride: Boolean?,
        userAppOverride: Boolean?,
        themeGlobalOverride: Boolean?,
        userGlobalFallback: Boolean
    ): Boolean {
        return themeAppOverride
            ?: userAppOverride
            ?: themeGlobalOverride
            ?: userGlobalFallback
    }
}
