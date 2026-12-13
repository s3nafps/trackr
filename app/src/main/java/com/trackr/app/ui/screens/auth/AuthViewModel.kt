package com.trackr.app.ui.screens.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackr.app.data.remote.GoogleSignIn
import com.trackr.app.data.remote.GoogleSignInError
import com.trackr.app.data.repository.AuthRepository
import com.trackr.app.data.repository.ProfileRepository
import com.trackr.app.domain.model.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AppState {
    data object Loading : AppState
    data object SignedOut : AppState
    data class NeedsUsername(val profile: Profile) : AppState
    data class Ready(val profile: Profile?) : AppState
}

data class AuthUiState(
    val app: AppState = AppState.Loading,
    val busy: Boolean = false,
    val error: String? = null,
    val deletingAccount: Boolean = false,
    val deleteError: String? = null,
    /** Sign-out stopped because this many edits couldn't be saved to the account (offline); null otherwise. */
    val unsyncedOnSignOut: Int? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val profiles: ProfileRepository,
    private val lists: com.trackr.app.data.repository.ListRepository,
    private val airing: com.trackr.app.data.repository.AiringRepository,
    private val prefs: com.trackr.app.data.local.UserPrefs? = null,
) : ViewModel() {
    val me: StateFlow<Profile?> = profiles.me

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val userId = status.session.user?.id ?: auth.currentUserId
                        pullListOnce(userId)
                        loadProfile(userId)
                    }
                    is SessionStatus.NotAuthenticated -> {
                        pulledFor = null // signing back in pulls the list again
                        _state.update { it.copy(app = AppState.SignedOut) }
                    }
                    is SessionStatus.Initializing -> Unit
                    // Network trouble while refreshing: keep the user in the app (offline use).
                    else -> if (_state.value.app is AppState.Loading) {
                        _state.update { it.copy(app = AppState.Ready(null)) }
                    }
                }
            }
        }
    }

    /** The account whose list was last pulled; token refreshes re-emit Authenticated and shouldn't sync again. */
    private var pulledFor: String? = null

    /**
     * Brings the account's list down from the server once per sign-in (and once per app start), so signing back in
     * restores everything sign-out wiped from this device. Runs beside the profile load so the app opens at once.
     */
    private fun pullListOnce(userId: String?) {
        if (userId == null || userId == pulledFor) return
        pulledFor = userId
        viewModelScope.launch { runCatching { lists.sync() }.onFailure { if (pulledFor == userId) pulledFor = null } }
    }

    private suspend fun loadProfile(userId: String?) {
        if (userId == null) {
            _state.update { it.copy(app = AppState.Ready(null)) }
            return
        }
        val next = try {
            val p = profiles.loadMe()
            if (p.usernameSet) AppState.Ready(p) else AppState.NeedsUsername(p)
        } catch (e: Exception) {
            AppState.Ready(null) // offline / transient: don't block the app
        }
        _state.update { it.copy(app = next, busy = false) }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val result = GoogleSignIn.getIdToken(activityContext)
                auth.signInWithGoogle(result)
                _state.update { it.copy(busy = false) }
            } catch (e: GoogleSignInError.Cancelled) {
                _state.update { it.copy(busy = false) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "Sign-in failed") }
            }
        }
    }

    fun submitUsername(username: String) {
        val current = _state.value.app as? AppState.NeedsUsername ?: return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val updated = profiles.setUsername(current.profile.id, username)
                _state.update { it.copy(app = AppState.Ready(updated), busy = false) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "Could not save username") }
            }
        }
    }

    /**
     * Pushes pending edits, then signs out and wipes this account's data from the device. When edits are still unsaved
     * (offline), it stops and asks first ([AuthUiState.unsyncedOnSignOut]); [force] signs out anyway.
     */
    fun signOut(force: Boolean = false) {
        // Login stays disabled (busy) until the wipe finishes, so a new account can't sign in and then be wiped.
        _state.update { it.copy(busy = true, unsyncedOnSignOut = null) }
        viewModelScope.launch {
            runCatching { lists.sync() }
            if (!force) {
                val pending = runCatching { lists.pendingChanges() }.getOrDefault(0)
                if (pending > 0) {
                    _state.update { it.copy(busy = false, unsyncedOnSignOut = pending) }
                    return@launch
                }
            }
            runCatching { auth.signOut() }
            wipeLocal()
        }
    }

    /** "Stay signed in" on the unsaved-changes warning. */
    fun keepSignedIn() = _state.update { it.copy(unsyncedOnSignOut = null) }

    /** Permanently deletes the account; on success wipes this device like [signOut], on failure keeps everything. */
    fun deleteAccount() {
        if (_state.value.deletingAccount) return
        // busy also gates login, which appears as soon as the session ends but before the wipe finishes.
        _state.update { it.copy(deletingAccount = true, deleteError = null, busy = true) }
        viewModelScope.launch {
            try {
                auth.deleteAccount()
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        deletingAccount = false, busy = false,
                        deleteError = "Couldn't delete your account. Check your connection and try again.",
                    )
                }
                return@launch
            }
            wipeLocal()
            _state.update { it.copy(deletingAccount = false) }
        }
    }

    fun dismissDeleteError() = _state.update { it.copy(deleteError = null) }

    /** Clears this account's local data, then re-enables login. */
    private suspend fun wipeLocal() {
        try {
            runCatching { lists.clearLocal() }
            runCatching { airing.clearAll() }
            runCatching { prefs?.clearCompanionData() }
            profiles.clearMe()
        } finally {
            _state.update { it.copy(busy = false) }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }
}
