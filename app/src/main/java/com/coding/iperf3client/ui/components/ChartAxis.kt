package com.coding.iperf3client.ui.components

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Round values from zero up to at least [max], spaced by 1, 2 or 5 times a power of ten so that
 * no more than [maxSteps] steps are needed.
 */
internal fun axisTicks(max: Double, maxSteps: Int = 4): List<Double> {
    if (max <= 0.0) return listOf(0.0, 1.0)
    val rough = max / maxSteps
    val magnitude = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).map { it * magnitude }.first { it >= rough * (1 - 1e-9) }
    val steps = ceil(max / step - 1e-9).toInt()
    return List(steps + 1) { it * step }
}
