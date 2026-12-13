package com.trackr.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.trackr.app.ui.theme.LocalDesign
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val PressMs = 160

/** Short press: the card or row eases down slightly and loses a little opacity. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Modifier.trackrPressClick(onClick: () -> Unit, onClickLabel: String? = null, hold: (() -> Unit)? = null): Modifier {
    val haptics = LocalHapticFeedback.current
    val enabled = LocalDesign.current.haptics
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(PressMs), label = "pressScale")
    val alpha by animateFloatAsState(if (pressed) 0.72f else 1f, tween(PressMs), label = "pressAlpha")
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }.combinedClickable(
        interactionSource = interaction,
        indication = null,
        onClickLabel = onClickLabel,
        onLongClickLabel = if (hold != null) "Rate or update tracking" else null,
        onLongClick = hold?.let { action -> {
            if (enabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            action()
        } },
        onClick = onClick,
    )
}
