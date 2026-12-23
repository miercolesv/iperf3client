package com.coding.iperf3client.ui

import androidx.compose.ui.geometry.Offset
import com.coding.iperf3client.ui.components.curved
import com.coding.iperf3client.ui.components.waving
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WaveTest {
    private val line = listOf(Offset(10f, 50f), Offset(60f, 20f), Offset(210f, 80f))

    @Test
    fun `both ends stay on the measured values`() {
        val wave = line.curved(1f).waving(length = 20f, height = 5f, phase = 0.3f, floor = 100f)

        assertEquals(line.first(), wave.first())
        assertEquals(line.last(), wave.last())
    }

    @Test
    fun `wave stays within its height around the line`() {
        val flat = listOf(Offset(0f, 50f), Offset(200f, 50f))
        val wave = flat.curved(1f).waving(length = 20f, height = 5f, phase = 0f, floor = 100f)

        assertTrue(wave.all { abs(it.y - 50f) <= 5.001f })
        assertTrue(wave.any { it.y > 54f } && wave.any { it.y < 46f })
    }

    @Test
    fun `wave does not sink below the floor`() {
        val bottom = listOf(Offset(0f, 100f), Offset(200f, 100f))
        assertTrue(bottom.curved(1f).waving(length = 20f, height = 5f, phase = 0f, floor = 100f).all { it.y <= 100f })
    }

    @Test
    fun `line too short for a wave survives`() {
        val dot = listOf(Offset(10f, 50f), Offset(10f, 50f))
        assertEquals(Offset(10f, 50f), dot.curved(1f).waving(length = 20f, height = 5f, phase = 0f, floor = 100f).last())
    }

    @Test
    fun `curve goes through every point without swinging past them`() {
        val points = listOf(0f to 50f, 10f to 48f, 20f to 5f, 30f to 5f, 40f to 90f, 50f to 60f).map { (x, y) -> Offset(x, y) }
        val curve = points.curved(detail = 1f)

        assertTrue(curve.containsAll(points))
        points.zipWithNext().forEach { (from, to) ->
            val range = minOf(from.y, to.y) - 0.01f..maxOf(from.y, to.y) + 0.01f
            assertTrue(curve.filter { it.x in from.x..to.x }.all { it.y in range })
        }
    }

    @Test
    fun `curve of a few points is no trouble`() {
        assertEquals(emptyList<Offset>(), emptyList<Offset>().curved(1f))
        assertEquals(line.take(1), line.take(1).curved(1f))
        assertEquals(line.take(2), line.take(2).curved(detail = 100f))
    }
}
