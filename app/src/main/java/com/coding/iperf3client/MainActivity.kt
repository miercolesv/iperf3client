package com.coding.iperf3client

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.coding.iperf3client.ui.history.HistoryViewModel
import com.coding.iperf3client.ui.navigation.AppNavigation
import com.coding.iperf3client.ui.navigation.AppViewModels
import com.coding.iperf3client.ui.servers.ServersViewModel
import com.coding.iperf3client.ui.settings.SettingsViewModel
import com.coding.iperf3client.ui.test.TestViewModel
import com.coding.iperf3client.ui.theme.Iperf3ClientTheme
import com.coding.iperf3client.ui.theme.isDarkTheme

class MainActivity : ComponentActivity() {
    private val factory by lazy {
        val container = (application as Iperf3App).container
        viewModelFactory {
            initializer {
                TestViewModel(
                    container.session,
                    container.settings,
                    container.appNetworkAccess,
                    container.localNetworkAccess,
                )
            }
            initializer { ServersViewModel(container.servers, container.serverFinder, container.localNetworkAccess) }
            initializer { HistoryViewModel(container.results) }
            initializer { SettingsViewModel(container.settings) }
        }
    }
    private val test: TestViewModel by viewModels { factory }
    private val servers: ServersViewModel by viewModels { factory }
    private val history: HistoryViewModel by viewModels { factory }
    private val settings: SettingsViewModel by viewModels { factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModels = AppViewModels(test, servers, history, settings)
        setContent {
            val loaded by settings.settings.collectAsStateWithLifecycle()
            // Drawing before the settings are in would flash the wrong theme
            val current = loaded ?: return@setContent
            val dark = current.isDarkTheme()
            LaunchedEffect(dark) {
                // The app's theme can differ from the system's, which the bars would follow otherwise
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            Iperf3ClientTheme(current) { AppNavigation(current, viewModels) }
        }
    }
}
