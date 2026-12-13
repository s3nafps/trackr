package com.trackr.app.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.ui.theme.LocalDesign
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Only offer undo for the latest tap, even when logging several episodes quickly. */
@Composable
fun rememberLogEpisode(
    host: SnackbarHostState,
    add: (ListEntry) -> Unit,
    undo: (ListEntry) -> Unit,
): (ListEntry) -> Unit {
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    val feedback = LocalHapticFeedback.current
    val haptics = LocalDesign.current.haptics
    return { before ->
        job?.cancel()
        if (haptics) feedback.performHapticFeedback(HapticFeedbackType.LongPress)
        add(before)
        job = scope.launch {
            if (host.showSnackbar("${before.title} · Episode ${before.progress + 1}", "Undo",
                    duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) undo(before)
        }
    }
}
