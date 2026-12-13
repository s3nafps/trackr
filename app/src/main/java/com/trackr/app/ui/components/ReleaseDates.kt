package com.trackr.app.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.trackr.app.data.local.UserPrefs
import com.trackr.app.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class DatesViewModel @Inject constructor(private val prefs: UserPrefs) : ViewModel() {
    fun dates(user: String) = prefs.dates(user)
    fun change(user: String, value: ReleaseDate, remove: Boolean) {
        viewModelScope.launch { prefs.changeDate(user, value, remove) }
    }
}

@Composable
private fun dates(vm: DatesViewModel, user: String): List<ReleaseDate> {
    val flow = remember(user) { vm.dates(user) }
    return flow.collectAsStateWithLifecycle(emptyList()).value
}

@Composable
fun SavedDates(open: (MediaItem) -> Unit, vm: DatesViewModel = hiltViewModel()) {
    val user = LocalProfile.current?.id ?: return
    val today = LocalDate.now()
    val dates = dates(vm, user).filter { it.day >= today.toEpochDay() }.sortedBy { it.day }
    val leaving = dates.filter { it.kind == ReleaseKind.Leaving && it.day <= today.plusDays(30).toEpochDay() }
    val anime = dates.filter { it.kind != ReleaseKind.Leaving }
    for ((label, group) in listOf("Leaving soon" to leaving, "Sub & dub releases" to anime)) {
        if (group.isNotEmpty()) Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.titleLarge)
            Text("Dates you saved", style = MaterialTheme.typography.bodySmall)
            group.forEach { date ->
                Row(Modifier.fillMaxWidth().clickable { open(date.item) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(date.item.title, style = MaterialTheme.typography.titleSmall)
                        Text(listOf(date.kind.name, date.note).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(date.label(), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

private fun ReleaseDate.label() = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("d MMM yyyy"))

@Composable
fun EditDates(item: MediaItem, vm: DatesViewModel = hiltViewModel()) {
    val user = LocalProfile.current?.id ?: return
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    val dates = dates(vm, user).filter { it.item.key == item.key }
    val anime = item.type == MediaType.ANIME
    TextButton({ show = true }, Modifier.padding(horizontal = 6.dp)) {
        Text((if (anime) "Track sub, dub or leaving dates" else "Track a streaming end date") + if (dates.isEmpty()) "" else " (${dates.size})")
    }
    if (!show) return
    var note by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = { show = false }, title = { Text("My release dates") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("These dates stay on this device until you sign out. Leaving dates appear on Home in the final 30 days.")
            dates.forEach { date ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${date.kind} · ${date.note} · ${date.label()}", Modifier.weight(1f))
                    TextButton({ vm.change(user, date, true) }) { Text("Remove") }
                }
            }
            OutlinedTextField(note, { note = it.take(60) }, label = { Text(if (anime) "Service or episode" else "Service") }, singleLine = true)
            ReleaseKind.entries.filter { anime || it == ReleaseKind.Leaving }.forEach { kind ->
                TextButton({
                    val today = LocalDate.now()
                    DatePickerDialog(context, { _, y, m, day ->
                        val value = ReleaseDate(item.copy(overview = null), kind, note.trim(), LocalDate.of(y, m + 1, day).toEpochDay())
                        vm.change(user, value, false)
                        note = ""
                    }, today.year, today.monthValue - 1, today.dayOfMonth).apply {
                        datePicker.minDate = System.currentTimeMillis()
                    }.show()
                }) { Text("Choose ${kind.name.lowercase()} date") }
            }
        }
    }, confirmButton = { TextButton({ show = false }) { Text("Done") } })
}
