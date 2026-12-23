package com.coding.iperf3client.network

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class LocalAddressTest {
    private fun isLocal(address: String) = InetAddress.getByName(address).isOnLocalNetwork()

    @Test
    fun `private, link-local, shared and unique local addresses are local`() {
        listOf(
            "10.0.2.2", "172.16.0.1", "172.31.255.254", "192.168.1.1", "169.254.10.1",
            "100.64.0.1", "100.127.255.254", "fe80::1", "fc00::1", "fd12:3456::1",
        ).forEach { assertTrue(it, isLocal(it)) }
    }

    @Test
    fun `public and loopback addresses are not`() {
        listOf(
            "8.8.8.8", "172.32.0.1", "100.63.255.255", "100.128.0.1", "127.0.0.1",
            "2001:4860:4860::8888", "::1",
        ).forEach { assertFalse(it, isLocal(it)) }
    }
}
