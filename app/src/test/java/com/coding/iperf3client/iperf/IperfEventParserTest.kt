package com.coding.iperf3client.iperf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs on output captured from iperf 3.22.1, see src/test/resources/iperf. */
class IperfEventParserTest {
    private fun events(name: String): List<IperfEvent> =
        javaClass.getResource("/iperf/$name.jsonl")!!.readText().lines().mapNotNull(IperfEventParser::parse)

    private val List<IperfEvent>.samples get() = filterIsInstance<IperfEvent.Interval>().map { it.sample }
    private val List<IperfEvent>.summary get() = (last() as IperfEvent.Finished).summary
    private val List<IperfEvent>.error get() = filterIsInstance<IperfEvent.Failed>().single().error

    @Test
    fun `tcp upload`() {
        val events = events("tcp_upload")

        assertEquals(IperfEvent.Started, events.first())
        assertEquals(2, events.samples.size)
        assertTrue(events.samples.all { it.upload != null && it.download == null && !it.omitted })
        val summary = events.summary!!
        assertEquals(16534339584, summary.upload!!.bytes)
        assertEquals(0L, summary.upload.retransmits)
        assertNull(summary.download)
    }

    @Test
    fun `tcp download adds up parallel streams`() {
        val events = events("tcp_download_parallel")

        assertTrue(events.samples.all { it.download != null && it.upload == null })
        assertEquals(6616383488, events.samples.first().download!!.bytes)
        assertEquals(13355450368, events.summary!!.download!!.bytes)
        assertNull(events.summary!!.upload)
    }

    @Test
    fun `tcp in both directions`() {
        val events = events("tcp_bidir")

        assertEquals(3160145920, events.samples.first().upload!!.bytes)
        assertEquals(3151888384, events.samples.first().download!!.bytes)
        assertEquals(6435241984, events.summary!!.upload!!.bytes)
        assertEquals(6428688384, events.summary!!.download!!.bytes)
    }

    @Test
    fun `udp upload reports what the server received`() {
        val upload = events("udp_upload").summary!!.upload!!

        assertEquals(307L, upload.packets)
        assertEquals(0.0, upload.lostPercent!!, 0.0)
        assertEquals(0.00534, upload.jitterMs!!, 0.0001)
    }

    @Test
    fun `udp download reports jitter while it runs`() {
        val events = events("udp_download")

        assertTrue(events.samples.all { it.download?.jitterMs != null })
        assertNotNull(events.summary!!.download!!.jitterMs)
        assertNull(events.summary!!.upload)
    }

    @Test
    fun `udp in both directions`() {
        val summary = events("udp_bidir").summary!!

        assertEquals(0.0267, summary.upload!!.jitterMs!!, 0.0001)
        assertEquals(0.0184, summary.download!!.jitterMs!!, 0.0001)
    }

    @Test
    fun `warm-up intervals are marked`() {
        assertEquals(listOf(true, false, false), events("tcp_omit").samples.map { it.omitted })
    }

    @Test
    fun `stopped test falls back to this device's own figures`() {
        val events = events("tcp_interrupted")

        assertEquals(13679722496, events.summary!!.upload!!.bytes)
        assertTrue(events.any { it is IperfEvent.Failed })
    }

    @Test
    fun `failures are recognised and carry no figures`() {
        val expected = mapOf(
            "error_busy" to IperfError.ServerBusy,
            "error_refused" to IperfError.ConnectionRefused,
            "error_unknown_host" to IperfError.UnknownHost,
        )
        expected.forEach { (name, error) ->
            assertEquals(error, events(name).error)
            assertNull(events(name).summary)
        }
    }

    @Test
    fun `unknown failure keeps the original message`() {
        assertEquals(
            IperfEvent.Failed(IperfError.Other("something new")),
            IperfEventParser.parse("""{"event":"error","data":"something new"}"""),
        )
    }

    @Test
    fun `lines that are not events are skipped`() {
        assertNull(IperfEventParser.parse(""))
        assertNull(IperfEventParser.parse("warning: Increasing socket buffer size"))
        assertNull(IperfEventParser.parse("""{"event":"interval","data":{"streams":[{"sock"""))
        assertNull(IperfEventParser.parse("""{"event":"server_output_text","data":"hi"}"""))
        assertNull(IperfEventParser.parse("""{"event":"interval","data":{}}"""))
        assertNull(IperfEventParser.parse("[]"))
    }
}
