package com.coding.iperf3client.ui.servers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coding.iperf3client.R
import com.coding.iperf3client.data.PublicServer
import com.coding.iperf3client.data.SavedServer
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.network.FoundServer
import com.coding.iperf3client.network.LocalNetworkAccess
import com.coding.iperf3client.ui.test.FormField
import com.coding.iperf3client.ui.test.HostAndPortFields
import com.coding.iperf3client.ui.test.TestForm
import com.coding.iperf3client.ui.theme.Dimens

/** The saved servers, to pick one from or to edit, along with those nearby and public ones. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersSheet(
    viewModel: ServersViewModel,
    /** What a new server starts out with, so the one being typed in can be saved right away. */
    draft: SavedServer,
    onPick: (host: String, port: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val servers by viewModel.savedServers.collectAsStateWithLifecycle()
    var edited by remember { mutableStateOf<SavedServer?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        AnimatedContent(edited, label = "sheet") { server ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = Dimens.SpaceLarge, end = Dimens.SpaceLarge, bottom = Dimens.SpaceExtraLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
            ) {
                if (server == null) {
                    ServerList(
                        servers = servers.orEmpty(),
                        onPick = { onPick(it.host, it.port) },
                        onEdit = { edited = it },
                        onToggleFavorite = { viewModel.save(it.copy(isFavorite = !it.isFavorite)) },
                        onAdd = { edited = draft },
                    )
                    FoundServerList(viewModel, onPick = {
                        viewModel.stopSearch()
                        onPick(it.host, TestConfig.DEFAULT_PORT)
                    })
                    PublicServerList(onPick = { onPick(it.host, it.ports.random()) })
                } else {
                    ServerEditor(
                        server = server,
                        onSave = {
                            viewModel.save(it)
                            edited = null
                        },
                        onDelete = {
                            viewModel.delete(server)
                            edited = null
                        },
                        onCancel = { edited = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerList(
    servers: List<SavedServer>,
    onPick: (SavedServer) -> Unit,
    onEdit: (SavedServer) -> Unit,
    onToggleFavorite: (SavedServer) -> Unit,
    onAdd: () -> Unit,
) {
    Text(stringResource(R.string.saved_servers), style = MaterialTheme.typography.headlineSmallEmphasized)
    if (servers.isEmpty()) {
        Text(
            text = stringResource(R.string.no_servers),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            servers.forEachIndexed { index, server ->
                ServerRow(
                    server = server,
                    shape = listItemShape(index, servers.size),
                    onPick = { onPick(server) },
                    onEdit = { onEdit(server) },
                    onToggleFavorite = { onToggleFavorite(server) },
                )
            }
        }
    }
    FilledTonalButton(onAdd, Modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(20.dp))
        Spacer(Modifier.size(Dimens.SpaceSmall))
        Text(stringResource(R.string.add_server))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FoundServerList(viewModel: ServersViewModel, onPick: (FoundServer) -> Unit) {
    val search by viewModel.search.collectAsStateWithLifecycle()
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        viewModel::onPermissionResult,
    )
    LaunchedEffect(viewModel) { viewModel.searchFirstTime() }

    Row(Modifier.padding(top = Dimens.SpaceMedium), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.local_servers),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            Text(
                text = search.message(),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(Modifier.size(Dimens.MinTouchTarget), contentAlignment = Alignment.Center) {
            if (search.status == ServerSearch.Status.Searching) {
                LoadingIndicator()
            } else {
                IconButton(
                    onClick = {
                        if (viewModel.canSearch) viewModel.startSearch() else permission.launch(LocalNetworkAccess.PERMISSION)
                    }
                ) {
                    Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search_local))
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        search.servers.forEachIndexed { index, server ->
            Surface(shape = listItemShape(index, search.servers.size), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                val name = server.name ?: if (server.isRouter) stringResource(R.string.router) else null
                ServerLabel(
                    title = name ?: server.host,
                    details = if (name == null) stringResource(R.string.iperf_server) else server.host,
                    modifier = Modifier.fillMaxWidth().clickable { onPick(server) }.padding(end = Dimens.SpaceLarge),
                )
            }
        }
    }
}

@Composable
private fun ServerSearch.message(): String = when (status) {
    ServerSearch.Status.NotStarted -> stringResource(R.string.search_local_help)
    ServerSearch.Status.Searching -> stringResource(R.string.searching)
    ServerSearch.Status.NoNetwork -> stringResource(R.string.search_no_network)
    ServerSearch.Status.PermissionDenied -> stringResource(R.string.search_no_permission)
    ServerSearch.Status.Finished ->
        if (servers.isEmpty()) stringResource(R.string.search_nothing) else pluralStringResource(R.plurals.servers_found, servers.size, servers.size)
}

@Composable
private fun PublicServerList(onPick: (PublicServer) -> Unit) {
    Column(Modifier.padding(top = Dimens.SpaceMedium)) {
        Text(
            text = stringResource(R.string.public_servers),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
        Text(
            text = stringResource(R.string.public_servers_help),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val servers = PublicServer.all
        servers.forEachIndexed { index, server ->
            Surface(shape = listItemShape(index, servers.size), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                ServerLabel(
                    title = server.location,
                    details = "${server.operator} · ${server.host}",
                    modifier = Modifier.fillMaxWidth().clickable { onPick(server) }.padding(end = Dimens.SpaceLarge),
                )
            }
        }
    }
}

@Composable
private fun ServerLabel(title: String, details: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = Dimens.SpaceLarge, top = Dimens.SpaceMedium, bottom = Dimens.SpaceMedium)) {
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = details,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Rounded on the outside of the list and nearly square between its items. */
private fun listItemShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 20.dp
    val inner = 4.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun ServerRow(
    server: SavedServer,
    shape: RoundedCornerShape,
    onPick: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(Modifier.clickable(onClick = onPick), verticalAlignment = Alignment.CenterVertically) {
            ServerLabel(server.name, "${server.host} · ${server.port}", Modifier.weight(1f))
            IconToggleButton(server.isFavorite, onCheckedChange = { onToggleFavorite() }) {
                Icon(
                    painterResource(if (server.isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star),
                    stringResource(R.string.favorite),
                )
            }
            IconButton(onEdit) { Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_server)) }
        }
    }
}

@Composable
private fun ColumnScope.ServerEditor(
    server: SavedServer,
    onSave: (SavedServer) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val isNew = server.id == 0L
    var name by remember { mutableStateOf(server.name) }
    // Held to the same rules as the server of a test
    var form by remember { mutableStateOf(TestForm(host = server.host, port = server.port.toString())) }
    var showErrors by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(if (isNew) R.string.add_server else R.string.edit_server),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmallEmphasized,
        )
        if (!isNew) {
            IconButton(onDelete) { Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete)) }
        }
    }
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.server_name)) },
        supportingText = { Text(stringResource(R.string.server_name_help)) },
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        singleLine = true,
        shape = Dimens.FieldShape,
    )
    HostAndPortFields(
        host = form.host,
        port = form.port,
        onHostChange = { form = form.copy(host = it) },
        onPortChange = { form = form.copy(port = it) },
        isHostInvalid = showErrors && FormField.Host in form.invalidFields,
        isPortInvalid = showErrors && FormField.Port in form.invalidFields,
    )
    Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall)) {
        TextButton(onCancel) { Text(stringResource(R.string.cancel)) }
        Button(
            onClick = {
                if (form.invalidFields.isNotEmpty()) {
                    showErrors = true
                } else {
                    val host = form.host.trim()
                    onSave(server.copy(name = name.trim().ifEmpty { host }, host = host, port = form.port.toInt()))
                }
            }
        ) {
            Text(stringResource(R.string.save))
        }
    }
}
