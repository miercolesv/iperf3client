package com.coding.iperf3client.ui

import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.ui.format.formatBytes
import com.coding.iperf3client.ui.format.formatSpeed
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FormattingTest {
    private fun speed(value: Double, unit: SpeedUnit = SpeedUnit.BitsPerSecond, locale: Locale = Locale.UK) =
        formatSpeed(value, unit, locale).toString()

    @Test
    fun `speed scales to three digits`() {
        assertEquals("0 bit/s", speed(0.0))
        assertEquals("1.50 kbit/s", speed(1_500.0))
        assertEquals("94.3 Mbit/s", speed(94_321_000.0))
        assertEquals("943 Mbit/s", speed(943_210_000.0))
        assertEquals("1.00 Gbit/s", speed(999_900_000.0))
        assertEquals("66.5 Gbit/s", speed(66_485_389_015.0))
    }

    @Test
    fun `speed in bytes is an eighth`() {
        assertEquals("12.5 MB/s", speed(100_000_000.0, SpeedUnit.BytesPerSecond))
    }

    @Test
    fun `decimals follow the locale`() {
        assertEquals("94,3 Mbit/s", speed(94_321_000.0, locale = Locale.forLanguageTag("pt-PT")))
    }

    @Test
    fun `amounts of data`() {
        assertEquals("512 B", formatBytes(512, Locale.UK).toString())
        assertEquals("1.24 GB", formatBytes(1_240_000_000, Locale.UK).toString())
    }
}
