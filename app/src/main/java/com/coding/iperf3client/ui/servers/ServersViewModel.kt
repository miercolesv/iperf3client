package com.coding.iperf3client.ui.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coding.iperf3client.data.SavedServer
import com.coding.iperf3client.data.ServerDao
import com.coding.iperf3client.network.FoundServer
import com.coding.iperf3client.network.LocalNetworkAccess
import com.coding.iperf3client.network.NoLocalNetworkException
import com.coding.iperf3client.network.ServerFinder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The search for servers on the local network. */
data class ServerSearch(val status: Status = Status.NotStarted, val servers: List<FoundServer> = emptyList()) {
    enum class Status { NotStarted, Searching, Finished, NoNetwork, PermissionDenied }
}

class ServersViewModel(
    private val servers: ServerDao,
    private val finder: ServerFinder,
    private val localNetworkAccess: LocalNetworkAccess,
) : ViewModel() {
    /** Null until they have been loaded. */
    val savedServers: StateFlow<List<SavedServer>?> =
        servers.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _search = MutableStateFlow(ServerSearch())
    val search: StateFlow<ServerSearch> = _search.asStateFlow()

    private var searching: Job? = null

    val canSearch: Boolean get() = localNetworkAccess.isGranted()

    fun save(server: SavedServer) {
        viewModelScope.launch { servers.save(server) }
    }

    fun delete(server: SavedServer) {
        viewModelScope.launch { servers.delete(server.id) }
    }

    /** Looks around once without being asked, unless that would bring up a permission dialog. */
    fun searchFirstTime() {
        if (_search.value.status == ServerSearch.Status.NotStarted && canSearch) startSearch()
    }

    fun startSearch() {
        searching?.cancel()
        _search.value = ServerSearch(ServerSearch.Status.Searching)
        searching = viewModelScope.launch {
            val status = try {
                finder.find().collect { found ->
                    _search.update { search -> search.copy(servers = (search.servers + found).sortedBy { it.host.lastNumber() }) }
                }
                ServerSearch.Status.Finished
            } catch (_: NoLocalNetworkException) {
                ServerSearch.Status.NoNetwork
            }
            _search.update { it.copy(status = status) }
        }
    }

    /** Leaves the network to the test that is about to start. */
    fun stopSearch() {
        if (_search.value.status != ServerSearch.Status.Searching) return
        searching?.cancel()
        _search.update { it.copy(status = ServerSearch.Status.Finished) }
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) startSearch() else _search.value = ServerSearch(ServerSearch.Status.PermissionDenied)
    }

    private fun String.lastNumber() = substringAfterLast('.').toIntOrNull() ?: 0
}
