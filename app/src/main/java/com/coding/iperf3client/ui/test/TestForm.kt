package com.coding.iperf3client.ui.test

import com.coding.iperf3client.iperf.Direction
import com.coding.iperf3client.iperf.IpVersion
import com.coding.iperf3client.iperf.Protocol
import com.coding.iperf3client.iperf.TestConfig

enum class FormField { Host, Port, UdpBitrate, Window, SegmentSize }

/** The setup as it is being edited, where typed values may not make sense yet. */
data class TestForm(
    val host: String = "",
    val port: String = TestConfig.DEFAULT_PORT.toString(),
    val protocol: Protocol = Protocol.Tcp,
    val direction: Direction = Direction.Download,
    val durationSeconds: Int = 10,
    val streams: Int = 1,
    val omitSeconds: Int = 0,
    val ipVersion: IpVersion = IpVersion.Any,
    /** Blank for no limit. */
    val udpBitrateMbps: String = "",
    val windowKilobytes: String = "",
    val segmentSize: String = "",
    val congestionControl: String? = null,
) {
    /** The fields that keep this form from being run. Those of the other protocol do not count. */
    val invalidFields: Set<FormField>
        get() = buildSet {
            if (host.isBlank() || host.trim().any(Char::isWhitespace)) add(FormField.Host)
            if (!port.isIn(TestConfig.PORTS)) add(FormField.Port)
            if (!windowKilobytes.isBlankOrIn(1..TestConfig.MAX_WINDOW_KILOBYTES)) add(FormField.Window)
            when (protocol) {
                Protocol.Tcp ->
                    if (!segmentSize.isBlankOrIn(MIN_SEGMENT_SIZE..TestConfig.MAX_SEGMENT_SIZE)) add(FormField.SegmentSize)

                Protocol.Udp ->
                    if (!udpBitrateMbps.isBlankOrIn(TestConfig.UNLIMITED_BITRATE..MAX_BITRATE_MBPS)) add(FormField.UdpBitrate)
            }
        }

    /** Only valid while [invalidFields] is empty. */
    fun toConfig(): TestConfig {
        val defaults = TestConfig(host = host.trim())
        return defaults.copy(
            port = port.toInt(),
            protocol = protocol,
            direction = direction,
            durationSeconds = durationSeconds,
            streams = streams,
            omitSeconds = omitSeconds,
            ipVersion = ipVersion,
            udpBitrateMbps = udpBitrateMbps.toIntOrNull() ?: TestConfig.UNLIMITED_BITRATE,
            windowKilobytes = windowKilobytes.toIntOrNull(),
            maxSegmentSize = segmentSize.toIntOrNull(),
            congestionControl = congestionControl,
        )
    }

    companion object {
        /** The smallest Linux accepts. */
        const val MIN_SEGMENT_SIZE = 88
        const val MAX_BITRATE_MBPS = 100_000

        fun from(config: TestConfig) = TestForm(
            host = config.host,
            port = config.port.toString(),
            protocol = config.protocol,
            direction = config.direction,
            durationSeconds = config.durationSeconds,
            streams = config.streams,
            omitSeconds = config.omitSeconds,
            ipVersion = config.ipVersion,
            udpBitrateMbps = config.udpBitrateMbps.takeIf { it != TestConfig.UNLIMITED_BITRATE }?.toString().orEmpty(),
            windowKilobytes = config.windowKilobytes?.toString().orEmpty(),
            segmentSize = config.maxSegmentSize?.toString().orEmpty(),
            congestionControl = config.congestionControl,
        )

        private fun String.isIn(range: IntRange) = toIntOrNull() in range

        private fun String.isBlankOrIn(range: IntRange) = isBlank() || isIn(range)

        private operator fun IntRange.contains(value: Int?) = value != null && value in first..last
    }
}
