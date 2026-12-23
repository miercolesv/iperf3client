package com.coding.iperf3client.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Android 17 blocks apps from the local network until the user allows it. A blocked connection
 * looks like a timeout, so whether it applies has to be known before a test starts.
 */
class LocalNetworkAccess(private val context: Context) {

    /** Whether reaching [host] takes a permission the user has not granted yet. */
    suspend fun needsPermission(host: String): Boolean = !isGranted() && isLocalHost(host)

    @SuppressLint("InlinedApi")
    private fun isGranted(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    private suspend fun isLocalHost(host: String): Boolean = withContext(Dispatchers.IO) {
        // Names on the local network cannot even be resolved without the permission
        if (host.trimEnd('.').endsWith(".local", ignoreCase = true)) return@withContext true
        try {
            InetAddress.getAllByName(host).any { it.isOnLocalNetwork() }
        } catch (_: UnknownHostException) {
            // Left to iperf3 to report
            false
        }
    }

    companion object {
        @SuppressLint("InlinedApi")
        const val PERMISSION = Manifest.permission.ACCESS_LOCAL_NETWORK
    }
}

/** Whether this address belongs to one of the ranges Android treats as the local network. */
internal fun InetAddress.isOnLocalNetwork(): Boolean = when {
    isSiteLocalAddress || isLinkLocalAddress -> true
    this is Inet4Address -> isCarrierGradeNat()
    this is Inet6Address -> isUniqueLocal()
    else -> false
}

/** 100.64.0.0/10 */
private fun Inet4Address.isCarrierGradeNat(): Boolean {
    val (first, second) = address.map { it.toInt() and 0xFF }
    return first == 100 && second in 64..127
}

/** fc00::/7 */
private fun Inet6Address.isUniqueLocal(): Boolean = address[0].toInt() and 0xFE == 0xFC
