package com.coding.iperf3client.ui.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coding.iperf3client.data.SavedServer
import com.coding.iperf3client.data.ServerDao
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ServersViewModel(private val servers: ServerDao) : ViewModel() {
    /** Null until they have been loaded. */
    val savedServers: StateFlow<List<SavedServer>?> =
        servers.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(server: SavedServer) {
        viewModelScope.launch { servers.save(server) }
    }

    fun delete(server: SavedServer) {
        viewModelScope.launch { servers.delete(server.id) }
    }
}
