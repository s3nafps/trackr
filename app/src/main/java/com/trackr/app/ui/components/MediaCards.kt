package com.trackr.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.util.SeasonProgress
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.LocalAppStyle
import com.trackr.app.ui.theme.PillShape
import java.text.DateFormat
import java.util.Date

fun MediaItem.metaLine(): String = buildList {
    year?.let { add(it.toString()) }
    when {
        type == MediaType.MOVIE && runtimeMinutes != null -> add(formatRuntime(runtimeMinutes))
        totalEpisodes != null && type != MediaType.MOVIE -> add("$totalEpisodes ep")
        runtimeMinutes != null -> add("${runtimeMinutes}m")
    }
}.joinToString(" · ")

fun formatRuntime(minutes: Int): String = if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"

/** Search result row (Stitch "Top Matches" card). */
@Composable
fun MediaResultCard(
    item: MediaItem,
    entry: ListEntry?,
    onClick: () -> Unit,
    /** "Add to List" (no entry yet) or a tap on the status badge: choose status, rating and progress. */
    onTrack: () -> Unit,
    onMarkCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .clip(MaterialTheme.shapes.small)
            .trackrPressClick(onClick, hold = onTrack).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box {
            PosterImage(item.posterUrl, Modifier.width(80.dp), shape = MaterialTheme.shapes.small, contentDescription = item.title)
            item.score?.let { RatingBadge(it, Modifier.align(Alignment.TopStart).padding(4.dp)) }
        }
        Column(Modifier.weight(1f).height(120.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MediaTypePill(item.type)
                    Text(item.metaLine(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    item.overview ?: item.genres.joinToString(" / "),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (entry == null) {
                    Text(
                        item.subtitle ?: item.genres.firstOrNull().orEmpty(),
                        Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        Modifier.height(30.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable(onClick = onTrack).padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                        Text("Add", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                } else {
                    StatusBadge(
                        entry.status,
                        Modifier.clip(PillShape).clickable(onClickLabel = "Change status", onClick = onTrack),
                        suffix = if (entry.status == ListStatus.WATCHING && entry.totalEpisodes != null && entry.mediaType != MediaType.MOVIE)
                            "Ep ${entry.progress}/${entry.totalEpisodes}" else null,
                    )
                    if (entry.status != ListStatus.COMPLETED) {
                        Box(
                            Modifier.size(30.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .clickable(onClick = onMarkCompleted),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.Check, "Mark completed", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface) }
                    }
                }
            }
        }
    }
}

/** Horizontal "Continue Watching" progress card. */
@Composable
fun ContinueWatchingCard(
    entry: ListEntry,
    onClick: () -> Unit,
    onPlusOne: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = if (com.trackr.app.ui.theme.LocalDesign.current.compact) 144.dp else 164.dp,
    onHold: (() -> Unit)? = null,
    aired: Int? = null,
    seasons: List<Int> = emptyList(),
) {
    if (LocalAppStyle.current == AppStyle.SIGNAL) {
        SignalTicket(entry, seasons, aired, onClick, onPlusOne, modifier.padding(horizontal = 16.dp).fillMaxWidth(), hold = onHold)
        return
    }
    Column(modifier.width(width).clip(MaterialTheme.shapes.small).trackrPressClick(onClick, hold = onHold)) {
        PosterImage(entry.backdropUrl ?: entry.posterUrl, Modifier.fillMaxWidth(), aspect = 1.6f)
        TrackrProgressBar(entry.fraction, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (entry.isCaughtUp(aired)) "Caught up"
                    else SeasonProgress.watchedLabel(entry.progress, entry.totalEpisodes, seasons, aired),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (entry.mediaType != MediaType.MOVIE && !entry.isCaughtUp(aired)) {
                IconButton(onClick = onPlusOne) {
                    Icon(Icons.Filled.Add, "Log one episode of ${entry.title}", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun PlusOneButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.heightIn(min = 48.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
        Text("1 Ep", style = MaterialTheme.typography.labelMedium)
    }
}

fun airingLabel(airingAtEpoch: Long?, nowMillis: Long = System.currentTimeMillis()): Pair<String, Boolean>? {
    val at = airingAtEpoch?.times(1000) ?: return null
    val delta = at - nowMillis
    return when {
        delta < 0 -> "Aired" to false
        delta < 3600_000 -> "Air in ${(delta / 60_000).coerceAtLeast(1)}m" to true
        delta < 24 * 3600_000 -> "Air in ${delta / 3600_000}h" to true
        else -> {
            val day = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).format(Date(at))
            val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(at))
            val zone = java.time.ZoneId.systemDefault()
            val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val releaseDay = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
            val label = if (releaseDay == today.plusDays(1)) "Tomorrow" else day
            "$label · $time" to false
        }
    }
}

/** "Airing this week" card. */
@Composable
fun AiringCard(item: MediaItem, onClick: () -> Unit, modifier: Modifier = Modifier, width: Dp = 250.dp, onHold: (() -> Unit)? = null) {
    val label = airingLabel(item.airingAtEpoch)
    Row(
        modifier.width(width)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .clip(MaterialTheme.shapes.small)
            .trackrPressClick(onClick, hold = onHold).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        PosterImage(item.posterUrl, Modifier.width(56.dp), shape = MaterialTheme.shapes.small, contentDescription = item.title)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (label != null) {
                val soon = label.second
                Text(
                    label.first,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (soon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            SeasonProgress.upcoming(item.airingSeason, item.airingEpisode)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
