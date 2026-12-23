package com.coding.iperf3client.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coding.iperf3client.R
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.data.TestResult
import com.coding.iperf3client.iperf.IntervalSample
import com.coding.iperf3client.iperf.TestConfig
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.components.ScreenTitle
import com.coding.iperf3client.ui.components.contentColumn
import com.coding.iperf3client.ui.components.edgeFade
import com.coding.iperf3client.ui.format.formatDecimal
import com.coding.iperf3client.ui.format.formatSpeed
import com.coding.iperf3client.ui.result.ResultContent
import com.coding.iperf3client.ui.result.description
import com.coding.iperf3client.ui.result.withoutWarmUp
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.tabularNumbers
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A result from the history in full. */
@Composable
fun ResultScreen(
    resultId: Long,
    viewModel: HistoryViewModel,
    speedUnit: SpeedUnit,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onRunAgain: (TestConfig) -> Unit,
) {
    val current by remember(resultId) { viewModel.result(resultId) }.collectAsStateWithLifecycle(null)
    val result = current ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .edgeFade(top = contentPadding.calculateTopPadding() + Dimens.SpaceLarge, bottom = 0.dp)
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .contentColumn(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
    ) {
        ScreenTitle(result.config.host, onBack = onBack) {
            IconButton(
                onClick = {
                    viewModel.delete(result)
                    onBack()
                }
            ) {
                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete))
            }
        }
        ResultFacts(result)
        ResultContent(result, speedUnit)
        IntervalsCard(remember(result) { result.samples.withoutWarmUp() }, speedUnit)
        Button(onClick = { onRunAgain(result.config) }, Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_retry), contentDescription = null, Modifier.size(20.dp))
            Spacer(Modifier.size(Dimens.SpaceSmall))
            Text(stringResource(R.string.run_again))
        }
    }
}

@Composable
private fun ResultFacts(result: TestResult) {
    Column(Modifier.padding(horizontal = Dimens.SpaceSmall)) {
        Text(result.startedAt().format(dateTimeFormat), style = MaterialTheme.typography.titleMedium)
        Text(
            text = result.description(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val dateTimeFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

/** The figures behind the chart, for those who want them exactly or cannot see it. */
@Composable
private fun IntervalsCard(samples: List<IntervalSample>, speedUnit: SpeedUnit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val hasDownload = samples.any { it.download != null }
    val hasUpload = samples.any { it.upload != null }

    GlassCard(contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.Top) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { isOpen = !isOpen }
                .padding(Dimens.SpaceLarge),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.intervals), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(painterResource(R.drawable.ic_expand), contentDescription = null, Modifier.rotate(if (isOpen) 180f else 0f))
        }
        AnimatedVisibility(isOpen) {
            Column(
                modifier = Modifier.padding(start = Dimens.SpaceLarge, end = Dimens.SpaceLarge, bottom = Dimens.SpaceLarge),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceExtraSmall),
            ) {
                IntervalRow(
                    listOfNotNull(
                        stringResource(R.string.time),
                        if (hasDownload) stringResource(R.string.download) else null,
                        if (hasUpload) stringResource(R.string.upload) else null,
                    ),
                    isHeader = true,
                )
                samples.forEach { sample ->
                    IntervalRow(
                        listOfNotNull(
                            stringResource(
                                R.string.time_range,
                                formatDecimal(sample.startSeconds, 1),
                                formatDecimal(sample.endSeconds, 1),
                            ),
                            sample.download?.let { formatSpeed(it.bitsPerSecond, speedUnit).toString() },
                            sample.upload?.let { formatSpeed(it.bitsPerSecond, speedUnit).toString() },
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun IntervalRow(cells: List<String>, isHeader: Boolean = false) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        cells.forEachIndexed { index, cell ->
            Text(
                text = cell,
                modifier = Modifier.weight(1f),
                style = if (isHeader) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.bodyMedium.tabularNumbers()
                },
                color = if (isHeader) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
            )
        }
    }
}
