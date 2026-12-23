package com.coding.iperf3client.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

class ServerFinderTest {
    private val loopback = InetAddress.getByName("127.0.0.1")

    @Test
    fun `everyone around but this device is asked`() {
        val neighbours = (InetAddress.getByName("192.168.1.182") as Inet4Address).neighbours().map { it.hostAddress }

        assertEquals(253, neighbours.size)
        assertEquals("192.168.1.1", neighbours.first())
        assertEquals("192.168.1.254", neighbours.last())
        assertFalse("192.168.1.182" in neighbours)
    }

    @Test
    fun `only the greeting of iperf3 counts`() {
        assertTrue("free server", answering(9))
        assertTrue("busy server", answering(-1))
        assertFalse("web server", answering('H'.code))
    }

    @Test
    fun `closed port is no server`() {
        val port = ServerSocket(0).use { it.localPort }
        assertFalse(loopback.runsIperf(port))
    }

    private fun answering(state: Int): Boolean = ServerSocket(0, 1, loopback).use { server ->
        thread {
            server.accept().use {
                it.getInputStream().readNBytes(37)
                it.getOutputStream().write(state)
            }
        }
        loopback.runsIperf(server.localPort)
    }
}
