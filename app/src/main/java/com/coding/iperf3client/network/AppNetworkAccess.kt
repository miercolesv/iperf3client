package com.coding.iperf3client.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Tells whether the system keeps this app off the network altogether, as some Android versions
 * let the user decide for each app. Every connection just times out then, whatever the server.
 */
class AppNetworkAccess(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    suspend fun isBlocked(): Boolean {
        val blockedStatus = callbackFlow {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onBlockedStatusChanged(network: Network, blocked: Boolean) {
                    trySend(blocked)
                }
            }
            connectivity.registerDefaultNetworkCallback(callback)
            awaitClose { connectivity.unregisterNetworkCallback(callback) }
        }
        // Without any network there is no status to report, which is not the same as being blocked
        return withTimeoutOrNull(STATUS_TIMEOUT) { blockedStatus.first() } ?: false
    }

    private companion object {
        val STATUS_TIMEOUT = 500.milliseconds
    }
}
