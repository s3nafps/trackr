package com.trackr.app.ui.screens.home

import com.trackr.app.ui.components.trackrPressClick
import com.trackr.app.ui.components.quickAction
import com.trackr.app.ui.theme.*
import com.trackr.app.ui.components.ArrangeHome
import com.trackr.app.ui.components.ShimmerBox
import androidx.compose.foundation.layout.width
import com.trackr.app.domain.model.Load
import com.trackr.app.ui.components.PosterImage
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Recommend
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.MediaDetail
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.util.PageState
import com.trackr.app.domain.util.summary
import com.trackr.app.ui.components.AiringCard
import com.trackr.app.ui.components.ContinueWatchingCard
import com.trackr.app.ui.components.ErrorState
import com.trackr.app.ui.components.LocalProfile
import com.trackr.app.ui.components.OfflineNote
import com.trackr.app.ui.components.PagingFooter
import com.trackr.app.ui.components.PosterCard
import com.trackr.app.ui.components.PosterCarouselSkeleton
import com.trackr.app.ui.components.rememberNotificationPermission
import com.trackr.app.ui.components.SectionHeader
import com.trackr.app.ui.components.BrowseTrackSheet
import com.trackr.app.ui.components.CollapsedTitleBar
import com.trackr.app.ui.theme.LocalAppStyle
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.components.barCollapse
import com.trackr.app.ui.components.metaLine

private val CarouselPadding = PaddingValues(horizontal = 16.dp)
private val SectionGap @Composable get() = if (LocalDesign.current.compact) 12.dp else 20.dp
/** A 148dp-wide poster at 2:3, the height of carousel cards without their captions. */
private val PosterHeight = 222.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenDetail: (MediaItem) -> Unit,
    onOpenEntry: (source: String, type: String, id: String) -> Unit,
    onSeeAllWatching: () -> Unit,
    onExplore: (MediaType?) -> Unit,
    onOpenProfile: () -> Unit,
    onCalendar: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ensureNotifications = rememberNotificationPermission {}
    HomeContent(
        state, LocalProfile.current?.avatarUrl,
        onRefresh = vm::refresh, onRetry = vm::retry, onLoadMore = vm::loadMore,
        onTrack = { item, status, rating, progress ->
            vm.track(item, status, rating, progress)
            // New-episode alerts are on for Watching titles, so ask now rather than when the first one is due.
            if (status == ListStatus.WATCHING) ensureNotifications {}
        },
        onPlusOne = vm::plusOne, onUndo = vm::undo,
        onOpenDetail = onOpenDetail, onOpenEntry = onOpenEntry, onSeeAllWatching = onSeeAllWatching,
        onExplore = onExplore, onOpenProfile = onOpenProfile,
        savedDates = { com.trackr.app.ui.components.SavedDates(onOpenDetail) },
        trackingDetail = vm::trackingDetail, chart = vm::chart, onCalendar = onCalendar,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    avatarUrl: String?,
    onRefresh: () -> Unit,
    onRetry: (HomeSection) -> Unit,
    onLoadMore: (HomeSection) -> Unit,
    onTrack: (MediaItem, ListStatus, rating: Int?, progress: Int) -> Unit,
    onPlusOne: (ListEntry) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onOpenEntry: (source: String, type: String, id: String) -> Unit,
    onSeeAllWatching: () -> Unit,
    onExplore: (MediaType?) -> Unit,
    onOpenProfile: () -> Unit,
    onCalendar: () -> Unit = {},
    /** When true, the list starts scrolled so previews can show the compact title. */
    collapsed: Boolean = false,
    /** Season sizes of a TV show, to pick progress by season in the status sheet. */
    onUndo: (ListEntry) -> Unit = {},
    savedDates: @Composable () -> Unit = {},
    chart: suspend (Boolean) -> List<MediaItem> = { emptyList() },
    trackingDetail: suspend (MediaItem) -> MediaDetail? = { null },
) {
    // The title whose status sheet is open; the bookmark on a poster that isn't in the list opens it.
    var tracking by remember { mutableStateOf<MediaItem?>(null) }
    val onAdd: (MediaItem) -> Unit = { tracking = it }
    val listState = rememberLazyListState(if (collapsed) 4 else 0)
    val collapse = listState.barCollapse()
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val design = LocalDesign.current
    var arrange by remember { mutableStateOf(false) }
    if (arrange) ArrangeHome { arrange = false }
    val featured = remember(state.forYou, state.sections, signal) {
        val movie = state.section(HomeSection.MOVIES).items
        val tv = state.section(HomeSection.TV).items
        val anime = state.section(HomeSection.ANIME).items
        val rows = if (signal) listOf(anime, movie, tv, state.forYou.items) else listOf(state.forYou.items, movie, tv, anime)
        (0..5).flatMap { i -> rows.mapNotNull { it.getOrNull(i) } }.distinctBy { it.key }.take(6)
    }
    val waiting = remember(state.continueWatching, state.aired) {
        state.continueWatching.sumOf { ((state.aired[it.key] ?: it.progress) - it.progress).coerceAtLeast(0) }
    }
    val name = LocalProfile.current?.username
    val host = remember { androidx.compose.material3.SnackbarHostState() }
    val log = com.trackr.app.ui.components.rememberLogEpisode(host, onPlusOne, onUndo)

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
                item("header") {
                    HomeHeader({ arrange = true }, avatarUrl, onOpenProfile, onCalendar)
                }

                if (state.offline) item("offline") { OfflineNote(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) }

                for (shelf in design.shelves - design.hidden) when (shelf) {
                    Shelf.Featured -> item("featured") {
                        if (featured.isEmpty() && state.sections.values.any { it.loading }) {
                            ShimmerBox(Modifier.fillMaxWidth().height(230.dp))
                        } else Spotlight(featured, state.listKeys, onOpenDetail, onAdd)
                    }
                    Shelf.Picks -> item("picks") {
                        PickPanel(state, chart, onOpenDetail, onAdd, featured.map { it.key }.toSet())
                    }
                    Shelf.Queue -> if (state.continueWatching.isNotEmpty()) {
                        item("continue") {
                            Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(if (signal) "On deck" else "Continue watching", icon = Icons.Outlined.PlayCircle, actionLabel = "See all (${state.continueWatching.size})", onAction = onSeeAllWatching)
                                if (waiting > 0) {
                                    Text(
                                        listOfNotNull(name, "$waiting episode${if (waiting == 1) "" else "s"} waiting").joinToString(", "),
                                        Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                val queueCard: @Composable (ListEntry) -> Unit = { e ->
                                    ContinueWatchingCard(
                                        e, onClick = { onOpenEntry(e.source.key, e.mediaType.key, e.externalId) },
                                        onPlusOne = { log(e) }, seasons = state.seasons[e.key].orEmpty(),
                                        aired = state.aired[e.key], onHold = { onAdd(e.summary(state.metadata[e.key])) },
                                    )
                                }
                                if (signal) {
                                    state.continueWatching.take(3).forEach { queueCard(it) }
                                } else {
                                    LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(state.continueWatching, key = { it.key }) { queueCard(it) }
                                    }
                                }
                            }
                        }
                    }

                    Shelf.Releases -> item("library-releases") {
                        savedDates()
                        LibraryReleases(state.releases, onOpenDetail, onRefresh)
                    }
                    Shelf.Movies -> item("movies") {
                        PosterSection("New movies", Icons.Outlined.Movie, "Browse movies", { onExplore(MediaType.MOVIE) }, state.section(HomeSection.MOVIES), state.listKeys, { onRetry(HomeSection.MOVIES) }, { onLoadMore(HomeSection.MOVIES) }, onOpenDetail, onAdd)
                    }
                    Shelf.Shows -> item("tv") {
                        PosterSection("New TV shows", Icons.Outlined.Tv, "Browse TV", { onExplore(MediaType.TV) }, state.section(HomeSection.TV), state.listKeys, { onRetry(HomeSection.TV) }, { onLoadMore(HomeSection.TV) }, onOpenDetail, onAdd)
                    }
                    Shelf.Personal -> {
                        val forYou = state.forYou
                        if (forYou.items.isNotEmpty() || forYou.loading) {
                            item("for-you") {
                                Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        SectionHeader("For You", icon = Icons.Outlined.Recommend)
                                        if (forYou.because.isNotEmpty() && forYou.reasons.isEmpty()) {
                                            Text(
                                                "Because you liked ${forYou.because.take(3).joinToString(", ")}",
                                                Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (forYou.items.isEmpty()) {
                                        PosterCarouselSkeleton()
                                    } else {
                                        LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            items(forYou.items, key = { it.key }) { item ->
                                                Column(Modifier.width(if (design.compact) 120.dp else 148.dp)) {
                                                    MediaPoster(item, item.key in state.listKeys, onOpenDetail, onAdd)
                                                    forYou.reasons[item.key]?.let {
                                                        Text("Because you watched $it", style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Shelf.Anime -> item("anime") {
                        PosterSection("Trending Anime", Icons.Outlined.Movie, "Browse anime", { onExplore(MediaType.ANIME) }, state.section(HomeSection.ANIME), state.listKeys, { onRetry(HomeSection.ANIME) }, { onLoadMore(HomeSection.ANIME) }, onOpenDetail, onAdd)
                    }

                    Shelf.Airing -> item("airing") {
                        Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth().padding(end = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader("Anime airing this week", icon = Icons.Outlined.CalendarMonth, modifier = Modifier.weight(1f))
                                Text(
                                    "Local time", Modifier.border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall).padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val a = state.section(HomeSection.AIRING)
                            when {
                                a.items.isEmpty() && a.error != null -> ErrorState(a.error, { onRetry(HomeSection.AIRING) })
                                a.items.isEmpty() && !a.endReached -> PosterCarouselSkeleton(count = 2)
                                a.items.isEmpty() -> Text("Nothing scheduled this week.", Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                else -> LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(a.items, key = { it.key }) { AiringCard(it, onClick = { onOpenDetail(it) }, onHold = { onAdd(it) }) }
                                }
                            }
                        }
                    }

                }
            }
        }
        androidx.compose.material3.SnackbarHost(host, Modifier.align(Alignment.BottomCenter))
        CollapsedTitleBar(collapse, "Home", avatarUrl, onOpenProfile)
    }
    tracking?.let { item ->
        BrowseTrackSheet(item, state.entries[item.key], trackingDetail, onDismiss = { tracking = null }) { title, status, rating, progress ->
            onTrack(title, status, rating, progress)
            tracking = null
        }
    }
}

@Composable
private fun PosterSection(
    title: String,
    icon: ImageVector,
    action: String,
    onAction: () -> Unit,
    load: PageState,
    listKeys: Set<String>,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onAdd: (MediaItem) -> Unit,
) {
    Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title, icon = icon, actionLabel = action, onAction = onAction)
        when {
            load.items.isEmpty() && load.error != null -> ErrorState(load.error, onRetry)
            load.items.isEmpty() && !load.endReached -> PosterCarouselSkeleton()
            load.items.isEmpty() -> Text("No titles here yet. Try $action.", Modifier.padding(horizontal = 16.dp))
            else -> LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(load.items, key = { it.key }) { item -> MediaPoster(item, item.key in listKeys, onOpen, onAdd) }
                // Swiping to the end of the row loads the next page.
                if (!load.endReached || load.error != null) item("more") {
                    PagingFooter(load, onLoadMore, onRetry, Modifier.height(PosterHeight).widthIn(min = 64.dp, max = 160.dp))
                }
            }
        }
    }
}

@Composable
internal fun MediaPoster(item: MediaItem, inList: Boolean, onOpen: (MediaItem) -> Unit, onAdd: (MediaItem) -> Unit, modifier: Modifier = Modifier) {
    PosterCard(
        title = item.title, posterUrl = item.posterUrl, meta = item.metaLine(), modifier = modifier,
        score = item.score, overlayLabel = item.genres.firstOrNull(), inList = inList,
        onHold = { onAdd(item) },
        onToggleList = { if (inList) onOpen(item) else onAdd(item) },
        onClick = { onOpen(item) },
    )
}

@Composable
private fun LibraryReleases(schedule: Load<List<MediaItem>>, onOpen: (MediaItem) -> Unit, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Next from your library", style = MaterialTheme.typography.headlineSmall)
        when (schedule) {
            Load.Loading -> Text("Checking release dates…")
            is Load.Failure -> ErrorState(schedule.message, retry)
            is Load.Success -> {
                if (schedule.stale) ErrorState("Some release dates couldn't be checked.", retry)
                else if (schedule.data.isEmpty()) Text("No confirmed release dates in your library yet.")
                schedule.data.take(3).forEachIndexed { index, item ->
                    val at = java.time.Instant.ofEpochSecond(requireNotNull(item.airingAtEpoch))
                        .atZone(java.time.ZoneId.systemDefault())
                    val date = at.format(java.time.format.DateTimeFormatter.ofPattern(
                        if (item.airingDateOnly) "EEE, d MMM yyyy" else "EEE, d MMM yyyy · HH:mm"))
                    val episode = when {
                        item.airingSeason != null && item.airingEpisode == 1 -> "Season ${item.airingSeason} premiere"
                        item.airingSeason != null && item.airingEpisode != null -> "S${item.airingSeason} · E${item.airingEpisode}"
                        item.airingEpisode != null -> "Episode ${item.airingEpisode}"
                        else -> "Upcoming release"
                    }
                    Column(Modifier.fillMaxWidth().trackrPressClick({ onOpen(item) }, hold = quickAction(item))) {
                        if (index == 0) PosterImage(item.backdropUrl ?: item.posterUrl, Modifier.fillMaxWidth(), aspect = 2.2f)
                        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            if (index > 0) PosterImage(item.posterUrl, Modifier.width(44.dp))
                            Column {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text("$episode · $date", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
