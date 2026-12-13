package com.trackr.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trackr.app.ui.theme.*

@Composable
fun DisplayControls() {
    val design = LocalDesign.current
    val update = LocalUpdateDesign.current
    Column {
        if (LocalAppStyle.current == AppStyle.SIGNAL) {
            Text("Signal accent", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Accent.entries.forEach { a ->
                    FilterChip(design.accent == a, { update(design.copy(accent = a)) }, { Text(a.name) },
                        leadingIcon = { Box(Modifier.size(12.dp).background(a.bright, MaterialTheme.shapes.small)) })
                }
            }
        }
        Toggle("AMOLED black in dark mode", design.black) { update(design.copy(black = it)) }
        Toggle("Compact spacing", design.compact) { update(design.copy(compact = it)) }
        Toggle("Haptic feedback", design.haptics) { update(design.copy(haptics = it)) }
        LauncherPicker()
    }
}

@Composable
private fun Toggle(title: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(value, change)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArrangeHome(close: () -> Unit) {
    val design = LocalDesign.current
    val update = LocalUpdateDesign.current
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            Text("Customize Home", style = MaterialTheme.typography.headlineSmall)
            Text("Use the arrows to move a section, or uncheck it to hide it.", style = MaterialTheme.typography.bodySmall)
            val order = design.shelves
            order.forEachIndexed { i, shelf ->
                val visible = shelf !in design.hidden
                fun move(to: Int) {
                    update(design.copy(order = order.toMutableList().apply { add(to, removeAt(i)) }))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(visible, { show ->
                        update(design.copy(hidden = if (show) design.hidden - shelf else design.hidden + shelf))
                    }, enabled = !visible || order.count { it !in design.hidden } > 1)
                    Text(shelf.label, Modifier.weight(1f))
                    IconButton({ move(i - 1) }, enabled = i > 0) { Icon(Icons.Default.KeyboardArrowUp, "Move ${shelf.label} up") }
                    IconButton({ move(i + 1) }, enabled = i < order.lastIndex) { Icon(Icons.Default.KeyboardArrowDown, "Move ${shelf.label} down") }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ update(design.copy(order = Shelf.entries.toList(), hidden = emptySet())) }) { Text("Reset Home") }
                Button(close) { Text("Done") }
            }
        }
    }
}
