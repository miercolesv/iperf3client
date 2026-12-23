package com.coding.iperf3client.iperf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IperfCommandTest {
    private val config = TestConfig(host = "example.org")

    private fun List<String>.valueOf(option: String) = this[indexOf(option) + 1]

    @Test
    fun `basic options are always passed`() {
        val arguments = IperfCommand.arguments(config.copy(port = 5300, durationSeconds = 30, streams = 4))

        assertEquals("example.org", arguments.valueOf("--client"))
        assertEquals("5300", arguments.valueOf("--port"))
        assertEquals("30", arguments.valueOf("--time"))
        assertEquals("4", arguments.valueOf("--parallel"))
        assertTrue("--json-stream" in arguments)
        assertTrue("--forceflush" in arguments)
    }

    @Test
    fun `direction picks the matching flag`() {
        val download = IperfCommand.arguments(config.copy(direction = Direction.Download))
        val upload = IperfCommand.arguments(config.copy(direction = Direction.Upload))
        val both = IperfCommand.arguments(config.copy(direction = Direction.Bidirectional))

        assertTrue("--reverse" in download && "--bidir" !in download)
        assertTrue("--reverse" !in upload && "--bidir" !in upload)
        assertTrue("--bidir" in both && "--reverse" !in both)
    }

    @Test
    fun `receive timeout is left out of uploads, where iperf3 rejects it`() {
        assertFalse("--rcv-timeout" in IperfCommand.arguments(config.copy(direction = Direction.Upload)))
        assertTrue("--rcv-timeout" in IperfCommand.arguments(config.copy(direction = Direction.Bidirectional)))
    }

    @Test
    fun `options of the other protocol are ignored`() {
        val full = config.copy(maxSegmentSize = 1400, congestionControl = "bbr", udpBitrateMbps = 50)

        val tcp = IperfCommand.arguments(full.copy(protocol = Protocol.Tcp))
        assertEquals("1400", tcp.valueOf("--set-mss"))
        assertEquals("bbr", tcp.valueOf("--congestion"))
        assertFalse("--udp" in tcp || "--bitrate" in tcp)

        val udp = IperfCommand.arguments(full.copy(protocol = Protocol.Udp))
        assertEquals("50M", udp.valueOf("--bitrate"))
        // Without this option iperf3 would hold UDP back to 1 Mbit/s
        assertEquals("0M", IperfCommand.arguments(config.copy(protocol = Protocol.Udp)).valueOf("--bitrate"))
        assertTrue("--udp" in udp)
        assertFalse("--set-mss" in udp || "--congestion" in udp)
    }

    @Test
    fun `optional settings are only passed when set`() {
        val plain = IperfCommand.arguments(config)
        assertFalse(plain.any { it in setOf("--omit", "--window", "--version4", "--version6") })

        val custom = IperfCommand.arguments(
            config.copy(omitSeconds = 2, windowKilobytes = 512, ipVersion = IpVersion.V6)
        )
        assertEquals("2", custom.valueOf("--omit"))
        assertEquals("512K", custom.valueOf("--window"))
        assertTrue("--version6" in custom)
    }
}
