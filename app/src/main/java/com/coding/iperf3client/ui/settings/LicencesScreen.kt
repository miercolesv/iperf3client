package com.coding.iperf3client.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.BuildConfig
import com.coding.iperf3client.R
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.components.ScreenTitle
import com.coding.iperf3client.ui.components.contentColumn
import com.coding.iperf3client.ui.components.edgeFade
import com.coding.iperf3client.ui.theme.Dimens

private val apacheLicensed = listOf(
    "AndroidX and Jetpack Compose",
    "Haze",
    "Kotlin, kotlinx.coroutines and kotlinx.serialization",
    "Material Symbols",
)

@Composable
fun LicencesScreen(contentPadding: PaddingValues, onBack: () -> Unit) {
    val resources = LocalResources.current
    val iperfLicence = remember {
        resources.openRawResource(R.raw.iperf_licence).bufferedReader().use { it.readText() }.trim()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .edgeFade(top = contentPadding.calculateTopPadding() + Dimens.SpaceLarge, bottom = 0.dp)
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .contentColumn(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
    ) {
        ScreenTitle(stringResource(R.string.licences), onBack = onBack)
        GlassCard {
            Text(stringResource(R.string.licences_apache), style = MaterialTheme.typography.titleMedium)
            apacheLicensed.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
        GlassCard {
            Text("iperf ${BuildConfig.IPERF_VERSION}", style = MaterialTheme.typography.titleMedium)
            Text(iperfLicence, style = MaterialTheme.typography.bodySmall)
        }
    }
}
