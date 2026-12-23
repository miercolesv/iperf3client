package com.coding.iperf3client.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coding.iperf3client.R
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.data.TestResult
import com.coding.iperf3client.iperf.Rate
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.components.ScreenTitle
import com.coding.iperf3client.ui.components.SectionTitle
import com.coding.iperf3client.ui.components.Sparkline
import com.coding.iperf3client.ui.components.contentColumn
import com.coding.iperf3client.ui.components.edgeFade
import com.coding.iperf3client.ui.format.formatSpeed
import com.coding.iperf3client.ui.result.description
import com.coding.iperf3client.ui.result.withoutWarmUp
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.directionColors
import com.coding.iperf3client.ui.theme.tabularNumbers
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    speedUnit: SpeedUnit,
    contentPadding: PaddingValues,
    onOpen: (TestResult) -> Unit,
) {
    val results by viewModel.results.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    UndoSnackbar(viewModel, snackbar)

    Box(Modifier.fillMaxSize()) {
        // Nothing at all while loading, which is over before an indicator could be read
        results?.let { loaded ->
            val byDay = remember(loaded) { loaded.groupBy { it.startedAt().toLocalDate() } }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .edgeFade(top = contentPadding.calculateTopPadding() + Dimens.SpaceLarge, bottom = 0.dp),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
            ) {
                item(key = "title") { ScreenTitle(stringResource(R.string.history_title), Modifier.contentColumn()) }
                if (loaded.isEmpty()) {
                    item(key = "empty") { EmptyHistory(Modifier.contentColumn()) }
                }
                byDay.forEach { (day, resultsOfDay) ->
                    item(key = day.toString()) { SectionTitle(dayLabel(day), Modifier.contentColumn().animateItem()) }
                    items(resultsOfDay, key = { it.id }) { result ->
                        ResultCard(result, speedUnit, onClick = { onOpen(result) }, Modifier.contentColumn().animateItem())
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding())
                .contentColumn(),
        )
    }
}

@Composable
private fun UndoSnackbar(viewModel: HistoryViewModel, snackbar: SnackbarHostState) {
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val message = stringResource(R.string.result_deleted)
    val undo = stringResource(R.string.undo)
    LaunchedEffect(deleted) {
        if (deleted == null) return@LaunchedEffect
        when (snackbar.showSnackbar(message, undo, duration = SnackbarDuration.Long)) {
            SnackbarResult.ActionPerformed -> viewModel.undoDelete()
            SnackbarResult.Dismissed -> viewModel.forgetDeleted()
        }
    }
}

@Composable
private fun EmptyHistory(modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.SpaceExtraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
        ) {
            Icon(
                painterResource(R.drawable.ic_history),
                contentDescription = null,
                Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.history_empty_title), style = MaterialTheme.typography.titleLargeEmphasized)
            Text(
                text = stringResource(R.string.history_empty_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ResultCard(result: TestResult, speedUnit: SpeedUnit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.directionColors
    GlassCard(modifier, onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium)) {
                    result.summary.download?.let {
                        SpeedLabel(it, speedUnit, R.drawable.ic_download, stringResource(R.string.download), colors.download)
                    }
                    result.summary.upload?.let {
                        SpeedLabel(it, speedUnit, R.drawable.ic_upload, stringResource(R.string.upload), colors.upload)
                    }
                }
                Text(
                    text = result.config.host,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${result.startedAt().format(timeFormat)} · ${result.description()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Sparkline(remember(result) { result.samples.withoutWarmUp() }, Modifier.width(72.dp).height(44.dp))
        }
    }
}

@Composable
private fun SpeedLabel(rate: Rate, speedUnit: SpeedUnit, icon: Int, label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceExtraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), label, Modifier.size(18.dp), tint = color)
        Text(
            text = formatSpeed(rate.bitsPerSecond, speedUnit).toString(),
            style = MaterialTheme.typography.titleMediumEmphasized.tabularNumbers(),
            maxLines = 1,
        )
    }
}

@Composable
private fun dayLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> day.format(dayFormat)
    }
}

internal fun TestResult.startedAt(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(startedAtMillis), ZoneId.systemDefault())

private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val dayFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
