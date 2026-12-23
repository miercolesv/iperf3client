package com.coding.iperf3client.iperf

/** Translates one of the [TestConfig.turns] of a test into the arguments of the iperf3 command line. */
object IperfCommand {
    private const val REPORT_INTERVAL_SECONDS = "0.5"
    private const val CONNECT_TIMEOUT_MS = "5000"
    private const val STALL_TIMEOUT_MS = "10000"

    fun arguments(config: TestConfig): List<String> = buildList {
        option("--client", config.host)
        option("--port", config.port)
        option("--time", config.durationSeconds)
        option("--parallel", config.streams)
        option("--interval", REPORT_INTERVAL_SECONDS)
        option("--connect-timeout", CONNECT_TIMEOUT_MS)
        add("--json-stream")
        add("--forceflush")

        when (config.direction) {
            Direction.Download -> add("--reverse")
            Direction.Upload -> Unit
            Direction.Bidirectional -> throw IllegalArgumentException("Takes a turn for each direction")
        }
        // iperf3 rejects this option when the client only sends
        if (config.direction == Direction.Download) option("--rcv-timeout", STALL_TIMEOUT_MS)

        when (config.ipVersion) {
            IpVersion.Any -> Unit
            IpVersion.V4 -> add("--version4")
            IpVersion.V6 -> add("--version6")
        }

        if (config.omitSeconds > 0) option("--omit", config.omitSeconds)
        config.windowKilobytes?.let { option("--window", "${it}K") }

        when (config.protocol) {
            Protocol.Tcp -> {
                option("--snd-timeout", STALL_TIMEOUT_MS)
                config.maxSegmentSize?.let { option("--set-mss", it) }
                config.congestionControl?.let { option("--congestion", it) }
            }

            Protocol.Udp -> {
                add("--udp")
                option("--bitrate", "${config.udpBitrateMbps}M")
            }
        }
    }

    private fun MutableList<String>.option(name: String, value: Any) {
        add(name)
        add(value.toString())
    }
}
