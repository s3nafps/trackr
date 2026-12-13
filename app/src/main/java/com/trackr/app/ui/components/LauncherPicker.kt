package com.trackr.app.ui.components

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun LauncherPicker() {
    val context = LocalContext.current
    val pm = context.packageManager
    val icons = remember(context) {
        listOf("Classic", "Cinema", "Signal").associateWith { ComponentName(context, "com.trackr.app.${it}Launcher") }
    }
    var active by remember {
        mutableStateOf(icons.entries.firstOrNull {
            pm.getComponentEnabledSetting(it.value) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }?.key ?: "Classic")
    }
    Text("App icon", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        icons.forEach { (label, component) ->
            FilterChip(active == label, {
                if (active != label) {
                    pm.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
                    pm.setComponentEnabledSetting(icons.getValue(active), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                    active = label
                }
            }, { Text(label) })
        }
    }
    Text("Your launcher may take a moment to refresh.", style = MaterialTheme.typography.bodySmall)
}
