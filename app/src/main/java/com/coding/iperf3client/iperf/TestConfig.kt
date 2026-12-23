package com.coding.iperf3client.iperf

import kotlinx.serialization.Serializable

@Serializable
enum class Protocol { Tcp, Udp }

/** Which way the data flows, seen from this device. */
@Serializable
enum class Direction { Download, Upload, Bidirectional }

@Serializable
enum class IpVersion { Any, V4, V6 }

/** Everything needed to run one test. A null option leaves the choice to iperf3 or the system. */
@Serializable
data class TestConfig(
    val host: String,
    val port: Int = DEFAULT_PORT,
    val protocol: Protocol = Protocol.Tcp,
    val direction: Direction = Direction.Download,
    val durationSeconds: Int = 10,
    val streams: Int = 1,
    val omitSeconds: Int = 0,
    val ipVersion: IpVersion = IpVersion.Any,
    /** Target rate of each UDP stream, where [UNLIMITED_BITRATE] sends as fast as possible. */
    val udpBitrateMbps: Int = UNLIMITED_BITRATE,
    val windowKilobytes: Int? = null,
    /** TCP only. */
    val maxSegmentSize: Int? = null,
    /** TCP only. */
    val congestionControl: String? = null,
) {
    companion object {
        const val DEFAULT_PORT = 5201
        const val UNLIMITED_BITRATE = 0

        // Limits enforced by iperf3 itself
        const val MAX_OMIT_SECONDS = 600
        const val MAX_SEGMENT_SIZE = 32 * 1024 - 1
        const val MAX_WINDOW_KILOBYTES = 512 * 1024
        val PORTS = 1..65535
    }
}
