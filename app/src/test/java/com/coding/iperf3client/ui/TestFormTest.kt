package com.coding.iperf3client.ui

import com.coding.iperf3client.iperf.Direction
import com.coding.iperf3client.iperf.IpVersion
import com.coding.iperf3client.iperf.Protocol
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.ui.test.FormField
import com.coding.iperf3client.ui.test.TestForm
import org.junit.Assert.assertEquals
import org.junit.Test

class TestFormTest {
    private val valid = TestForm(host = "example.org")

    @Test
    fun `defaults only lack a host`() {
        assertEquals(setOf(FormField.Host), TestForm().invalidFields)
        assertEquals(emptySet<FormField>(), valid.invalidFields)
    }

    @Test
    fun `host may be padded but not contain spaces`() {
        assertEquals("example.org", valid.copy(host = " example.org ").toConfig().host)
        assertEquals(setOf(FormField.Host), valid.copy(host = "example org").invalidFields)
    }

    @Test
    fun `port has to exist`() {
        listOf("", "0", "65536").forEach {
            assertEquals(it, setOf(FormField.Port), valid.copy(port = it).invalidFields)
        }
        assertEquals(emptySet<FormField>(), valid.copy(port = "65535").invalidFields)
    }

    @Test
    fun `only fields of the chosen protocol count`() {
        val form = valid.copy(udpBitrateMbps = "999999", segmentSize = "1")

        assertEquals(setOf(FormField.SegmentSize), form.copy(protocol = Protocol.Tcp).invalidFields)
        assertEquals(setOf(FormField.UdpBitrate), form.copy(protocol = Protocol.Udp).invalidFields)
    }

    @Test
    fun `udp runs at full speed unless a limit is set`() {
        val udp = valid.copy(protocol = Protocol.Udp)

        assertEquals(emptySet<FormField>(), udp.invalidFields)
        assertEquals(TestConfig.UNLIMITED_BITRATE, udp.toConfig().udpBitrateMbps)
        assertEquals(50, udp.copy(udpBitrateMbps = "50").toConfig().udpBitrateMbps)
        assertEquals("", TestForm.from(udp.toConfig()).udpBitrateMbps)
    }

    @Test
    fun `config survives the way through the form`() {
        val config = TestConfig(
            host = "fd00::1",
            port = 5300,
            protocol = Protocol.Udp,
            direction = Direction.Bidirectional,
            durationSeconds = 60,
            streams = 8,
            omitSeconds = 2,
            ipVersion = IpVersion.V6,
            udpBitrateMbps = 250,
            windowKilobytes = 512,
            maxSegmentSize = 1400,
            congestionControl = "bbr",
        )
        assertEquals(config, TestForm.from(config).toConfig())
    }
}
