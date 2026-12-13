package com.trackr.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.LocalAppStyle
import com.trackr.app.ui.theme.TrackrTheme

@Composable
internal fun StylePicker(onSelect: (AppStyle) -> Unit) {
    val current = LocalAppStyle.current
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppStyle.entries.forEach { style ->
            val selected = current == style
            val signal = style == AppStyle.SIGNAL
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .background(if (selected) colors.primaryContainer else colors.surfaceContainer)
                    .border(1.dp, if (selected) colors.primary else colors.outline, shape)
                    .selectable(selected, role = Role.RadioButton) { onSelect(style) }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackrTheme(style = style, design = com.trackr.app.ui.theme.LocalDesign.current) {
                    val palette = MaterialTheme.colorScheme
                    val backdrop = if (signal) listOf(palette.primary, palette.primary)
                    else listOf(Color(0xFF803311), palette.background)
                    Box(
                        Modifier.width(84.dp).height(66.dp).clip(MaterialTheme.shapes.small)
                            .background(Brush.verticalGradient(backdrop)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (signal) "TRACKR" else "Trackr",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (signal) palette.onPrimary else palette.primary,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (signal) "Signal" else "Cinema", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (signal) "Bold type, tickets and numbered episodes" else "Warm tones, wide artwork and poster shelves",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    )
                }
                RadioButton(selected = selected, onClick = null)
            }
        }
    }
}
