package com.coding.iperf3client.data

import com.coding.iperf3client.ui.test.TestForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicServerTest {
    @Test
    fun `every public server can be tested`() {
        PublicServer.all.forEach { server ->
            listOf(server.ports.first, server.ports.last).forEach { port ->
                assertTrue(server.host, TestForm(host = server.host, port = port.toString()).invalidFields.isEmpty())
            }
        }
    }

    @Test
    fun `no public server is listed twice`() {
        assertEquals(PublicServer.all.size, PublicServer.all.distinctBy { it.host }.size)
    }
}
