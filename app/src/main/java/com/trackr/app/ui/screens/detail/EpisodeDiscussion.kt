package com.trackr.app.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.trackr.app.data.repository.Review
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.ui.screens.social.CompanionViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun EpisodeDiscussion(item: MediaItem, episode: Int, vm: CompanionViewModel = hiltViewModel(), close: () -> Unit) {
    val repo = vm.repo
    var draft by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<Pair<Review, String>>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun update(action: suspend () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                action()
                rows = repo.reviews(item, episode)
                failed = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { busy = false }
        }
    }
    LaunchedEffect(Unit) { update() }
    AlertDialog(onDismissRequest = close, title = { Text("Episode $episode · Spoilers") },
        text = {
            Column {
                Text("Only friends can read your review. Keep later episodes out of this thread.")
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(rows, key = { it.first.id }) { (review, name) ->
                        Text("@$name", color = MaterialTheme.colorScheme.primary)
                        Text(review.body)
                        if (review.userId == vm.userId) TextButton({ update { repo.removeReview(review.id) } }, enabled = !busy) { Text("Delete") }
                        HorizontalDivider()
                    }
                }
                if (failed) Text("Discussion unavailable. Check your connection or try again later.")
                TextButton({ update() }, enabled = !busy) { Text(if (busy) "Updating…" else "Refresh") }
                OutlinedTextField(draft, { draft = it.take(800) }, label = { Text("Your review") }, maxLines = 4, enabled = !busy)
            }
        },
        confirmButton = {
            TextButton({ update { repo.post(item, episode, draft); draft = "" } }, enabled = draft.isNotBlank() && !busy) { Text("Post") }
        }, dismissButton = { TextButton(close) { Text("Close") } })
}
