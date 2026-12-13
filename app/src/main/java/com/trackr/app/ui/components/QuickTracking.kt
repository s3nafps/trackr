package com.trackr.app.ui.components

import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackr.app.data.repository.ListRepository
import com.trackr.app.data.repository.MediaRepository
import com.trackr.app.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class QuickTrackViewModel @Inject constructor(private val lists: ListRepository, val media: MediaRepository) : ViewModel() {
    suspend fun entry(item: MediaItem) = lists.entry(item).first()
    fun save(item: MediaItem, status: ListStatus, rating: Int?, progress: Int) {
        viewModelScope.launch { lists.save(item, status, rating, progress) }
    }
}

private val LocalTrack = staticCompositionLocalOf<((MediaItem) -> Unit)?> { null }

/** On friend and shared screens the viewer edits their own library, never the other person's progress. */
@Composable
fun quickAction(item: MediaItem): (() -> Unit)? = LocalTrack.current?.let { show -> { show(item) } }

@Composable
fun QuickTracking(user: String?, vm: QuickTrackViewModel = hiltViewModel(), content: @Composable () -> Unit) {
    var target by remember(user) { mutableStateOf<MediaItem?>(null) }
    val show: (MediaItem) -> Unit = remember(user) { { item -> target = item } }
    CompositionLocalProvider(LocalTrack provides show, content = content)
    target?.let { item ->
        val ensure = rememberNotificationPermission {}
        var entry by remember(item.key) { mutableStateOf<Load<ListEntry?>>(Load.Loading) }
        LaunchedEffect(item.key) { entry = Load.Success(vm.entry(item)) }
        val loaded = entry as? Load.Success
        if (loaded != null) {
            BrowseTrackSheet(item, loaded.data, vm.media::trackingDetail, { target = null }) { title, status, rating, progress ->
                vm.save(title, status, rating, progress)
                target = null
                if (status == ListStatus.WATCHING) ensure {}
            }
        }
    }
}
