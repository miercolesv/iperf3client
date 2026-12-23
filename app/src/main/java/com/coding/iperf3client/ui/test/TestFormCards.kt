package com.coding.iperf3client.ui.test

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.R
import com.coding.iperf3client.iperf.Direction
import com.coding.iperf3client.iperf.IpVersion
import com.coding.iperf3client.iperf.Protocol
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.ui.components.ButtonOption
import com.coding.iperf3client.ui.components.ConnectedButtonGroup
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.theme.Dimens

private val durations = listOf(5, 10, 30, 60, 300)
private val streamCounts = listOf(1, 2, 4, 8, 16)
private val warmUps = listOf(0, 1, 2, 5)
private val congestionControls = listOf("cubic", "reno", "bbr")

/** The setup of a test, on three cards from the essential to the obscure. */
@Composable
fun TestFormCards(
    form: TestForm,
    invalidFields: Set<FormField>,
    onEdit: (TestForm) -> Unit,
    onOpenServers: () -> Unit,
) {
    ServerCard(form, invalidFields, onEdit, onOpenServers)
    OptionsCard(form, invalidFields, onEdit)
    AdvancedCard(form, invalidFields, onEdit)
}

@Composable
private fun ServerCard(
    form: TestForm,
    invalidFields: Set<FormField>,
    onEdit: (TestForm) -> Unit,
    onOpenServers: () -> Unit,
) {
    GlassCard {
        HostAndPortFields(
            host = form.host,
            port = form.port,
            onHostChange = { onEdit(form.copy(host = it)) },
            onPortChange = { onEdit(form.copy(port = it)) },
            isHostInvalid = FormField.Host in invalidFields,
            isPortInvalid = FormField.Port in invalidFields,
            hostTrailingIcon = {
                IconButton(onOpenServers) {
                    Icon(painterResource(R.drawable.ic_server), stringResource(R.string.saved_servers))
                }
            },
        )
    }
}

@Composable
fun HostAndPortFields(
    host: String,
    port: String,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    isHostInvalid: Boolean,
    isPortInvalid: Boolean,
    hostTrailingIcon: @Composable (() -> Unit)? = null,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall)) {
        OutlinedTextField(
            value = host,
            onValueChange = onHostChange,
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.server)) },
            placeholder = { Text(stringResource(R.string.server_placeholder), maxLines = 1) },
            trailingIcon = hostTrailingIcon,
            supportingText = if (isHostInvalid) {
                { Text(stringResource(R.string.server_error)) }
            } else {
                null
            },
            isError = isHostInvalid,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
            ),
            singleLine = true,
            shape = Dimens.FieldShape,
        )
        OutlinedTextField(
            value = port,
            onValueChange = { onPortChange(it.filter(Char::isDigit).take(5)) },
            modifier = Modifier.width(92.dp),
            label = { Text(stringResource(R.string.port)) },
            isError = isPortInvalid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            singleLine = true,
            shape = Dimens.FieldShape,
        )
    }
}

@Composable
private fun OptionsCard(form: TestForm, invalidFields: Set<FormField>, onEdit: (TestForm) -> Unit) {
    GlassCard {
        ConnectedButtonGroup(
            label = stringResource(R.string.direction),
            options = listOf(
                ButtonOption(Direction.Download, stringResource(R.string.download), R.drawable.ic_download),
                ButtonOption(Direction.Upload, stringResource(R.string.upload), R.drawable.ic_upload),
                ButtonOption(Direction.Bidirectional, stringResource(R.string.both_directions), R.drawable.ic_bidirectional),
            ),
            selected = form.direction,
            onSelect = { onEdit(form.copy(direction = it)) },
        )
        ConnectedButtonGroup(
            label = stringResource(R.string.protocol),
            options = listOf(
                ButtonOption(Protocol.Tcp, stringResource(R.string.tcp)),
                ButtonOption(Protocol.Udp, stringResource(R.string.udp)),
            ),
            selected = form.protocol,
            onSelect = { onEdit(form.copy(protocol = it)) },
        )
        if (form.protocol == Protocol.Udp) {
            NumberField(
                value = form.udpBitrateMbps,
                onValueChange = { onEdit(form.copy(udpBitrateMbps = it)) },
                label = stringResource(R.string.udp_bitrate),
                unit = "Mbit/s",
                range = TestConfig.UNLIMITED_BITRATE..TestForm.MAX_BITRATE_MBPS,
                isInvalid = FormField.UdpBitrate in invalidFields,
                help = stringResource(R.string.udp_bitrate_help),
            )
        }
        ConnectedButtonGroup(
            label = stringResource(R.string.duration),
            options = durations.map { ButtonOption(it, durationLabel(it)) },
            selected = form.durationSeconds,
            onSelect = { onEdit(form.copy(durationSeconds = it)) },
        )
        ConnectedButtonGroup(
            label = stringResource(R.string.parallel_streams),
            options = streamCounts.map { ButtonOption(it, it.toString()) },
            selected = form.streams,
            onSelect = { onEdit(form.copy(streams = it)) },
        )
    }
}

@Composable
private fun durationLabel(seconds: Int): String =
    if (seconds <= 60) stringResource(R.string.seconds_value, seconds)
    else stringResource(R.string.minutes_value, seconds / 60)

@Composable
private fun AdvancedCard(form: TestForm, invalidFields: Set<FormField>, onEdit: (TestForm) -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    // An error the user cannot see would leave them guessing
    val hasHiddenError = invalidFields.any { it == FormField.Window || it == FormField.SegmentSize }
    val isOpen = isExpanded || hasHiddenError
    val arrowRotation by animateFloatAsState(
        if (isOpen) 180f else 0f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "arrow",
    )

    GlassCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { isExpanded = !isOpen }
                .padding(Dimens.SpaceLarge),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceLarge),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_tune), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.advanced), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.advanced_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(painterResource(R.drawable.ic_expand), contentDescription = null, Modifier.rotate(arrowRotation))
        }
        AnimatedVisibility(isOpen) {
            Column(
                modifier = Modifier.padding(start = Dimens.SpaceLarge, end = Dimens.SpaceLarge, bottom = Dimens.SpaceLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
            ) {
                AdvancedOptions(form, invalidFields, onEdit)
            }
        }
    }
}

@Composable
private fun AdvancedOptions(form: TestForm, invalidFields: Set<FormField>, onEdit: (TestForm) -> Unit) {
    NumberField(
        value = form.windowKilobytes,
        onValueChange = { onEdit(form.copy(windowKilobytes = it)) },
        label = stringResource(R.string.window_size),
        unit = "KB",
        range = 1..TestConfig.MAX_WINDOW_KILOBYTES,
        isInvalid = FormField.Window in invalidFields,
    )
    if (form.protocol == Protocol.Tcp) {
        NumberField(
            value = form.segmentSize,
            onValueChange = { onEdit(form.copy(segmentSize = it)) },
            label = stringResource(R.string.segment_size),
            unit = "B",
            range = TestForm.MIN_SEGMENT_SIZE..TestConfig.MAX_SEGMENT_SIZE,
            isInvalid = FormField.SegmentSize in invalidFields,
        )
        ConnectedButtonGroup(
            label = stringResource(R.string.congestion_control),
            options = listOf(ButtonOption<String?>(null, stringResource(R.string.system_default))) +
                congestionControls.map { ButtonOption(it, it) },
            selected = form.congestionControl,
            onSelect = { onEdit(form.copy(congestionControl = it)) },
        )
    }
    ConnectedButtonGroup(
        label = stringResource(R.string.warm_up),
        options = warmUps.map {
            ButtonOption(it, if (it == 0) stringResource(R.string.none) else stringResource(R.string.seconds_value, it))
        },
        selected = form.omitSeconds,
        onSelect = { onEdit(form.copy(omitSeconds = it)) },
    )
    ConnectedButtonGroup(
        label = stringResource(R.string.ip_version),
        options = listOf(
            ButtonOption(IpVersion.Any, stringResource(R.string.any)),
            ButtonOption(IpVersion.V4, stringResource(R.string.ipv4)),
            ButtonOption(IpVersion.V6, stringResource(R.string.ipv6)),
        ),
        selected = form.ipVersion,
        onSelect = { onEdit(form.copy(ipVersion = it)) },
    )
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    range: IntRange,
    isInvalid: Boolean,
    help: String? = null,
) {
    val supportingText = if (isInvalid) {
        stringResource(R.string.range_error, range.first.toString(), range.last.toString())
    } else {
        help
    }
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(6)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(stringResource(R.string.automatic)) },
        suffix = { Text(unit) },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isInvalid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
        shape = Dimens.FieldShape,
    )
}
