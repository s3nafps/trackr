package com.trackr.app.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import com.trackr.app.ui.components.trackrPressClick
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Spacer
import com.trackr.app.ui.theme.LocalAppStyle
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.components.PosterImage
import com.trackr.app.ui.components.TonalIconButtonSmall
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trackr.app.data.repository.SearchFilter
import com.trackr.app.domain.model.Genre
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.model.MediaDetail
import com.trackr.app.domain.model.MediaItem
import com.trackr.app.domain.util.PageState
import com.trackr.app.ui.components.CountBadge
import com.trackr.app.ui.components.EmptyState
import com.trackr.app.ui.components.ErrorState
import com.trackr.app.ui.components.GenreChips
import com.trackr.app.ui.components.ListRowSkeleton
import com.trackr.app.ui.components.LocalProfile
import com.trackr.app.ui.components.MediaResultCard
import com.trackr.app.ui.components.OfflineNote
import com.trackr.app.ui.components.PagingFooter
import com.trackr.app.ui.components.rememberNotificationPermission
import com.trackr.app.ui.components.BrowseTrackSheet
import com.trackr.app.ui.components.TrackrChip
import com.trackr.app.ui.components.CollapsedTitleBar
import com.trackr.app.ui.components.PageHeader
import com.trackr.app.ui.components.rememberHeaderCollapse

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialFilter: SearchFilter?,
    onOpenDetail: (MediaItem) -> Unit,
    onOpenProfile: () -> Unit,
    vm: SearchViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ensureNotifications = rememberNotificationPermission {}
    LaunchedEffect(initialFilter) { initialFilter?.let(vm::setFilter) }
    SearchContent(
        state,
        SearchActions(
            vm::setQuery, vm::setFilter, vm::setGenre, vm::applyRecent, vm::removeRecent, vm::clearRecents,
            track = { item, status, rating, progress ->
                vm.track(item, status, rating, progress)
                // New-episode alerts are on for Watching titles, so ask now rather than when the first one is due.
                if (status == ListStatus.WATCHING) ensureNotifications {}
            },
            vm::markCompleted, vm::retry, vm::loadMoreResults, vm::loadMoreSuggestions,
            trackingDetail = vm::trackingDetail, setDiscover = vm::setDiscover,
        ),
        onOpenDetail, onOpenProfile,
    )
}

class SearchActions(
    val setQuery: (String) -> Unit,
    val setFilter: (SearchFilter) -> Unit,
    val setGenre: (Genre?) -> Unit,
    val applyRecent: (String) -> Unit,
    val removeRecent: (String) -> Unit,
    val clearRecents: () -> Unit,
    val track: (MediaItem, ListStatus, rating: Int?, progress: Int) -> Unit,
    val markCompleted: (MediaItem, com.trackr.app.domain.model.ListEntry) -> Unit,
    val retry: () -> Unit,
    val loadMoreResults: () -> Unit,
    val loadMoreSuggestions: () -> Unit,
    /** Season sizes of a TV show, to pick progress by season in the status sheet. */
    val trackingDetail: suspend (MediaItem) -> MediaDetail? = { null },
    val setDiscover: (Boolean) -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SearchContent(
    state: SearchUiState,
    vm: SearchActions,
    onOpenDetail: (MediaItem) -> Unit,
    onOpenProfile: () -> Unit,
    avatarUrl: String? = LocalProfile.current?.avatarUrl,
    collapsed: Boolean = false,
) {
    val focus = LocalFocusManager.current
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    var grid by rememberSaveable { mutableStateOf(true) }
    val layoutToggle: @Composable () -> Unit = {
        IconButton(onClick = { grid = !grid }) {
            Icon(if (grid) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                if (grid) "List view" else "Grid view")
        }
    }
    // The title whose status sheet is open.
    var tracking by remember { mutableStateOf<MediaItem?>(null) }
    val collapse = rememberHeaderCollapse(64.dp, collapsed)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().nestedScroll(collapse.connection).imePadding()) {
            Box(Modifier.fillMaxWidth().height(lerp(64.dp, 48.dp, collapse.fraction)).clipToBounds()) {
                PageHeader(
                    "Discover",
                    Modifier.graphicsLayer { alpha = 1f - collapse.fraction },
                    avatarUrl = avatarUrl,
                    onAvatarClick = onOpenProfile, actions = { layoutToggle() },
                )
            }
            TextField(
            value = state.query, onValueChange = vm.setQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(MaterialTheme.shapes.small)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
            placeholder = { Text("Search movies, shows, anime") }, singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    Icon(Icons.Filled.Close, "Clear", Modifier.clickable { vm.setQuery("") }.padding(8.dp))
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent, unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            ),
        )
        LazyRow(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SearchFilter.entries) { f -> TrackrChip(f.label, selected = state.filter == f, onClick = { vm.setFilter(f) }) }
        }
        GenreChips(state.filter.type, state.genre, vm.setGenre, Modifier.padding(bottom = 12.dp))

        val blank = state.query.trim().length < 2
        if ((if (blank) state.suggestions else state.results).stale) OfflineNote(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (blank) {
                if (state.recents.isNotEmpty()) item("recents") {
                    Column(
                        Modifier.fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.History, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Recent Searches", style = MaterialTheme.typography.titleSmall)
                            }
                            Text("Clear all", Modifier.clickable { vm.clearRecents() }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.recents.forEach { r ->
                                Row(
                                    Modifier.border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall)
                                        .clickable { vm.applyRecent(r) }.padding(start = 8.dp, top = 4.dp, bottom = 4.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(r, style = MaterialTheme.typography.labelLarge)
                                    Icon(Icons.Filled.Close, "Remove $r", Modifier.size(16.dp).clickable { vm.removeRecent(r) }, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                item("browse-mode") {
                    if (state.genre == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TrackrChip("Discover", selected = state.discover, onClick = { vm.setDiscover(true) })
                        TrackrChip("Trending", selected = !state.discover, onClick = { vm.setDiscover(false) })
                    } else Text("Popular in ${state.genre.label}", style = MaterialTheme.typography.headlineSmall)
                }
                resultItems(state.suggestions, state, grid, signal, onOpenDetail, { tracking = it }, vm, vm.loadMoreSuggestions, emptyText = "No titles found.")
            } else {
                item("results-title") {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Top Matches", style = MaterialTheme.typography.headlineSmall)
                            if (state.results.items.isNotEmpty()) CountBadge(state.results.items.size)
                        }
                        Text("Sorted by relevance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                resultItems(state.results, state, grid, signal, onOpenDetail, { tracking = it }, vm, vm.loadMoreResults, emptyText = "No results for \"${state.query.trim()}\".")
            }
        }
        }
        CollapsedTitleBar(collapse.fraction, "Discover", avatarUrl, onOpenProfile) { layoutToggle() }
    }
    tracking?.let { item ->
        BrowseTrackSheet(item, state.entries[item.key], vm.trackingDetail, onDismiss = { tracking = null }) { title, status, rating, progress ->
            vm.track(title, status, rating, progress)
            tracking = null
        }
    }
}

/** A paged list of results: skeletons, then rows, then a footer that loads the next page when scrolled to. */
private fun androidx.compose.foundation.lazy.LazyListScope.resultItems(
    page: PageState,
    state: SearchUiState,
    grid: Boolean,
    signal: Boolean,
    onOpen: (MediaItem) -> Unit,
    onTrack: (MediaItem) -> Unit,
    vm: SearchActions,
    onLoadMore: () -> Unit,
    emptyText: String,
) {
    when {
        page.items.isEmpty() && page.error != null -> item("err") { ErrorState(page.error, onRetry = vm.retry) }
        page.items.isEmpty() && page.endReached -> item("empty") {
            EmptyState(Icons.Outlined.SearchOff, "Nothing found", emptyText)
        }
        page.items.isEmpty() && (page.loading || page.pages == 0) -> items(4, key = { "sk$it" }) { ListRowSkeleton(Modifier.padding(vertical = 4.dp)) }
        else -> {
            if (grid) {
                val columns = if (signal) 2 else 3
                val offset = if (signal) 1 else 0
                if (signal && page.items.isNotEmpty()) item("lead") {
                    val lead = page.items.first()
                    DiscoveryTile(lead, lead.key in state.entries, 1, onOpen, onTrack, Modifier.fillMaxWidth(), wide = true)
                }
                val rows = (page.items.size - offset + columns - 1) / columns
                items(rows, key = { page.items[offset + it * columns].key }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(columns) { column ->
                            val index = offset + row * columns + column
                            val title = page.items.getOrNull(index)
                            if (title == null) Spacer(Modifier.weight(1f))
                            else DiscoveryTile(
                                title, title.key in state.entries, index + 1, onOpen, onTrack, Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else items(page.items, key = { it.key }) { item ->
                val entry = state.entries[item.key]
                MediaResultCard(
                    item, entry, onClick = { onOpen(item) },
                    onTrack = { onTrack(item) },
                    onMarkCompleted = { entry?.let { vm.markCompleted(item, it) } },
                )
            }
            if (!page.endReached || page.error != null) item("more") {
                PagingFooter(page, onLoadMore, vm.retry, Modifier.fillMaxWidth().padding(8.dp))
            }
        }
    }
}

@Composable
private fun DiscoveryTile(
    item: MediaItem,
    inLibrary: Boolean,
    rank: Int,
    onOpen: (MediaItem) -> Unit,
    onTrack: (MediaItem) -> Unit,
    modifier: Modifier,
    wide: Boolean = false,
) {
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val colors = MaterialTheme.colorScheme
    Column(modifier.trackrPressClick({ onOpen(item) }, hold = { onTrack(item) }), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box {
            PosterImage(
                if (wide) item.backdropUrl ?: item.posterUrl else item.posterUrl, Modifier.fillMaxWidth(),
                aspect = when { wide -> 2.25f; signal -> 1.15f; else -> 2f / 3f },
            )
            if (signal) {
                Text(
                    rank.toString().padStart(2, '0'),
                    Modifier.background(colors.primary).padding(horizontal = 7.dp, vertical = 3.dp),
                    color = colors.onPrimary, style = MaterialTheme.typography.titleLarge,
                )
            }
            TonalIconButtonSmall(
                { onTrack(item) }, Modifier.align(Alignment.TopEnd).padding(4.dp), size = 42.dp,
            ) {
                Icon(
                    if (inLibrary) Icons.Filled.Bookmark else Icons.Outlined.BookmarkAdd,
                    if (inLibrary) "Edit ${item.title}" else "Track ${item.title}", tint = colors.primary,
                )
            }
        }
        Text(
            if (signal) item.title.uppercase() else item.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = if (signal) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
        )
        Text(
            listOfNotNull(item.type.label, item.year?.toString()).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
        )
    }
}
