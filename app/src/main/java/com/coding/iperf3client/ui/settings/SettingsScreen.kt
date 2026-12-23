package com.coding.iperf3client.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.BuildConfig
import com.coding.iperf3client.R
import com.coding.iperf3client.data.Settings
import com.coding.iperf3client.data.SpeedUnit
import com.coding.iperf3client.data.ThemeMode
import com.coding.iperf3client.ui.components.ButtonOption
import com.coding.iperf3client.ui.components.ConnectedButtonGroup
import com.coding.iperf3client.ui.components.GlassCard
import com.coding.iperf3client.ui.components.ScreenTitle
import com.coding.iperf3client.ui.components.SectionTitle
import com.coding.iperf3client.ui.components.contentColumn
import com.coding.iperf3client.ui.components.edgeFade
import com.coding.iperf3client.ui.theme.Dimens

@Composable
fun SettingsScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    contentPadding: PaddingValues,
    onOpenLicences: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .edgeFade(top = contentPadding.calculateTopPadding() + Dimens.SpaceLarge, bottom = 0.dp)
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .contentColumn(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
    ) {
        ScreenTitle(stringResource(R.string.settings_title))

        SectionTitle(stringResource(R.string.appearance))
        GlassCard(contentPadding = PaddingValues(vertical = Dimens.SpaceLarge), verticalArrangement = Arrangement.Top) {
            ConnectedButtonGroup(
                label = stringResource(R.string.theme),
                options = listOf(
                    ButtonOption(ThemeMode.System, stringResource(R.string.theme_system)),
                    ButtonOption(ThemeMode.Light, stringResource(R.string.theme_light)),
                    ButtonOption(ThemeMode.Dark, stringResource(R.string.theme_dark)),
                ),
                selected = settings.themeMode,
                onSelect = { mode -> onUpdate { it.copy(themeMode = mode) } },
                modifier = Modifier.padding(start = Dimens.SpaceLarge, end = Dimens.SpaceLarge, bottom = Dimens.SpaceSmall),
            )
            SwitchRow(
                title = stringResource(R.string.dynamic_color),
                summary = stringResource(R.string.dynamic_color_summary),
                checked = settings.dynamicColor,
                onCheckedChange = { checked -> onUpdate { it.copy(dynamicColor = checked) } },
            )
            SwitchRow(
                title = stringResource(R.string.pure_black),
                summary = stringResource(R.string.pure_black_summary),
                checked = settings.pureBlack,
                onCheckedChange = { checked -> onUpdate { it.copy(pureBlack = checked) } },
            )
            SwitchRow(
                title = stringResource(R.string.animated_background),
                summary = stringResource(R.string.animated_background_summary),
                checked = settings.animatedBackground,
                onCheckedChange = { checked -> onUpdate { it.copy(animatedBackground = checked) } },
            )
        }

        SectionTitle(stringResource(R.string.measurements))
        GlassCard {
            ConnectedButtonGroup(
                label = stringResource(R.string.speed_unit),
                options = listOf(
                    ButtonOption(SpeedUnit.BitsPerSecond, stringResource(R.string.unit_bits)),
                    ButtonOption(SpeedUnit.BytesPerSecond, stringResource(R.string.unit_bytes)),
                ),
                selected = settings.speedUnit,
                onSelect = { unit -> onUpdate { it.copy(speedUnit = unit) } },
            )
        }

        SectionTitle(stringResource(R.string.about))
        GlassCard(contentPadding = PaddingValues(vertical = Dimens.SpaceSmall), verticalArrangement = Arrangement.Top) {
            TextRow(stringResource(R.string.version), "${BuildConfig.VERSION_NAME} · iperf ${BuildConfig.IPERF_VERSION}")
            Row(
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenLicences).padding(end = Dimens.SpaceLarge),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextRow(
                    title = stringResource(R.string.licences),
                    summary = stringResource(R.string.licences_summary),
                    modifier = Modifier.weight(1f),
                )
                Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, summary: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(end = Dimens.SpaceLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextRow(title, summary, Modifier.weight(1f))
        Switch(
            checked = checked,
            // The whole row takes the tap
            onCheckedChange = null,
            thumbContent = if (checked) {
                { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.padding(4.dp)) }
            } else {
                null
            },
        )
    }
}

@Composable
private fun TextRow(title: String, summary: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = Dimens.SpaceLarge, vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
