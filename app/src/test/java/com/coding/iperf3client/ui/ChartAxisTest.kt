package com.coding.iperf3client.ui

import com.coding.iperf3client.ui.components.axisTicks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartAxisTest {
    @Test
    fun `ticks are round and cover the maximum`() {
        assertEquals(listOf(0.0, 200.0, 400.0, 600.0), axisTicks(466.0))
        assertEquals(listOf(0.0, 50.0, 100.0), axisTicks(100.0, maxSteps = 2))
        assertEquals(listOf(0.0, 5.0, 10.0, 15.0), axisTicks(12.0, maxSteps = 3))
    }

    @Test
    fun `there are never more steps than asked for`() {
        generateSequence(0.001) { it * 1.37 }.takeWhile { it < 1e11 }.forEach { max ->
            val ticks = axisTicks(max)
            assertTrue("$max: $ticks", ticks.size in 3..5 && ticks.last() >= max * (1 - 1e-6))
        }
    }

    @Test
    fun `nothing measured still gives an axis`() {
        assertEquals(listOf(0.0, 1.0), axisTicks(0.0))
    }
}
