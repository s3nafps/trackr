package com.trackr.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun TrackrProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.outline,
) {
    val progress = androidx.compose.animation.core.animateFloatAsState(fraction.coerceIn(0f, 1f), label = "watched")
    Box(modifier.fillMaxWidth().height(4.dp).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.value).background(color))
    }
}
