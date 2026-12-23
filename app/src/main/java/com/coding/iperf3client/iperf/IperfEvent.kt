package com.coding.iperf3client.iperf

import kotlinx.serialization.Serializable

/** What iperf3 reports while a test runs. */
sealed interface IperfEvent {
    /** The server accepted the test and data is about to flow. */
    data object Started : IperfEvent

    data class Interval(val sample: IntervalSample) : IperfEvent

    data class Failed(val error: IperfError) : IperfEvent

    /** Final figures. [summary] is null when the test ended before any data was exchanged. */
    data class Finished(val summary: TestSummary?) : IperfEvent
}

/** Throughput over one reporting interval, added up over all streams. */
@Serializable
data class IntervalSample(
    val startSeconds: Double,
    val endSeconds: Double,
    val download: Rate? = null,
    val upload: Rate? = null,
    /** Part of the warm-up, which does not count towards the result. */
    val omitted: Boolean = false,
)

@Serializable
data class Rate(
    val bitsPerSecond: Double,
    val bytes: Long,
    val retransmits: Long? = null,
    val jitterMs: Double? = null,
    val lostPackets: Long? = null,
    val packets: Long? = null,
) {
    val lostPercent: Double?
        get() = when {
            lostPackets == null || packets == null -> null
            packets == 0L -> 0.0
            else -> lostPackets * 100.0 / packets
        }
}

/** Figures over the whole test, for each direction that was tested. */
@Serializable
data class TestSummary(
    val download: Rate? = null,
    val upload: Rate? = null,
)
