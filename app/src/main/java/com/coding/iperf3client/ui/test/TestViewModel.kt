package com.coding.iperf3client.ui.test

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coding.iperf3client.data.SettingsRepository
import com.coding.iperf3client.iperf.SessionState
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.iperf.TestSession
import com.coding.iperf3client.network.AppNetworkAccess
import com.coding.iperf3client.network.LocalNetworkAccess
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Whether the system lets the app reach the server. */
sealed interface NetworkAccess {
    data object Unrestricted : NetworkAccess

    /** The app may not use the network at all. */
    data object AppBlocked : NetworkAccess

    /**
     * The server is on the local network, which takes a permission. The system dialog is up, or
     * about to be, and [config] runs once it is accepted.
     */
    data class LocalNetworkRequested(val config: TestConfig) : NetworkAccess

    data object LocalNetworkDenied : NetworkAccess
}

class TestViewModel(
    private val session: TestSession,
    private val settings: SettingsRepository,
    private val appNetworkAccess: AppNetworkAccess,
    private val localNetworkAccess: LocalNetworkAccess,
) : ViewModel() {
    val sessionState: StateFlow<SessionState> = session.state

    // Snapshot state rather than a flow, as text fields need their edits back in the same frame
    var form by mutableStateOf(TestForm())
        private set

    /** Whether to point out invalid fields, which would be premature before the first try. */
    var showErrors by mutableStateOf(false)
        private set
    var networkAccess by mutableStateOf<NetworkAccess>(NetworkAccess.Unrestricted)
        private set

    /** Set between the tap on start and the test itself, while the host is being looked up. */
    var isPreparing by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val lastConfig = settings.lastConfig() ?: return@launch
            // Unless something was typed in the meantime
            if (form == TestForm()) form = TestForm.from(lastConfig)
        }
    }

    fun edit(form: TestForm) {
        this.form = form
    }

    fun start() {
        showErrors = form.invalidFields.isNotEmpty()
        if (!showErrors) run(form.toConfig())
    }

    fun runAgain(config: TestConfig) {
        form = TestForm.from(config)
        run(config)
    }

    fun stop() = session.stop()

    /** Leaves a result or an error behind and goes back to the setup. */
    fun dismiss() {
        networkAccess = NetworkAccess.Unrestricted
        session.dismiss()
    }

    fun onPermissionResult(granted: Boolean) {
        val requested = networkAccess as? NetworkAccess.LocalNetworkRequested ?: return
        networkAccess = if (granted) NetworkAccess.Unrestricted else NetworkAccess.LocalNetworkDenied
        if (granted) session.start(requested.config)
    }

    private fun run(config: TestConfig) {
        if (isPreparing || sessionState.value is SessionState.Active) return
        dismiss()
        isPreparing = true
        viewModelScope.launch {
            try {
                settings.saveLastConfig(config)
                when {
                    appNetworkAccess.isBlocked() -> networkAccess = NetworkAccess.AppBlocked
                    localNetworkAccess.needsPermission(config.host) ->
                        networkAccess = NetworkAccess.LocalNetworkRequested(config)

                    else -> session.start(config)
                }
            } finally {
                isPreparing = false
            }
        }
    }
}
