package com.trackr.app.ui.screens.detail

import com.trackr.app.ui.components.AddToCalendar
import androidx.compose.material.icons.outlined.CalendarMonth
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clipToBounds
import com.trackr.app.ui.components.Artwork
import com.trackr.app.domain.util.timeline
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.domain.util.WatchHistory
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.trackr.app.domain.model.CastMember
import com.trackr.app.domain.model.EntrySocial
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.Load
import com.trackr.app.domain.model.MediaDetail
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.model.MediaSource
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.model.REACTIONS
import com.trackr.app.domain.model.Trailer
import com.trackr.app.domain.model.WatchOptions
import com.trackr.app.domain.model.WatchProvider
import com.trackr.app.ui.components.AddToSharedListSheet
import com.trackr.app.ui.components.CommentsSheet
import com.trackr.app.ui.components.ErrorState
import com.trackr.app.ui.components.PosterCard
import com.trackr.app.ui.components.PosterImage
import com.trackr.app.ui.components.RecommendSheet
import com.trackr.app.ui.components.rememberNotificationPermission
import com.trackr.app.ui.components.ScorePill
import com.trackr.app.ui.components.ShimmerBox
import com.trackr.app.ui.components.StatusBadge
import com.trackr.app.ui.components.TrackSheet
import com.trackr.app.ui.components.UserAvatar
import com.trackr.app.ui.components.formatRuntime
import com.trackr.app.ui.components.metaLine
import com.trackr.app.ui.components.FollowLiveUpdates
import com.trackr.app.ui.navigation.DeepLinks
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.LocalAppStyle
import com.trackr.app.ui.theme.color
import com.trackr.app.domain.util.SeasonProgress
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onOpenItem: (MediaItem) -> Unit = {},
    onOpenSharedLists: () -> Unit = {},
    vm: DetailViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val bell by vm.bellState.collectAsStateWithLifecycle()
    val social by vm.socialState.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    FollowLiveUpdates { vm.followLiveUpdates() }
    val ensureNotifications = rememberNotificationPermission(vm::onPermissionResult)
    var showSheet by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    Box(Modifier.fillMaxSize()) {
        when (val d = state.detail) {
            Load.Loading -> DetailSkeleton()
            is Load.Failure -> Column(Modifier.fillMaxSize().statusBarsPadding(), verticalArrangement = Arrangement.Center) {
                ErrorState(d.message, onRetry = { vm.load(force = true) })
            }
            is Load.Success -> DetailContent(
                detail = d.data, state = state, showSheetClick = { showSheet = true },
                bell = bell,
                onBell = { if (bell == BellState.Off) ensureNotifications(vm::toggleBell) else vm.toggleBell() },
                onShare = {
                    // A web link works for everyone and opens Trackr where it's installed (DeepLinks).
                    val url = DeepLinks.webUrl(d.data.item.source, d.data.item.type, d.data.item.externalId)
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${d.data.item.title} – $url") },
                            "Share",
                        ),
                    )
                },
                // No browser/app for the link is not worth a crash.
                onOpenUrl = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                onOpenItem = onOpenItem,
                onRecommend = vm::openRecommend,
                ownSocial = social.ownSocial?.takeIf { it.reactions.isNotEmpty() || it.commentCount > 0 },
                onOwnComments = vm::openOwnComments,
                onAddToShared = vm::openAddToShared,
                onAddToCalendar = {
                    val i = d.data.item
                    AddToCalendar.add(context, i.title, i.airingSeason, i.airingEpisode, (i.airingAtEpoch ?: 0L) * 1000, i.airingDateOnly)
                },
                onAddNextSeason = { state.nextSeason?.let(vm::openNextSeason) },
                history = history,
                onWatchAgain = vm::startRewatch,
                onRewatchCount = vm::setRewatchCount,
                saveEpisodes = { progress ->
                    val status = if (progress == d.data.item.totalEpisodes && d.data.item.airingEpisode == null &&
                        (d.data.item.type != MediaType.TV || d.data.status in listOf("Ended", "Canceled")))
                        ListStatus.COMPLETED else ListStatus.WATCHING
                    vm.save(status, state.entry?.rating, progress)
                    if (status == ListStatus.WATCHING) ensureNotifications {}
                },
            )
        }
        // Floating back button
        Box(
            Modifier.statusBarsPadding().padding(12.dp).size(40.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
    }

    val detail = (state.detail as? Load.Success)?.data
    if (showSheet && detail != null) {
        TrackSheet(
            title = detail.item.title, initial = state.entry, totalEpisodes = detail.item.totalEpisodes,
            showProgress = detail.item.type != MediaType.MOVIE,
            seasons = SeasonProgress.regular(detail.seasons),
            isTv = detail.item.type == MediaType.TV, aired = detail.airedEpisodes,
            onDismiss = { showSheet = false },
            onSave = { s, r, p ->
                vm.save(s, r, p); showSheet = false
                if (s == ListStatus.WATCHING) ensureNotifications {}
            },
            onRemove = state.entry?.let { { vm.remove(); showSheet = false } },
        )
    }
    social.nextSeason?.let { next ->
        TrackSheet(item = next.item, entry = next.entry, onDismiss = vm::closeNextSeason, onSave = vm::saveNextSeason)
    }
    social.recommend?.let { r -> detail?.let { RecommendSheet(it.item.title, r, vm::sendRecommendation, vm::closeRecommend) } }
    social.comments?.let { CommentsSheet(it, vm::postComment, vm::deleteComment, vm::closeComments) }
    social.addToShared?.let { s ->
        detail?.let {
            AddToSharedListSheet(it.item.title, s, vm::addToShared, onNewList = { vm.closeAddToShared(); onOpenSharedLists() }, onDismiss = vm::closeAddToShared)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailContent(
    detail: MediaDetail, state: DetailUiState, showSheetClick: () -> Unit, onShare: () -> Unit,
    bell: BellState = BellState.Hidden, onBell: () -> Unit = {}, nowMillis: Long = System.currentTimeMillis(),
    onOpenUrl: (String) -> Unit = {},
    onOpenItem: (MediaItem) -> Unit = {},
    onRecommend: (() -> Unit)? = null,
    ownSocial: EntrySocial? = null,
    onOwnComments: () -> Unit = {},
    onAddToShared: (() -> Unit)? = null,
    onAddToCalendar: (() -> Unit)? = null,
    onAddNextSeason: (() -> Unit)? = null,
    history: List<WatchHistory.Line> = emptyList(),
    onWatchAgain: (() -> Unit)? = null,
    onRewatchCount: ((Int) -> Unit)? = null,
    saveEpisodes: ((Int) -> Unit)? = null,
) {
    val item = detail.item
    var expanded by rememberSaveable { mutableStateOf(false) }
    val entry = state.entry
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val colors = MaterialTheme.colorScheme

    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom = 32.dp)) {
      Box(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(300.dp).clipToBounds().background(colors.primaryContainer)) {
            Artwork(item.backdropUrl ?: item.posterUrl) { if (signal) 0f else scroll.value * .23f }
            if (!signal && detail.logoUrl != null) {
                AsyncImage(detail.logoUrl, item.title, Modifier.align(Alignment.Center).width(204.dp).height(76.dp), contentScale = ContentScale.Fit)
            }
            if (!signal) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0.32f to Color.Transparent, 0.79f to colors.background.copy(alpha = 0.94f), 1f to colors.background,
                )))
            }
        }

        Column(Modifier.padding(top = if (signal) 280.dp else 228.dp)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val ink = if (signal) colors.onPrimary else colors.onSurface
            Column(
                if (signal) Modifier.fillMaxWidth().background(colors.primary).padding(14.dp)
                else Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    if (signal) item.title.uppercase() else item.title,
                    style = MaterialTheme.typography.displayMedium, color = ink,
                )
                val meta = listOfNotNull(
                    item.type.label, item.year?.toString(), detail.certification,
                    item.runtimeMinutes?.let { if (item.type == MediaType.MOVIE) formatRuntime(it) else "${it}m/ep" },
                ).joinToString(if (signal) "  /  " else "  ·  ")
                Text(meta, style = MaterialTheme.typography.bodyMedium, color = ink)
                if (item.genres.isNotEmpty()) {
                    Text(item.genres.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = ink)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item.score?.let { ScorePill(it, tint = colors.primary) }
                detail.voteCount?.takeIf { it > 0 }?.let {
                    Text(compactCount(it) + " votes", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
                Text(item.source.name, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp)
                        .background(colors.primary, MaterialTheme.shapes.small)
                        .clickable(onClick = showSheetClick).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Bookmark, null, Modifier.size(18.dp), tint = colors.onPrimary)
                        Text(
                            entry?.let { (if (it.isCaughtUp(detail.airedEpisodes)) "Caught up" else it.status.label) + (it.rating?.let { r -> " · $r/10" } ?: "") } ?: "Add to List",
                            style = MaterialTheme.typography.labelLarge, color = colors.onPrimary,
                        )
                    }
                    Icon(Icons.Filled.ExpandMore, null, tint = colors.onPrimary)
                }
                Box(
                    Modifier.size(44.dp).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small).clickable(onClick = onShare),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Share, "Share", Modifier.size(18.dp)) }
                if (onRecommend != null) {
                    Box(
                        Modifier.size(44.dp).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small).clickable(onClick = onRecommend),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Outlined.Send, "Recommend to a friend", Modifier.size(18.dp)) }
                }
                if (bell != BellState.Hidden) {
                    val on = bell == BellState.On
                    Box(
                        Modifier.size(44.dp)
                            .border(1.dp, if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                            .clickable(onClick = onBell),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (on) Icons.Filled.Notifications else Icons.Outlined.NotificationsNone,
                            if (on) "Notifications on" else "Notify me",
                            Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            if (item.type != MediaType.MOVIE) EpisodeLaunch(detail, entry, saveEpisodes)
            if (onAddToShared != null) {
                Row(
                    Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onAddToShared).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Add to a shared list", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            airingLine(item, nowMillis)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (onAddToCalendar != null && item.airingAtEpoch != null) {
                Row(
                    Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onAddToCalendar).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Add to calendar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (state.nextSeason != null && onAddNextSeason != null) {
                Row(
                    Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onAddNextSeason).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Add next season to your list", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (entry != null && item.type != MediaType.MOVIE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (entry.isCaughtUp(detail.airedEpisodes)) Text("Caught up", style = MaterialTheme.typography.labelMedium)
                    else StatusBadge(entry.status)
                    Text(
                        SeasonProgress.label(entry.progress, entry.totalEpisodes, SeasonProgress.regular(detail.seasons)),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item.overview?.let { text ->
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Storyline", style = MaterialTheme.typography.headlineSmall)
                    detail.tagline?.let { Text("“$it”", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
                    Text(
                        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (expanded) "Show less" else "Read more", Modifier.clickable { expanded = !expanded },
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            detail.trailer?.let { TrailerCard(it, onOpenUrl) }

            InfoCard(detail)

            WatchSection(detail.watch, onOpenUrl)
            if (saveEpisodes != null) com.trackr.app.ui.components.EditDates(item)

            if (state.friends.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Friends who watched this", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.headlineSmall)
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.friends, key = { it.id }) { f ->
                            val status = ListStatus.fromKey(f.status)
                            Row(
                                Modifier.clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                UserAvatar(f.avatarUrl, size = 40.dp)
                                Column {
                                    Text(f.username, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        status.label + (f.rating?.let { " · $it/10" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall, color = status.color(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ownSocial?.let { OwnEntrySocial(it, onOwnComments) }

            if (entry != null) YourHistory(entry, history, nowMillis, onWatchAgain, onRewatchCount)

            if (item.type == MediaType.ANIME && detail.timeline().isNotEmpty())
                PosterRow("Watch order", detail.timeline(), onOpenItem)
            val related = if (item.type == MediaType.ANIME) detail.related.filterNot { it.relation in setOf("Sequel", "Prequel") } else detail.related
            if (related.isNotEmpty()) PosterRow("Related", related.map { it.item to it.relation }, onOpenItem)

            if (detail.seasons.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Seasons", style = MaterialTheme.typography.headlineSmall)
                    detail.seasons.forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PosterImage(s.posterUrl, Modifier.width(44.dp), shape = MaterialTheme.shapes.small)
                            Column(Modifier.weight(1f)) {
                                Text(s.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOfNotNull(s.year?.toString(), "${s.episodeCount} episodes").joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (detail.cast.isNotEmpty()) CastRow(detail.cast, if (item.source == MediaSource.ANILIST) "Characters" else "Cast")

            if (detail.recommendations.isNotEmpty()) PosterRow("More like this", detail.recommendations.map { it to null }, onOpenItem)
        }
        }
      }
    }
}

@Composable
private fun InfoCard(detail: MediaDetail) {
    val item = detail.item
    val rows = listOfNotNull(
        detail.status?.let { "Status" to it },
        item.totalEpisodes?.takeIf { item.type != MediaType.MOVIE }?.let { "Episodes" to it.toString() },
        detail.seasonCount?.let { "Seasons" to it.toString() },
        item.runtimeMinutes?.let { "Runtime" to (if (item.type == MediaType.MOVIE) formatRuntime(it) else "${it} min / episode") },
        detail.studios.takeIf { it.isNotEmpty() }?.let { (if (item.source == MediaSource.ANILIST) "Studio" else "Network") to it.take(3).joinToString(", ") },
    )
    if (rows.isEmpty()) return
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(v, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp))
            }
        }
    }
}

/** Friends' reactions and comments on your own entry for this title. */
@Composable
private fun OwnEntrySocial(social: EntrySocial, onComments: () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Friends on your entry", style = MaterialTheme.typography.headlineSmall)
        Row(
            Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                .clickable(onClick = onComments).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            REACTIONS.forEach { e -> social.reactions[e]?.let { n -> Text("$e $n", style = MaterialTheme.typography.labelLarge) } }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when (social.commentCount) { 0 -> "Comments"; 1 -> "1 comment"; else -> "${social.commentCount} comments" },
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrailerCard(trailer: Trailer, onOpenUrl: (String) -> Unit) {
    Box(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.small)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer).clickable { onOpenUrl(trailer.url) },
        contentAlignment = Alignment.Center,
    ) {
        trailer.thumbnailUrl?.let { AsyncImage(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.3f)))
        Row(
            Modifier.background(MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.small).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.surface)
            Text("Watch trailer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.surface)
        }
    }
}

/** Horizontal poster row; the optional label (e.g. "Sequel") sits on the poster. */
@Composable
private fun PosterRow(title: String, posters: List<Pair<MediaItem, String?>>, onOpenItem: (MediaItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.headlineSmall)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(posters, key = { it.first.key }) { (item, label) ->
                PosterCard(
                    title = item.title, posterUrl = item.posterUrl, meta = item.metaLine(), width = 120.dp,
                    score = item.score, overlayLabel = label, onHold = com.trackr.app.ui.components.quickAction(item), onClick = { onOpenItem(item) },
                )
            }
        }
    }
}

@Composable
private fun WatchSection(watch: WatchOptions, onOpenUrl: (String) -> Unit) {
    // AniList lists nothing when it knows nothing; TMDB's "nothing in your country" is worth saying.
    if (watch.isEmpty && watch.region == null) return
    val country = watch.region?.let { Locale("", it).displayCountry.ifBlank { it } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Where to watch", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.headlineSmall)
        if (watch.isEmpty) {
            Text(
                "Not available to stream, rent or buy in $country yet.", Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        listOf("Stream" to watch.stream, "Free" to watch.free, "Rent" to watch.rent, "Buy" to watch.buy).forEach { (label, providers) ->
            if (providers.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(providers, key = { it.name }) { ProviderTile(it, onOpenUrl) }
                }
            }
        }
        if (country != null) {
            Text(
                "$country · Streaming data from JustWatch", Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProviderTile(p: WatchProvider, onOpenUrl: (String) -> Unit) {
    // AniList icons are white glyphs meant to sit on the site's brand colour; TMDB logos are full tiles.
    val brand = p.color?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
    val url = p.url
    Column(
        Modifier.width(64.dp).clip(MaterialTheme.shapes.medium).then(if (url != null) Modifier.clickable { onOpenUrl(url) } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(56.dp).clip(MaterialTheme.shapes.medium).background(brand ?: MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (p.logoUrl != null) {
                AsyncImage(
                    p.logoUrl, contentDescription = null,
                    modifier = if (brand != null) Modifier.size(32.dp) else Modifier.fillMaxSize(),
                    contentScale = if (brand != null) ContentScale.Fit else ContentScale.Crop,
                )
            } else {
                Text(p.name.take(1), style = MaterialTheme.typography.titleMedium)
            }
        }
        Text(
            p.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun CastRow(cast: List<CastMember>, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.headlineSmall)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(cast, key = { it.name + it.role }) { c ->
                Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    UserAvatar(c.imageUrl, size = 72.dp)
                    Text(c.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    c.role?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(Modifier.fillMaxSize()) {
        ShimmerBox(Modifier.fillMaxWidth().height(280.dp), androidx.compose.ui.graphics.RectangleShape)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                ShimmerBox(Modifier.width(112.dp).height(168.dp), MaterialTheme.shapes.medium)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(Modifier.width(120.dp).height(14.dp), MaterialTheme.shapes.small)
                    ShimmerBox(Modifier.width(180.dp).height(28.dp), MaterialTheme.shapes.small)
                }
            }
            ShimmerBox(Modifier.fillMaxWidth().height(48.dp), MaterialTheme.shapes.medium)
            ShimmerBox(Modifier.fillMaxWidth().height(80.dp), MaterialTheme.shapes.medium)
        }
    }
}

private fun compactCount(n: Int): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000.0)
    n >= 1_000 -> "${n / 1000}k"
    else -> n.toString()
}

/**
 * Your watch history for the title: how many times you've watched it (correctable), "Watch again" once it's finished,
 * and what you logged when. Hidden while there's nothing to show.
 */
@Composable
private fun YourHistory(
    entry: ListEntry, lines: List<WatchHistory.Line>, nowMillis: Long,
    onWatchAgain: (() -> Unit)?, onRewatchCount: ((Int) -> Unit)?,
) {
    val finished = entry.status == ListStatus.COMPLETED
    if (lines.isEmpty() && !finished && entry.rewatchCount == 0) return
    var showAll by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Your history", style = MaterialTheme.typography.headlineSmall)
        Column(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val times = entry.rewatchCount + if (finished || entry.rewatchCount > 0) 1 else 0
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when (times) { 0 -> "Not finished yet"; 1 -> "Watched once"; else -> "Watched $times times" },
                    style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
                )
                if (onRewatchCount != null && times > 0) {
                    IconButton(onClick = { onRewatchCount(entry.rewatchCount - 1) }, enabled = entry.rewatchCount > 0) {
                        Icon(Icons.Filled.Remove, "One fewer rewatch")
                    }
                    IconButton(onClick = { onRewatchCount(entry.rewatchCount + 1) }) { Icon(Icons.Filled.Add, "One more rewatch") }
                }
            }
            if (finished && onWatchAgain != null) {
                Row(
                    Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onWatchAgain).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Replay, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Watch again", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            val shown = if (showAll) lines else lines.take(HISTORY_PREVIEW)
            shown.forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        line.label, style = MaterialTheme.typography.bodyMedium,
                        color = if (line.rewatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(historyDate(line.at, nowMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (lines.size > HISTORY_PREVIEW) {
                Text(
                    if (showAll) "Show less" else "Show all ${lines.size}", Modifier.clickable { showAll = !showAll },
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private const val HISTORY_PREVIEW = 5

/** "Today", "Yesterday", "3 Nov", or "3 Nov 2025" for another year. */
private fun historyDate(at: Long, now: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val day = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when {
        day == today -> "Today"
        day == today.minusDays(1) -> "Yesterday"
        day.year == today.year -> day.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH))
        else -> day.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH))
    }
}
