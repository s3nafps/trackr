package com.trackr.app.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import com.trackr.app.domain.model.Load
import com.trackr.app.ui.components.PosterImage
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trackr.app.data.repository.SearchFilter
import com.trackr.app.domain.model.Genre
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.MediaDetail
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.util.PageState
import com.trackr.app.ui.components.AiringCard
import com.trackr.app.ui.components.ContinueWatchingCard
import com.trackr.app.ui.components.ErrorState
import com.trackr.app.ui.components.GenreChips
import com.trackr.app.ui.components.LocalProfile
import com.trackr.app.ui.components.OfflineNote
import com.trackr.app.ui.components.PagingFooter
import com.trackr.app.ui.components.PosterCard
import com.trackr.app.ui.components.PosterCarouselSkeleton
import com.trackr.app.ui.components.rememberNotificationPermission
import com.trackr.app.ui.components.SectionHeader
import com.trackr.app.ui.components.BrowseTrackSheet
import com.trackr.app.ui.components.TrackrChip
import com.trackr.app.ui.components.CollapsedTitleBar
import com.trackr.app.ui.components.PageHeader
import com.trackr.app.ui.components.barCollapse
import com.trackr.app.ui.components.metaLine

private val CarouselPadding = PaddingValues(horizontal = 16.dp)
private val SectionGap = 20.dp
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
        onPlusOne = vm::plusOne,
        onDiscoverFilter = vm::setDiscoverFilter, onDiscoverGenre = vm::setDiscoverGenre, onDiscoverMore = vm::discoverMore, onDiscoverRetry = vm::retryDiscover,
        onOpenDetail = onOpenDetail, onOpenEntry = onOpenEntry, onSeeAllWatching = onSeeAllWatching,
        onExplore = onExplore, onOpenProfile = onOpenProfile,
        trackingDetail = vm::trackingDetail,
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
    onPlusOne: (com.trackr.app.domain.model.ListEntry) -> Unit,
    onDiscoverFilter: (SearchFilter) -> Unit,
    onDiscoverGenre: (Genre?) -> Unit,
    onDiscoverMore: () -> Unit,
    onDiscoverRetry: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onOpenEntry: (source: String, type: String, id: String) -> Unit,
    onSeeAllWatching: () -> Unit,
    onExplore: (MediaType?) -> Unit,
    onOpenProfile: () -> Unit,
    /** When true, the list starts scrolled so previews can show the compact title. */
    collapsed: Boolean = false,
    /** Season sizes of a TV show, to pick progress by season in the status sheet. */
    trackingDetail: suspend (MediaItem) -> MediaDetail? = { null },
) {
    val columns = maxOf(3, (LocalConfiguration.current.screenWidthDp - 20) / 116)
    val discoverRows = remember(state.discover.items, columns) { state.discover.items.chunked(columns) }
    // The title whose status sheet is open; the bookmark on a poster that isn't in the list opens it.
    var tracking by remember { mutableStateOf<MediaItem?>(null) }
    val onAdd: (MediaItem) -> Unit = { tracking = it }
    val listState = rememberLazyListState(if (collapsed) 4 else 0)
    val collapse = listState.barCollapse()

    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
                item("header") {
                    PageHeader(
                        "Trackr",
                        Modifier.graphicsLayer { alpha = 1f - collapse },

                        avatarUrl = avatarUrl,
                        onAvatarClick = onOpenProfile,
                        actions = {
                            if (state.streak > 0) {
                                Text(
                                    "${state.streak} day${if (state.streak == 1) "" else "s"}",
                                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                }

                if (state.offline) item("offline") { OfflineNote(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) }

                item("library-releases") {
                    LibraryReleases(state.releases, onOpenDetail, onRefresh)
                }
                item("movies") {
                    PosterSection("New movies", Icons.Outlined.Movie, "Browse movies", { onExplore(MediaType.MOVIE) }, state.section(HomeSection.MOVIES), state.listKeys, { onRetry(HomeSection.MOVIES) }, { onLoadMore(HomeSection.MOVIES) }, onOpenDetail, onAdd)
                }
                item("tv") {
                    PosterSection("New TV shows", Icons.Outlined.Tv, "Browse TV", { onExplore(MediaType.TV) }, state.section(HomeSection.TV), state.listKeys, { onRetry(HomeSection.TV) }, { onLoadMore(HomeSection.TV) }, onOpenDetail, onAdd)
                }
                if (state.continueWatching.isNotEmpty()) {
                    item("continue") {
                        Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader("Continue Watching", icon = Icons.Outlined.PlayCircle, actionLabel = "See all (${state.continueWatching.size})", onAction = onSeeAllWatching)
                            LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(state.continueWatching, key = { it.key }) { e ->
                                    ContinueWatchingCard(
                                        e, onClick = { onOpenEntry(e.source.key, e.mediaType.key, e.externalId) }, onPlusOne = { onPlusOne(e) },
                                        seasons = state.seasons[e.key].orEmpty(), aired = state.aired[e.key],
                                    )
                                }
                            }
                        }
                    }
                }

                val forYou = state.forYou
                if (forYou.items.isNotEmpty() || forYou.loading) {
                    item("for-you") {
                        Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SectionHeader("For You", icon = Icons.Outlined.Recommend)
                                if (forYou.because.isNotEmpty()) {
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
                                    items(forYou.items, key = { it.key }) { item -> MediaPoster(item, item.key in state.listKeys, onOpenDetail, onAdd) }
                                }
                            }
                        }
                    }
                }

                item("anime") {
                    PosterSection("Trending Anime", Icons.Outlined.Movie, "Browse anime", { onExplore(MediaType.ANIME) }, state.section(HomeSection.ANIME), state.listKeys, { onRetry(HomeSection.ANIME) }, { onLoadMore(HomeSection.ANIME) }, onOpenDetail, onAdd)
                }

                item("airing") {
                    Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(end = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader("Airing This Week", icon = Icons.Outlined.CalendarMonth, modifier = Modifier.weight(1f))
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
                                items(a.items, key = { it.key }) { AiringCard(it, onClick = { onOpenDetail(it) }) }
                            }
                        }
                    }
                }

                discoverFeed(state, discoverRows, columns, onDiscoverFilter, onDiscoverGenre, onDiscoverMore, onDiscoverRetry, onOpenDetail, onAdd)
            }
        }
        CollapsedTitleBar(collapse, "Home", avatarUrl, onOpenProfile)
    }
    tracking?.let { item ->
        BrowseTrackSheet(item, null, trackingDetail, onDismiss = { tracking = null }) { title, status, rating, progress ->
            onTrack(title, status, rating, progress)
            tracking = null
        }
    }
}

/** "Discover More": popular titles in a grid that keeps loading pages as you scroll down. */
private fun LazyListScope.discoverFeed(
    state: HomeUiState,
    rows: List<List<MediaItem>>,
    columns: Int,
    onFilter: (SearchFilter) -> Unit,
    onGenre: (Genre?) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onAdd: (MediaItem) -> Unit,
) {
    val feed = state.discover
    item("discover-header") {
        Column(Modifier.padding(top = SectionGap), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Discover More", icon = Icons.Outlined.Explore)
            LazyRow(contentPadding = CarouselPadding, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchFilter.entries) { f -> TrackrChip(f.label, selected = state.discoverFilter == f, onClick = { onFilter(f) }) }
            }
            GenreChips(state.discoverFilter.type, state.discoverGenre, onGenre)
        }
    }
    when {
        feed.items.isEmpty() && feed.error != null -> item("discover-error") { ErrorState(feed.error, onRetry) }
        feed.items.isEmpty() && feed.endReached -> item("discover-empty") {
            Text("Nothing to show here yet.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        feed.items.isEmpty() -> item("discover-loading") {
            // The feed's first page is only requested once it scrolls into view.
            LaunchedEffect(feed.loading) { if (!feed.loading) onMore() }
            PosterCarouselSkeleton(Modifier.padding(top = 16.dp), count = columns)
        }
        else -> {
            items(rows, key = { "discover:${it.first().key}" }) { row ->
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { MediaPoster(it, it.key in state.listKeys, onOpen, onAdd, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item("discover-footer") { PagingFooter(feed, onMore, onRetry, Modifier.fillMaxWidth().padding(16.dp)) }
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
private fun MediaPoster(item: MediaItem, inList: Boolean, onOpen: (MediaItem) -> Unit, onAdd: (MediaItem) -> Unit, modifier: Modifier = Modifier) {
    PosterCard(
        title = item.title, posterUrl = item.posterUrl, meta = item.metaLine(), modifier = modifier,
        score = item.score, overlayLabel = item.genres.firstOrNull(), inList = inList,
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
                    Column(Modifier.fillMaxWidth().clickable { onOpen(item) }) {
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
