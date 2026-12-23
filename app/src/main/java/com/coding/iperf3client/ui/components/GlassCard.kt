package com.coding.iperf3client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.coding.iperf3client.ui.theme.Dimens
import com.coding.iperf3client.ui.theme.isDark

object GlassDefaults {
    /** See-through enough for the background to shine through, opaque enough to read text on. */
    val containerColor: Color
        @Composable get() = if (MaterialTheme.isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f)
        }

    /** An edge lit from above, as a pane of glass would be. */
    val border: BorderStroke
        @Composable get() {
            val light = if (MaterialTheme.isDark) Color.White.copy(alpha = 0.16f) else Color.White
            val shade = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (MaterialTheme.isDark) 0.25f else 0.6f)
            return BorderStroke(Dimens.HairlineWidth, Brush.verticalGradient(listOf(light, shade)))
        }
}

/** The translucent card all content sits on. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = GlassDefaults.containerColor,
    contentPadding: PaddingValues = PaddingValues(Dimens.SpaceLarge),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Dimens.SpaceMedium),
    content: @Composable ColumnScope.() -> Unit,
) {
    val body = @Composable {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
    val contentColor = MaterialTheme.colorScheme.onSurface
    val border = GlassDefaults.border
    if (onClick == null) {
        Surface(modifier, Dimens.CardShape, containerColor, contentColor, border = border, content = body)
    } else {
        Surface(onClick, modifier, shape = Dimens.CardShape, color = containerColor, contentColor = contentColor, border = border, content = body)
    }
}
