package com.coding.iperf3client.ui.test

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coding.iperf3client.R
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.iperf.Direction
import com.coding.iperf3client.iperf.IntervalSample
import com.coding.iperf3client.iperf.IperfError
import com.coding.iperf3client.iperf.Rate
import com.coding.iperf3client.iperf.SessionState
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.network.LocalNetworkAccess
import com.coding.iperf3client.ui.components.GaugeReading
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.components.ScreenTitle
import com.coding.iperf3client.ui.components.SpeedGauge
import com.coding.iperf3client.ui.components.Stat
import com.coding.iperf3client.ui.components.StatGrid
import com.coding.iperf3client.ui.components.ThroughputChart
import com.coding.iperf3client.ui.components.contentColumn
import com.coding.iperf3client.ui.components.edgeFade
import com.coding.iperf3client.ui.components.isWindowShort
import com.coding.iperf3client.ui.format.Measurement
import com.coding.iperf3client.ui.format.formatBytes
import com.coding.iperf3client.ui.format.formatSpeed
import com.coding.iperf3client.ui.result.ResultContent
import com.coding.iperf3client.ui.result.description
import com.coding.iperf3client.ui.result.withoutWarmUp
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.directionColors
import kotlin.math.ceil

/** What the screen is showing, which is what its transitions run between. */
private enum class Stage { Setup, Running, Result }

@Composable
fun TestScreen(
    viewModel: TestViewModel,
    speedUnit: SpeedUnit,
    contentPadding: PaddingValues,
    onOpenServers: () -> Unit,
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    LocalNetworkPermissionRequest(viewModel)
    // Or the keyboard would come back once a sheet or a dialog closes
    val focusManager = LocalFocusManager.current

    val layoutDirection = LocalLayoutDirection.current
    // A short window has no height to spare for the button, which moves beside the tabs instead
    val isShort = isWindowShort()
    val buttonBottom = if (isShort) {
        WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + Dimens.SpaceSmall
    } else {
        contentPadding.calculateBottomPadding()
    }
    val coveredBottom = maxOf(contentPadding.calculateBottomPadding(), buttonBottom + ActionButtonHeight)
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = session,
            contentKey = { it.stage },
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut() },
            label = "stage",
        ) { state ->
            Column(
                Modifier
                    .fillMaxSize()
                    .edgeFade(
                        top = contentPadding.calculateTopPadding() + Dimens.SpaceLarge,
                        // Gone by the time it would show between the button and the bar below it
                        bottom = coveredBottom,
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = contentPadding.calculateStartPadding(layoutDirection),
                        top = contentPadding.calculateTopPadding(),
                        end = contentPadding.calculateEndPadding(layoutDirection),
                        bottom = coveredBottom + Dimens.SpaceExtraLarge,
                    )
                    .contentColumn(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
            ) {
                when (state) {
                    is SessionState.Active -> RunningTest(state, speedUnit, sideBySide = isShort)
                    is SessionState.Completed -> FinishedTest(state, speedUnit, onDismiss = viewModel::dismiss)
                    SessionState.Idle, is SessionState.Failed -> TestSetup(
                        viewModel = viewModel,
                        error = (state as? SessionState.Failed)?.error,
                        onOpenServers = {
                            focusManager.clearFocus()
                            onOpenServers()
                        },
                    )
                }
            }
        }
        ActionButton(
            isRunning = session is SessionState.Active,
            enabled = !viewModel.isPreparing &&
                (session as? SessionState.Active)?.phase != SessionState.Phase.Stopping,
            label = when (session) {
                is SessionState.Active -> stringResource(R.string.stop_test)
                is SessionState.Completed -> stringResource(R.string.run_again)
                else -> stringResource(R.string.start_test)
            },
            onClick = {
                focusManager.clearFocus()
                when (val current = session) {
                    is SessionState.Active -> viewModel.stop()
                    is SessionState.Completed -> viewModel.runAgain(current.result.config)
                    else -> viewModel.start()
                }
            },
            modifier = Modifier
                .align(if (isShort) Alignment.BottomEnd else Alignment.BottomCenter)
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    end = contentPadding.calculateEndPadding(layoutDirection),
                    bottom = buttonBottom,
                )
                .then(if (isShort) Modifier else Modifier.contentColumn()),
        )
    }
}

private val SessionState.stage: Stage
    get() = when (this) {
        SessionState.Idle, is SessionState.Failed -> Stage.Setup
        is SessionState.Active -> Stage.Running
        is SessionState.Completed -> Stage.Result
    }

@Composable
private fun LocalNetworkPermissionRequest(viewModel: TestViewModel) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        viewModel::onPermissionResult,
    )
    val isRequested = viewModel.networkAccess is NetworkAccess.LocalNetworkRequested
    LaunchedEffect(isRequested) {
        if (isRequested) launcher.launch(LocalNetworkAccess.PERMISSION)
    }
}

@Composable
private fun TestSetup(viewModel: TestViewModel, error: IperfError?, onOpenServers: () -> Unit) {
    ScreenTitle(stringResource(R.string.test_title))
    val isAppBlocked = viewModel.networkAccess == NetworkAccess.AppBlocked
    val isLocalNetworkBlocked =
        viewModel.networkAccess == NetworkAccess.LocalNetworkDenied || error == IperfError.LocalNetworkBlocked
    when {
        isAppBlocked -> SettingsCard(
            title = stringResource(R.string.app_blocked_title),
            text = stringResource(R.string.app_blocked_explanation),
            onDismiss = viewModel::dismiss,
        )

        isLocalNetworkBlocked -> SettingsCard(
            title = stringResource(R.string.permission_title),
            text = stringResource(R.string.permission_explanation),
            onDismiss = viewModel::dismiss,
        )

        error != null -> MessageCard(stringResource(R.string.error_title), error.message(), onDismiss = viewModel::dismiss)
    }
    TestFormCards(
        form = viewModel.form,
        invalidFields = if (viewModel.showErrors) viewModel.form.invalidFields else emptySet(),
        onEdit = viewModel::edit,
        onOpenServers = onOpenServers,
    )
}

/** A problem that only the user can solve, on the page of this app in the system settings. */
@Composable
private fun SettingsCard(title: String, text: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    MessageCard(title, text, onDismiss) {
        TextButton(
            onClick = {
                val appDetails = Uri.fromParts("package", context.packageName, null)
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appDetails))
            },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(stringResource(R.string.open_settings))
        }
    }
}

@Composable
private fun MessageCard(
    title: String,
    text: String,
    onDismiss: () -> Unit,
    action: @Composable ColumnScope.() -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        containerColor = scheme.errorContainer.copy(alpha = 0.85f),
        contentPadding = PaddingValues(start = Dimens.SpaceLarge, top = Dimens.SpaceSmall, end = Dimens.SpaceSmall, bottom = Dimens.SpaceLarge),
        verticalArrangement = Arrangement.Top,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_error), contentDescription = null, tint = scheme.onErrorContainer)
            Text(
                text = title,
                modifier = Modifier.weight(1f).padding(start = Dimens.SpaceMedium),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = scheme.onErrorContainer,
            )
            IconButton(onDismiss) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close), tint = scheme.onErrorContainer)
            }
        }
        Text(
            text = text,
            modifier = Modifier.padding(end = Dimens.SpaceSmall),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onErrorContainer,
        )
        action()
    }
}

@Composable
private fun IperfError.message(): String = when (this) {
    IperfError.ServerBusy -> stringResource(R.string.error_server_busy)
    IperfError.ConnectionRefused -> stringResource(R.string.error_connection_refused)
    IperfError.UnknownHost -> stringResource(R.string.error_unknown_host)
    IperfError.TimedOut -> stringResource(R.string.error_timed_out)
    IperfError.NetworkUnreachable -> stringResource(R.string.error_network_unreachable)
    IperfError.ConnectionLost -> stringResource(R.string.error_connection_lost)
    IperfError.LocalNetworkBlocked -> stringResource(R.string.permission_explanation)
    IperfError.UnsupportedCongestionControl -> stringResource(R.string.error_congestion)
    is IperfError.Other -> message.ifBlank { stringResource(R.string.error_unexpected) }
}

@Composable
private fun RunningTest(state: SessionState.Active, speedUnit: SpeedUnit, sideBySide: Boolean) {
    val samples = state.samples.withoutWarmUp()
    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceExtraLarge)) {
            Box(Modifier.padding(top = Dimens.SpaceLarge)) {
                RunningGauge(state, samples, speedUnit, diameter = 240.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium)) {
                RunningHeader(state.config)
                RunningChart(state, samples, speedUnit)
            }
        }
    } else {
        RunningHeader(state.config)
        Box(Modifier.fillMaxWidth().padding(vertical = Dimens.SpaceLarge), contentAlignment = Alignment.Center) {
            RunningGauge(state, samples, speedUnit, diameter = 280.dp)
        }
        RunningChart(state, samples, speedUnit)
    }
}

@Composable
private fun RunningHeader(config: TestConfig) {
    ScreenTitle(config.host, Modifier.keepScreenOn())
    Text(
        text = config.description(),
        modifier = Modifier.padding(horizontal = Dimens.SpaceSmall),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RunningGauge(state: SessionState.Active, samples: List<IntervalSample>, speedUnit: SpeedUnit, diameter: Dp) {
    val elapsed = samples.lastOrNull()?.endSeconds ?: 0.0
    SpeedGauge(
        reading = gaugeReading(state.turn, state.samples.lastOrNull()),
        progress = (elapsed / state.config.totalSeconds).toFloat(),
        speedUnit = speedUnit,
        status = statusText(state, elapsed),
        diameter = diameter,
    )
}

@Composable
private fun RunningChart(state: SessionState.Active, samples: List<IntervalSample>, speedUnit: SpeedUnit) {
    if (samples.isNotEmpty()) {
        GlassCard {
            ThroughputChart(
                samples = samples,
                durationSeconds = state.config.totalSeconds.toDouble(),
                speedUnit = speedUnit,
                // Rests between two turns, until the next one has something to show
                isWaving = state.phase == SessionState.Phase.Running && samples.last().rate(state.turn) != null,
            )
            StatGrid(runningStats(state.config, samples, speedUnit))
        }
    }
}

@Composable
private fun gaugeReading(direction: Direction, latest: IntervalSample?): GaugeReading {
    val colors = MaterialTheme.directionColors
    val speed = latest?.rate(direction)?.bitsPerSecond ?: 0.0
    return if (direction == Direction.Upload) {
        GaugeReading(stringResource(R.string.upload), R.drawable.ic_upload, colors.upload, speed)
    } else {
        GaugeReading(stringResource(R.string.download), R.drawable.ic_download, colors.download, speed)
    }
}

private fun IntervalSample.rate(direction: Direction): Rate? = if (direction == Direction.Upload) upload else download

/** Every turn starts with a warm-up of its own, if there is one at all. */
private val SessionState.Active.isWarmingUp: Boolean
    get() = config.omitSeconds > 0 && samples.lastOrNull { it.rate(turn) != null }?.omitted != false

@Composable
private fun statusText(state: SessionState.Active, elapsed: Double): String = when {
    state.phase == SessionState.Phase.Stopping -> stringResource(R.string.stopping)
    state.phase == SessionState.Phase.Connecting -> stringResource(R.string.connecting)
    state.isWarmingUp -> stringResource(R.string.warming_up)
    else -> {
        val left = ceil(state.config.totalSeconds - elapsed).toInt()
        if (left > 0) stringResource(R.string.time_left, left) else stringResource(R.string.finishing)
    }
}

/** The average so far, for each direction if there are two. */
@Composable
private fun runningStats(config: TestConfig, samples: List<IntervalSample>, speedUnit: SpeedUnit): List<Stat> {
    if (config.direction == Direction.Bidirectional) {
        val none = Measurement("–", "")
        val download = samples.averageOf(IntervalSample::download)?.let { formatSpeed(it, speedUnit) }
        val upload = samples.averageOf(IntervalSample::upload)?.let { formatSpeed(it, speedUnit) }
        return listOf(
            Stat(stringResource(R.string.average_of, stringResource(R.string.download)), download ?: none),
            Stat(stringResource(R.string.average_of, stringResource(R.string.upload)), upload ?: none),
        )
    }
    val rateOf: (IntervalSample) -> Rate? = { it.rate(config.direction) }
    return listOf(
        Stat(stringResource(R.string.average), formatSpeed(samples.averageOf(rateOf) ?: 0.0, speedUnit)),
        Stat(stringResource(R.string.transferred), formatBytes(samples.sumOf { rateOf(it)?.bytes ?: 0 })),
    )
}

/** In bits per second, or null when none of these samples are about this direction. */
private fun List<IntervalSample>.averageOf(rateOf: (IntervalSample) -> Rate?): Double? {
    val measured = filter { rateOf(it) != null }
    val seconds = measured.sumOf { it.endSeconds - it.startSeconds }
    return if (seconds > 0) measured.sumOf { rateOf(it)?.bytes ?: 0 } * 8 / seconds else null
}

@Composable
private fun FinishedTest(state: SessionState.Completed, speedUnit: SpeedUnit, onDismiss: () -> Unit) {
    val result = state.result
    ScreenTitle(stringResource(if (result.stoppedEarly) R.string.stopped_early else R.string.result_title)) {
        TextButton(onDismiss) { Text(stringResource(R.string.new_test)) }
    }
    Column(Modifier.padding(horizontal = Dimens.SpaceSmall)) {
        Text(result.config.host, style = MaterialTheme.typography.titleMedium)
        Text(
            text = result.config.description(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    ResultContent(result, speedUnit)
}

private val ActionButtonHeight = 64.dp

/** Starts and stops the test, and changes color and shape with what it is about to do. */
@Composable
private fun ActionButton(
    isRunning: Boolean,
    enabled: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (isRunning) scheme.errorContainer else scheme.primary,
        motion.defaultEffectsSpec(),
        label = "container",
    )
    val content by animateColorAsState(
        if (isRunning) scheme.onErrorContainer else scheme.onPrimary,
        motion.defaultEffectsSpec(),
        label = "content",
    )
    val corner by animateDpAsState(
        if (isRunning) 20.dp else ActionButtonHeight / 2,
        motion.defaultSpatialSpec(),
        label = "corner",
    )
    Button(
        onClick = onClick,
        modifier = modifier.height(ActionButtonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = scheme.surfaceContainerHighest,
        ),
    ) {
        AnimatedContent(
            targetState = isRunning to label,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
            label = "action",
        ) { (running, text) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(if (running) R.drawable.ic_stop else R.drawable.ic_play), contentDescription = null)
                Spacer(Modifier.size(Dimens.SpaceSmall))
                Text(text, style = MaterialTheme.typography.titleMediumEmphasized)
            }
        }
    }
}
