package com.aivo.app.settings

/**
 * Additional in-app text scaling. The factor multiplies Android's system font
 * scale rather than replacing it, preserving the user's device accessibility setting.
 */
object AivoTextScale {
    private val supportedPercentages = setOf(100, 115, 130)

    fun normalize(percent: Int): Int = percent.takeIf { it in supportedPercentages } ?: 100

    fun factor(percent: Int): Float = normalize(percent) / 100f
}
