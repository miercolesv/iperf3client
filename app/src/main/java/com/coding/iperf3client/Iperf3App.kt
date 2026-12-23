package com.coding.iperf3client

import android.app.Application
import android.content.Context
import com.coding.iperf3client.data.AppDatabase
import com.coding.iperf3client.data.SettingsRepository
import com.coding.iperf3client.iperf.ProcessIperfRunner
import com.coding.iperf3client.iperf.TestSession
import com.coding.iperf3client.network.AppNetworkAccess
import com.coding.iperf3client.network.LocalNetworkAccess
import com.coding.iperf3client.network.ServerFinder
import kotlinx.coroutines.MainScope

class Iperf3App : Application() {
    val container by lazy { AppContainer(this) }
}

/** Everything that lives as long as the app does. */
class AppContainer(context: Context) {
    private val database = AppDatabase.open(context)

    val servers = database.servers()
    val results = database.results()
    val settings = SettingsRepository(context)
    val appNetworkAccess = AppNetworkAccess(context)
    val localNetworkAccess = LocalNetworkAccess(context)
    val serverFinder = ServerFinder(context)
    val session = TestSession(ProcessIperfRunner(context), results, MainScope())
}
