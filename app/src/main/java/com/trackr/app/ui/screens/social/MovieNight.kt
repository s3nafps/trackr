package com.trackr.app.ui.screens.social

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.trackr.app.data.repository.Night
import com.trackr.app.domain.model.*
import com.trackr.app.ui.components.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MovieNight(
    list: SharedList, titles: List<MediaItem>, close: () -> Unit, vm: CompanionViewModel = hiltViewModel(),
) {
    val repo = vm.repo
    val me = vm.userId
    val members = list.members.mapTo(mutableSetOf()) { it.id }
    var night by remember { mutableStateOf(Night(emptyList(), null)) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    fun refresh(change: suspend () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                change()
                night = repo.night(list.id)
                failure = null
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failure = "Movie Night unavailable. Check your connection and refresh." }
            finally { busy = false }
        }
    }
    LaunchedEffect(list.id) { refresh() }
    val mine = night.votes.filter { it.userId == me }.associate { it.key to it.picked }
    val next = titles.firstOrNull { it.key !in mine }
    fun vote(item: MediaItem, yes: Boolean) = refresh { repo.vote(list.id, item, yes) }
    fun schedule(item: MediaItem) {
        val now = ZonedDateTime.now()
        DatePickerDialog(context, { _, y, m, day ->
            TimePickerDialog(context, { _, hour, minute ->
                val time = LocalDate.of(y, m + 1, day).atTime(hour, minute).atZone(now.zone).toInstant().toEpochMilli()
                if (time <= System.currentTimeMillis()) failure = "Choose a future time."
                else refresh { repo.schedule(list.id, item, time) }
            }, 20, 0, android.text.format.DateFormat.is24HourFormat(context)).show()
        }, now.year, now.monthValue - 1, now.dayOfMonth).apply { datePicker.minDate = System.currentTimeMillis() }.show()
    }
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Movie Night", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    TextButton({ refresh() }, enabled = !busy) { Text(if (busy) "Updating…" else "Refresh") }
                }
                Text("${list.name} · Votes are visible to the group. Add a title to this list to nominate it.")
                failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            night.party?.let { party ->
                val target = titles.find { it.key == party.key } ?: return@let
                item {
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp)) {
                        Text(target.title, style = MaterialTheme.typography.titleLarge)
                        Text(Instant.ofEpochMilli(party.starts).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm z")))
                        Row {
                            TextButton({
                                AddToCalendar.add(context, "Movie Night · ${target.title}", null, null, party.starts, false,
                                    durationMinutes = target.runtimeMinutes ?: 120)
                            }) { Text("Add calendar reminder") }
                            if (me == list.ownerId) TextButton({ refresh { repo.cancel(list.id) } }, enabled = !busy) { Text("Cancel") }
                        }
                        Text("Set your alert in Calendar. Changes here won’t update calendar copies.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (next != null) item(key = "swipe-${next.key}") {
                Text("Swipe together", style = MaterialTheme.typography.titleLarge)
                Text("Left to pass, right to vote yes", style = MaterialTheme.typography.bodySmall)
                var x by remember { mutableFloatStateOf(0f) }
                Column(Modifier.fillMaxWidth().graphicsLayer { translationX = x; rotationZ = x / 45 }
                    .pointerInput(next.key, busy) {
                        if (!busy) detectHorizontalDragGestures(
                            onDragCancel = { x = 0f },
                            onDragEnd = {
                                if (kotlin.math.abs(x) > 72.dp.toPx()) vote(next, x > 0)
                                x = 0f
                            },
                        ) { change, dx -> change.consume(); x += dx }
                    }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PosterImage(next.posterUrl, Modifier.width(128.dp))
                    Text(next.title, style = MaterialTheme.typography.titleMedium)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    OutlinedButton({ vote(next, false) }, enabled = !busy) { Text("Pass") }
                    Button({ vote(next, true) }, enabled = !busy) { Text("Yes") }
                }
            }
            items(titles.sortedByDescending { night.yes(it.key).size }, key = { it.key }) { title ->
                HorizontalDivider()
                val yes = night.yes(title.key)
                Text(title.title, style = MaterialTheme.typography.titleMedium)
                Text(if (night.matched(title.key, members)) "Everyone’s in!" else "${yes.size} of ${members.size} voted yes",
                    color = MaterialTheme.colorScheme.primary)
                Row {
                    TextButton({ vote(title, mine[title.key] != true) }, enabled = !busy) {
                        Text(if (mine[title.key] == true) "Change to pass" else "Vote yes")
                    }
                    if (me == list.ownerId) TextButton({ schedule(title) }, enabled = !busy) {
                        Text(if (night.party == null) "Schedule" else "Replace party")
                    }
                }
            }
        }
    }
}
