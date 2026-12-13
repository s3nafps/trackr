package com.trackr.app.ui.screens.profile

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.trackr.app.data.history.WatchHistoryRepository
import com.trackr.app.data.local.UserPrefs
import com.trackr.app.data.meta.TitleMetaRepository
import com.trackr.app.data.repository.*
import com.trackr.app.domain.model.*
import com.trackr.app.domain.util.*
import com.trackr.app.ui.components.PosterImage
import com.trackr.app.ui.components.quickAction
import com.trackr.app.ui.components.trackrPressClick
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.*
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

@HiltViewModel
class InsightsViewModel @Inject constructor(
    lists: ListRepository, history: WatchHistoryRepository, meta: TitleMetaRepository, media: MediaRepository,
    val companions: CompanionRepository, val prefs: UserPrefs,
) : ViewModel() {
    val entries = lists.entries
    private val selected = MutableStateFlow(YearMonth.now())
    fun select(month: YearMonth) { selected.value = month }
    val log = combine(history.all, meta.all, selected) { rows, info, month ->
        month to monthLog(month, rows, info, ZoneId.systemDefault())
    }.flowOn(Dispatchers.Default)
    // Reuse local title metadata. A Profile visit must never trigger hundreds of online detail requests.
    @OptIn(ExperimentalCoroutinesApi::class)
    val known = lists.entries.map { list ->
        list.filter { WatchTime.viewings(it) > 0 }.sortedByDescending { it.updatedAt }.take(200)
    }.distinctUntilChanged().mapLatest { watched ->
        val details = watched.mapNotNull { media.cachedDetail(it) }
        details.size to credits(details)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to emptyMap())

    fun save(showcase: Showcase, done: (String) -> Unit) {
        viewModelScope.launch {
            try {
                prefs.saveShowcase(showcase)
            } catch (e: java.io.IOException) {
                done("Couldn’t save your profile. Check available storage and retry.")
                return@launch
            }
            try {
                companions.publish(showcase)
                try { prefs.clearPublishedShowcase(showcase.userId) } catch (_: java.io.IOException) { /* Safe to resend */ }
                done("Shared with friends")
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { done("Saved on this device. Open Edit to retry sharing.") }
        }
    }
}

@Composable
internal fun Insights(profile: Profile?, state: ProfileUiState, vm: InsightsViewModel = hiltViewModel()) {
    val entries by vm.entries.collectAsStateWithLifecycle(emptyList())
    val known by vm.known.collectAsStateWithLifecycle()
    val log by vm.log.collectAsStateWithLifecycle(null)
    val context = LocalContext.current
    if (profile != null) key(profile.id) { MyShowcase(profile.id, entries, vm) }
    log?.let { (month, report) ->
        val label = month.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton({ vm.select(month.minusMonths(1)) }) { Text("Prev") }
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton({ vm.select(month.plusMonths(1)) }, enabled = month < YearMonth.now()) { Text("Next") }
            }
            MonthGrid(month, report)
            Text(report.summary(), style = MaterialTheme.typography.bodyMedium)
            Text("${report.days.size} active days · Based on logged watch history", style = MaterialTheme.typography.bodySmall)
            TextButton({
                val message = "My Trackr · $label\n${report.summary()}\n${report.titles} titles across ${report.days.size} active days"
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message), "Share report"))
            }, enabled = report.days.isNotEmpty()) { Text("Share month") }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Taste DNA", style = MaterialTheme.typography.headlineSmall)
        val favoriteGenres = state.genres.top.take(3).joinToString(" · ") { it.genre }
        if (favoriteGenres.isNotEmpty()) Text(favoriteGenres, color = MaterialTheme.colorScheme.primary)
        known.second.forEach { (section, names) ->
            Text(section, style = MaterialTheme.typography.titleSmall)
            Text(names.joinToString("  ·  ") { (name, count) -> "$name ×$count" }, style = MaterialTheme.typography.bodySmall)
        }
        Text(if (known.first == 0) "Open watched titles to discover your most frequent credits."
            else "Credits from ${known.first} watched titles cached on this device.", style = MaterialTheme.typography.bodySmall)
        val finished = entries.count { it.status == ListStatus.COMPLETED }
        val badges = listOf(1, 5, 10, 25, 50, 100, 250, 500, 1000)
        val target = badges.firstOrNull { it > finished }
        Text("Milestones", style = MaterialTheme.typography.titleLarge)
        Text("$finished titles completed" +
            (target?.let { " · ${it - finished} to reach $it" } ?: ""))
        if (target != null) com.trackr.app.ui.components.TrackrProgressBar(finished.toFloat() / target)
    }
}

@Composable
internal fun MonthGrid(month: YearMonth, log: MonthLog) {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val colors = MaterialTheme.colorScheme
    Row { listOf("M","T","W","T","F","S","S").forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall) } }
    repeat((offset + month.lengthOfMonth() + 6) / 7) { week ->
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(7) { col ->
                val day = week * 7 + col - offset + 1
                if (day !in 1..month.lengthOfMonth()) {
                    Spacer(Modifier.weight(1f))
                } else {
                    val n = log.days[day] ?: 0
                    val strength = when (n) {
                        0 -> 0f
                        1 -> .25f
                        2 -> .72f
                        else -> 1f
                    }
                    val color = androidx.compose.ui.graphics.lerp(colors.surfaceContainer, colors.primary, strength)
                    Box(Modifier.weight(1f).height(28.dp).background(color, MaterialTheme.shapes.extraSmall)
                        .semantics { contentDescription = "${month.atDay(day)}, $n watched" }, contentAlignment = Alignment.Center) {
                        Text("$day", color = if (n >= 2) colors.onPrimary else colors.onSurface, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShowcaseArt(data: Showcase, entries: List<ListEntry>, open: ((ListEntry) -> Unit)? = null) {
    val byKey = remember(entries) { entries.associateBy { it.key } }
    val pins = data.pins.mapNotNull { byKey[it] }
    byKey[data.banner]?.let { PosterImage(it.backdropUrl ?: it.posterUrl, Modifier.fillMaxWidth(), contentDescription = it.title, aspect = 3f) }
    if (pins.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        pins.forEach { e ->
            val hold = quickAction(e.summary())
            PosterImage(e.posterUrl, Modifier.weight(1f).trackrPressClick({ if (open == null) hold?.invoke() else open(e) }, hold = hold),
                contentDescription = e.title)
        }
        repeat(4 - pins.size) { Spacer(Modifier.weight(1f)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyShowcase(id: String, entries: List<ListEntry>, vm: InsightsViewModel) {
    var message by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(Showcase(id)) }
    var draft by remember { mutableStateOf<Showcase?>(null) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        val pending = vm.prefs.showcase(id)
        if (pending != null) message = "Saved on this device. Open Edit to retry sharing."
        saved = pending ?: try { vm.companions.showcase(id) }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { Showcase(id) }
        ready = true
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Favorite four", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton({ draft = saved }, enabled = ready && !saving && (entries.isNotEmpty() || saved.pins.isNotEmpty() || saved.banner != null)) { Text("Edit") }
        }
        if (saved.pins.isEmpty()) Text("Pick a banner and pin up to four titles from your library.", style = MaterialTheme.typography.bodySmall)
        ShowcaseArt(saved, entries)
        if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
    }
    draft?.let { current ->
        var search by remember { mutableStateOf("") }
        ModalBottomSheet({ draft = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.padding(horizontal = 16.dp).fillMaxHeight(.85f)) {
                Text("Edit favorites · ${current.pins.size}/4", style = MaterialTheme.typography.titleLarge)
                Text("Your friends can see your choices.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(search, { search = it }, label = { Text("Find in library") }, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.weight(1f)) {
                    items(entries.filter { it.title.contains(search, true) }, key = { it.key }) { entry ->
                        val pinned = entry.key in current.pins
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(pinned, { on -> draft = current.copy(pins = if (on) current.pins + entry.key else current.pins - entry.key) },
                                enabled = pinned || current.pins.size < 4)
                            Text(entry.title, Modifier.weight(1f))
                            val banner = current.banner == entry.key
                            TextButton({ draft = current.copy(banner = if (banner) null else entry.key) }) { Text(if (banner) "✓ Banner" else "Banner") }
                        }
                    }
                }
                Row {
                    TextButton({ draft = Showcase(id) }) { Text("Clear") }
                    Button({
                        saved = current
                        draft = null
                        saving = true
                        message = "Saving…"
                        vm.save(current) { message = it; saving = false }
                    }) { Text("Save and share") }
                }
            }
        }
    }
}
