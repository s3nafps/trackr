package com.trackr.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackr.app.data.repository.userMessage
import com.trackr.app.data.update.UpdateCheck
import com.trackr.app.data.update.UpdateInfo
import com.trackr.app.data.update.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UpdateUiState(
    /** A newer release to offer; the dialog shows while this is set. */
    val available: UpdateInfo? = null,
    val checking: Boolean = false,
    /** The result of a check started from About ("up to date", or why it failed). */
    val message: String? = null,
)

/** Activity-scoped: checks on launch, and About reaches the same instance so its result opens the same dialog. */
@HiltViewModel
class UpdateViewModel @Inject constructor(private val updates: UpdateRepository) : ViewModel() {
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun onOpen() {
        if (_state.value.available == null) check(manual = false)
    }

    private var job: Job? = null

    /** From About, or a tap on the "update available" notification: always asks GitHub and shows the result. */
    fun checkNow() = check(manual = true)

    private fun check(manual: Boolean) {
        // A manual check replaces a running automatic one (which may be throttled and show nothing).
        if (job?.isActive == true) {
            if (!manual) return
            job?.cancel()
        }
        _state.update { it.copy(checking = true, message = null) }
        job = viewModelScope.launch {
            val result = try {
                if (manual) updates.check(true) else updates.available()?.let { UpdateCheck.Available(it) } ?: UpdateCheck.UpToDate
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A failed automatic check stays silent; it is tried again on a later launch.
                _state.update { it.copy(checking = false, message = if (manual) "Couldn't check for updates: ${e.userMessage()}" else null) }
                return@launch
            }
            _state.update {
                when (result) {
                    is UpdateCheck.Available -> it.copy(checking = false, available = result.info)
                    UpdateCheck.UpToDate -> it.copy(checking = false, message = if (manual) "You have the latest version." else null)
                    UpdateCheck.Skipped -> it.copy(checking = false)
                }
            }
        }
    }

    fun later() = _state.update { it.copy(available = null) }
}
