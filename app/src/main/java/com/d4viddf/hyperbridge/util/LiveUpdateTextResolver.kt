package com.d4viddf.hyperbridge.util

/**
 * Pure Kotlin helpers for resolving progress percentages and Live Update short critical text.
 */
object LiveUpdateTextResolver {

    private val PERCENT_PATTERN = Regex("""\b(\d{1,3})\s*%""")
    private val TIMER_PATTERN = Regex("""(\d+\s*(min|m))""", RegexOption.IGNORE_CASE)

    fun extractTextPercentage(title: String?, text: String?): Int? {
        val textMatch = text?.let { PERCENT_PATTERN.find(it) }
        val titleMatch = title?.let { PERCENT_PATTERN.find(it) }
        val match = textMatch ?: titleMatch ?: return null
        val value = match.groupValues[1].toIntOrNull() ?: return null
        return if (value in 0..100) value else null
    }

    fun resolveProgressPercent(
        progress: Int,
        max: Int,
        indeterminate: Boolean,
        title: String?,
        text: String?
    ): Int? {
        val textPercent = extractTextPercentage(title, text)
        if (indeterminate || (progress == 0 && textPercent != null && textPercent > 0)) {
            return textPercent
        }
        if (max > 0) {
            return ((progress.toLong() * 100L) / max.toLong()).toInt().coerceIn(0, 100)
        }
        return textPercent
    }

    fun resolveCriticalShortText(
        title: String,
        text: String,
        progress: Int,
        max: Int,
        indeterminate: Boolean,
        neutralFallback: String = title.ifBlank { "..." }
    ): String {
        val resolvedPercent = resolveProgressPercent(progress, max, indeterminate, title, text)
        if (resolvedPercent != null) {
            return "$resolvedPercent%"
        }
        if (indeterminate) {
            return neutralFallback
        }
        TIMER_PATTERN.find(text)?.let { return it.groupValues[1] }
        return title
    }
}
