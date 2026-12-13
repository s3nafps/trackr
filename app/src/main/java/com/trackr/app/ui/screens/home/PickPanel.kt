package com.trackr.app.ui.screens.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.trackr.app.domain.model.*
import com.trackr.app.domain.util.*
import com.trackr.app.ui.components.*
import com.trackr.app.ui.theme.*
import kotlinx.coroutines.CancellationException

private enum class Tool(val label: String) {
    Tonight("Tonight’s Pick"), Random("Surprise me"), Gems("Hidden gems"), Anime("Seasonal anime")
}

@Composable
internal fun PickPanel(state: HomeUiState, chart: suspend (Boolean) -> List<MediaItem>, open: (MediaItem) -> Unit, add: (MediaItem) -> Unit, featured: Set<String>) {
    var tool by rememberSaveable { mutableStateOf(Tool.Tonight) }
    var filters by rememberSaveable { mutableStateOf(false) }
    val signal = LocalAppStyle.current == AppStyle.SIGNAL
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (signal) "THE SHORTLIST" else "What’s on tonight?", style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f))
            if (tool == Tool.Tonight) TextButton({ filters = !filters }) { Text(if (filters) "Done" else "Mood & time") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tool.entries.forEach { FilterChip(it == tool, { tool = it }, { Text(it.label) }) }
        }
        key(tool) {
            if (tool == Tool.Gems || tool == Tool.Anime) {
                val seasonal = tool == Tool.Anime
                var result by remember { mutableStateOf<Load<List<MediaItem>>>(Load.Loading) }
                var retry by remember { mutableIntStateOf(0) }
                LaunchedEffect(retry) {
                    result = Load.Loading
                    result = try { Load.Success(chart(seasonal).distinctBy { it.key }) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { Load.Failure("Couldn’t load the chart.") }
                }
                val now = java.time.LocalDate.now()
                val season = listOf("Winter", "Spring", "Summer", "Fall")[(now.monthValue - 1) / 3]
                Text(if (seasonal) "$season ${now.year}  ·  Ranked by AniList popularity" else "Movies rated 7.5+ with 100–1,500 votes on TMDB",
                    style = MaterialTheme.typography.bodySmall)
                when (val r = result) {
                    Load.Loading -> PosterCarouselSkeleton()
                    is Load.Failure -> ErrorState(r.message, { retry++ })
                    is Load.Success -> if (r.data.isEmpty()) Text("No titles available yet.") else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(r.data, key = { it.key }) { MediaPoster(it, it.key in state.listKeys, open, add) }
                    }
                }
            } else {
                var mood by rememberSaveable { mutableStateOf(Mood.Any) }
                var limit by rememberSaveable { mutableStateOf<Int?>(null) }
                val surprise = tool == Tool.Random
                if (!surprise && filters) {
                    Options(Mood.entries, mood, { it.name }) { mood = it }
                    Options(listOf(null, 30, 60, 90, 120, 180), limit, { n -> n?.let { "$it min" } ?: "Any length" }) { limit = it }
                }
                val pool = remember(state.entries, state.metadata, state.sections, state.forYou, mood, limit, featured) {
                    val extras = if (surprise) emptyList() else state.forYou.items + state.sections.values.flatMap { it.items.take(15) }
                    val pool = tonightPool(state.entries.values, state.metadata, extras, mood, limit)
                    pool.sortedBy { it.key in featured && it.key !in state.entries }
                }
                var chosen by rememberSaveable(mood, limit) { mutableStateOf<String?>(null) }
                val pick = pool.find { it.key == chosen } ?: if (surprise) null else pool.firstOrNull()
                if (pool.isEmpty()) {
                    Text(if (surprise) "Save a title to Plan to Watch to draw a random pick." else "Try another mood or allow more time.")
                } else {
                    if (pick != null) {
                        Row(Modifier.fillMaxWidth().background(colors.surfaceContainer, MaterialTheme.shapes.medium)
                            .trackrPressClick({ open(pick) }, hold = { add(pick) }).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PosterImage(pick.posterUrl, Modifier.width(68.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(pick.title, style = MaterialTheme.typography.titleMedium)
                                val duration = pick.runtimeMinutes?.let { "$it min" } ?: "≈ ${WatchTime.typicalRuntime(pick.type)} min"
                                Text(pick.type.label + " · " + duration + if (pick.type == MediaType.MOVIE) "" else " per episode",
                                    style = MaterialTheme.typography.bodySmall)
                                Text(if (pick.key in state.entries) "From Plan to Watch"
                                    else state.forYou.reasons[pick.key]?.let { "Because you watched $it" } ?: pick.genres.take(2).joinToString(" · "),
                                    style = MaterialTheme.typography.labelMedium, color = colors.primary)
                            }
                        }
                    }
                    if (pool.size > 1 || pick == null) TextButton({ chosen = pool.filterNot { it.key == pick?.key }.random().key }) {
                        Text(if (pick == null) "Draw from my watchlist" else "Pick another")
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> Options(options: List<T>, active: T, label: (T) -> String, change: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { option ->
            TextButton({ change(option) }, colors = ButtonDefaults.textButtonColors(
                containerColor = if (option == active) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                contentColor = if (option == active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )) { Text(label(option)) }
        }
    }
}
