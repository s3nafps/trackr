package com.trackr.app.ui.screens.detail

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.trackr.app.data.repository.*
import com.trackr.app.domain.model.*
import com.trackr.app.domain.util.*
import com.trackr.app.ui.components.*
import com.trackr.app.ui.theme.LocalDesign
import com.trackr.app.ui.components.formatRuntime
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.*
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@HiltViewModel
class EpisodeViewModel @Inject constructor(val episodes: EpisodeRepository) : ViewModel()

@Composable
internal fun EpisodeLaunch(d: MediaDetail, entry: ListEntry?, save: ((Int) -> Unit)?) {
    val ranges = remember(d) { d.ranges() }
    if (ranges.isEmpty()) return
    val progress = entry?.progress ?: 0
    var open by rememberSaveable(d.item.key) { mutableStateOf(false) }
    val runtime = d.item.runtimeMinutes ?: WatchTime.typicalRuntime(d.item.type)
    val remaining = d.item.totalEpisodes?.let { (it - progress).coerceAtLeast(0) * runtime }
    var countdown by remember(d.item) { mutableStateOf(d.item.countdown(Instant.now(), ZoneId.systemDefault())) }
    LaunchedEffect(d.item) {
        while (countdown != null) {
            delay(60_000)
            countdown = d.item.countdown(Instant.now(), ZoneId.systemDefault())
        }
    }
    OutlinedButton(onClick = { open = true }, enabled = save != null, modifier = Modifier.fillMaxWidth()) {
        Text(listOfNotNull("Episodes", remaining?.takeIf { it > 0 }?.let { "≈ ${formatRuntime(it)} left" }, countdown).joinToString("  ·  "))
    }
    if (open && save != null) {
        val vm: EpisodeViewModel = hiltViewModel()
        Guide(d, ranges, progress, { open = false }, save, vm.episodes::page)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Guide(
    d: MediaDetail, ranges: List<EpisodeRange>, original: Int, close: () -> Unit, save: (Int) -> Unit,
    page: suspend (MediaDetail, Int, Int) -> Map<Int, Episode>,
) {
    var progress by rememberSaveable(original) { mutableIntStateOf(original) }
    var undo by rememberSaveable(original) { mutableStateOf<Int?>(null) }
    var selected by rememberSaveable { mutableIntStateOf(ranges.indexOfFirst { it.offset + it.count > original }.let { if (it < 0) ranges.lastIndex else it }) }
    val range = ranges[selected.coerceIn(ranges.indices)]
    val ceiling = AiredProgress.ceiling(d.item.totalEpisodes, d.airedEpisodes) ?: Int.MAX_VALUE
    val anime = d.item.type == MediaType.ANIME
    val feedback = LocalHapticFeedback.current
    val haptic = LocalDesign.current.haptics
    val colors = MaterialTheme.colorScheme
    val streams = remember(d) { d.animeStreams.groupBy { it.number() } }
    var review by remember { mutableStateOf<Int?>(null) }
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(.9f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(d.item.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2)
            Text("Swipe right or tap the box to mark through an episode. Earlier episodes count too.", style = MaterialTheme.typography.bodySmall)
            val tabs = rememberLazyListState(selected.coerceIn(ranges.indices))
            LazyRow(state = tabs, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(ranges) { index, r ->
                    FilterChip(index == selected, { selected = index }, { Text("${r.label}   ${r.watched(progress)}/${r.count}") })
                }
            }
            TrackrProgressBar(range.watched(progress).toFloat() / range.count)
            key(range) {
                var retry by remember { mutableIntStateOf(0) }
                var result by remember { mutableStateOf<Load<Map<Int, Episode>>>(Load.Loading) }
                LaunchedEffect(retry) {
                    result = Load.Loading
                    result = try { Load.Success(page(d, range.season, range.page)) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { Load.Failure("Episode details unavailable") }
                }
                if (result is Load.Failure) TextButton({ retry++ }) { Text("Details unavailable · Retry") }
                if (result == Load.Loading) ShimmerBox(Modifier.fillMaxWidth().height(8.dp))
                if (anime) Text("Filler data from Jikan / MyAnimeList when available", style = MaterialTheme.typography.labelSmall)
                val rows = rememberLazyListState(range.watched(original).coerceAtMost(range.count - 1))
                LazyColumn(Modifier.weight(1f), state = rows) {
                    items(range.count) { i ->
                        val absolute = range.offset + i + 1
                        val number = if (anime) absolute else i + 1
                        val ep = (result as? Load.Success)?.data?.get(number)
                        val links = streams[number].orEmpty()
                        val watched = absolute <= progress
                        val available = absolute <= ceiling && (ep?.date.isNullOrBlank() || ep?.date.orEmpty() <= LocalDate.now().toString())
                        var reveal by remember { mutableStateOf(false) }
                        val visible = watched || reveal
                        fun mark() {
                            if (available && !watched) {
                                undo = progress
                                progress = absolute
                                if (haptic) feedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                        val markLatest by rememberUpdatedState({ mark() })
                        val swipe = rememberSwipeToDismissBoxState(confirmValueChange = {
                            if (it == SwipeToDismissBoxValue.StartToEnd) markLatest()
                            false
                        })
                        SwipeToDismissBox(swipe, backgroundContent = {
                            Box(Modifier.fillMaxSize().background(colors.primaryContainer).padding(10.dp), contentAlignment = Alignment.CenterStart) {
                                Text("Watched", color = colors.onPrimaryContainer)
                            }
                        }, enableDismissFromEndToStart = false, enableDismissFromStartToEnd = available && !watched) {
                            Row(Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val image = ep?.still ?: links.firstOrNull()?.image
                                if (visible && image != null) PosterImage(image, Modifier.width(84.dp), aspect = 1.78f)
                                Column(Modifier.weight(1f).clickable { reveal = !reveal }) {
                                    val label = listOfNotNull("Ep $number", if (ep?.filler == true) "Filler" else null,
                                        if (!available) "Unaired" else null, ep?.date).joinToString(" · ")
                                    Text(label, color = colors.primary, style = MaterialTheme.typography.labelMedium)
                                    if (visible) {
                                        Text(ep?.name ?: links.firstOrNull()?.title ?: "Episode $number", style = MaterialTheme.typography.titleSmall)
                                        ep?.synopsis?.takeIf { it.isNotBlank() }?.let { Text(it, maxLines = if (reveal) 20 else 2, style = MaterialTheme.typography.bodySmall) }
                                        links.mapNotNull { it.releaseLabel() }.distinct().forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
                                        TextButton({ review = absolute }) { Text("Discuss episode") }
                                    } else Text("Tap to reveal spoilers", style = MaterialTheme.typography.bodySmall)
                                }
                                Checkbox(watched, if (watched) null else ({ mark() }), enabled = available,
                                    modifier = Modifier.semantics { contentDescription = "Watch through episode $number" })
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$progress watched", Modifier.weight(1f))
                TextButton({ undo?.let { progress = it }; undo = if (progress == original) null else original }, enabled = undo != null) { Text("Undo") }
                Button({ save(progress); close() }, enabled = progress > original && progress <= ceiling) { Text("Save") }
            }
        }
        review?.let { EpisodeDiscussion(d.item, it) { review = null } }
    }
}
