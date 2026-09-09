package com.localfirst.calendar.util

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min

fun parseHexColor(raw: String, fallback: Color): Color {
    val cleaned = raw.trim()
    if (!cleaned.startsWith("#")) return fallback
    return try {
        Color(android.graphics.Color.parseColor(cleaned))
    } catch (_: Exception) {
        fallback
    }
}

fun normalizeHex(raw: String, fallback: String): String {
    val cleaned = raw.trim().uppercase()
    val short = Regex("^#[0-9A-F]{6}$")
    if (short.matches(cleaned)) return cleaned
    return fallback
}

fun contrastRatio(bg: Color, fg: Color): Double {
    val l1 = relativeLuminance(bg)
    val l2 = relativeLuminance(fg)
    val light = max(l1, l2)
    val dark = min(l1, l2)
    return (light + 0.05) / (dark + 0.05)
}

private fun relativeLuminance(color: Color): Double {
    fun ch(c: Float): Double {
        val x = c.toDouble()
        return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
    }

    return 0.2126 * ch(color.red) + 0.7152 * ch(color.green) + 0.0722 * ch(color.blue)
}

fun enforceReadableText(bg: Color, requested: Color): Color {
    if (contrastRatio(bg, requested) >= 4.5) return requested
    val black = Color(0xFF000000)
    val white = Color(0xFFFFFFFF)
    return if (contrastRatio(bg, black) >= contrastRatio(bg, white)) black else white
}
