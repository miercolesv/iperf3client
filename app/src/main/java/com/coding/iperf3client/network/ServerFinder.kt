package com.coding.iperf3client.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.coding.iperf3client.iperf.TestConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.time.Duration.Companion.seconds

/** An iperf3 server on the local network. [name] is null if the network has none for it. */
data class FoundServer(val host: String, val name: String?, val isRouter: Boolean)

/**
 * Finds iperf3 servers on the local network. They do not announce themselves, so every address
 * around this device is asked on the default port.
 */
class ServerFinder(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    /**
     * Emits servers as they answer and ends once all addresses have been asked.
     *
     * @throws NoLocalNetworkException when there is neither Wi-Fi nor a cable.
     */
    fun find(): Flow<FoundServer> = channelFlow {
        val link = localLink() ?: throw NoLocalNetworkException()
        val own = link.linkAddresses.map(LinkAddress::getAddress).filterIsInstance<Inet4Address>()
        val router = link.routes.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway
        own.flatMap { it.neighbours() }.distinct().forEach { address ->
            launch {
                if (address.runsIperf()) send(FoundServer(address.hostAddress.orEmpty(), address.name(), address == router))
            }
        }
    }.flowOn(Dispatchers.IO.limitedParallelism(PARALLEL_PROBES))

    private suspend fun localLink(): LinkProperties? {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .build()
        val links = callbackFlow {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                    trySend(linkProperties)
                }
            }
            connectivity.registerNetworkCallback(request, callback)
            awaitClose { connectivity.unregisterNetworkCallback(callback) }
        }
        return withTimeoutOrNull(LINK_TIMEOUT) { links.first() }
    }

    private companion object {
        const val PARALLEL_PROBES = 64
        val LINK_TIMEOUT = 1.seconds
    }
}

class NoLocalNetworkException : IOException()

/** The other addresses that share the first three numbers with this one, as home networks do. */
internal fun Inet4Address.neighbours(): List<InetAddress> {
    val bytes = address
    val own = bytes[3].toInt() and 0xFF
    return (1..254).filter { it != own }.map { last ->
        InetAddress.getByAddress(bytes.copyOf().also { it[3] = last.toByte() })
    }
}

private const val CONNECT_TIMEOUT_MS = 1_000
private const val ANSWER_TIMEOUT_MS = 1_500

/** The identifier iperf3 expects from a client, closed by a zero. */
private const val COOKIE_SIZE = 37

/** States iperf3 answers a new client with, see iperf_api.h. */
private const val PARAM_EXCHANGE = 9
private const val ACCESS_DENIED = 0xFF

/**
 * Whether iperf3 answers here, rather than something else on the same port. Goes no further than
 * the greeting, which leaves the server free and does not get in the way of a test it is running.
 */
internal fun InetAddress.runsIperf(port: Int = TestConfig.DEFAULT_PORT): Boolean = try {
    Socket().use { socket ->
        socket.connect(InetSocketAddress(this, port), CONNECT_TIMEOUT_MS)
        socket.soTimeout = ANSWER_TIMEOUT_MS
        socket.getOutputStream().write(ByteArray(COOKIE_SIZE) { if (it < COOKIE_SIZE - 1) 'a'.code.toByte() else 0 })
        socket.getInputStream().read().let { it == PARAM_EXCHANGE || it == ACCESS_DENIED }
    }
} catch (_: IOException) {
    false
}

/** Asks the network for a name, which comes back as the plain address if there is none. */
private fun InetAddress.name(): String? = InetAddress.getByAddress(address).canonicalHostName.takeIf { it != hostAddress }
