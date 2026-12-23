package com.coding.iperf3client.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.coding.iperf3client.ui.theme.Dimens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

data class PillBarItem(
    val label: String,
    @param:DrawableRes val icon: Int,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/** Tabs on a pane of frosted glass that floats over whatever [backdrop] captures. */
@Composable
fun FloatingPillBar(items: List<PillBarItem>, backdrop: HazeState, modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.background
    val tint = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
    val blur = remember(background, tint) {
        HazeBlurStyle {
            blurRadius(24.dp)
            backgroundColor(background)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
        }
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .hazeBlur(HazeInput.Sources(backdrop), blur)
            .border(GlassDefaults.border, CircleShape)
            .padding(Dimens.SpaceSmall)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceExtraSmall),
    ) {
        items.forEach { PillBarTab(it) }
    }
}

@Composable
private fun PillBarTab(item: PillBarItem) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (item.selected) scheme.primaryContainer else Color.Transparent,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "tab container",
    )
    val content by animateColorAsState(
        if (item.selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "tab content",
    )
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .selectable(item.selected, role = Role.Tab, onClick = item.onClick)
            .semantics { contentDescription = item.label }
            .height(Dimens.MinTouchTarget)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(item.icon), contentDescription = null, tint = content)
        AnimatedVisibility(
            visible = item.selected,
            enter = expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
            exit = shrinkHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(),
        ) {
            Text(
                text = item.label,
                // The tab already carries its name, with or without this label
                modifier = Modifier.padding(start = Dimens.SpaceSmall).clearAndSetSemantics {},
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
            )
        }
    }
}
