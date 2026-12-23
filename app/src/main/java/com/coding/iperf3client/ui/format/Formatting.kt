package com.coding.iperf3client.ui.format

import com.coding.iperf3client.data.SpeedUnit
import java.util.Locale

/** A number and its unit, kept apart so they can be styled differently. */
data class Measurement(val value: String, val unit: String) {
    override fun toString(): String = "$value $unit"
}

fun formatSpeed(bitsPerSecond: Double, unit: SpeedUnit, locale: Locale = Locale.getDefault()): Measurement =
    when (unit) {
        SpeedUnit.BitsPerSecond -> scaled(bitsPerSecond, listOf("bit/s", "kbit/s", "Mbit/s", "Gbit/s"), locale)
        SpeedUnit.BytesPerSecond -> scaled(bitsPerSecond / 8, listOf("B/s", "kB/s", "MB/s", "GB/s"), locale)
    }

fun formatBytes(bytes: Long, locale: Locale = Locale.getDefault()): Measurement =
    scaled(bytes.toDouble(), listOf("B", "kB", "MB", "GB", "TB"), locale)

fun formatDecimal(value: Double, decimals: Int = 2, locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%.${decimals}f", value)

/** [value] in the largest of [units], each a thousand times the one before, with about three digits. */
private fun scaled(value: Double, units: List<String>, locale: Locale): Measurement {
    var scaled = value
    var index = 0
    // 999.5 would be rounded up to a fourth digit
    while (scaled >= 999.5 && index < units.lastIndex) {
        scaled /= 1000
        index++
    }
    val decimals = when {
        index == 0 || scaled >= 99.95 -> 0
        scaled >= 9.995 -> 1
        else -> 2
    }
    return Measurement(formatDecimal(scaled, decimals, locale), units[index])
}
