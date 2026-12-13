package com.trackr.app.ui.screens.social

import androidx.lifecycle.ViewModel
import com.trackr.app.data.repository.CompanionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CompanionViewModel @Inject constructor(val repo: CompanionRepository) : ViewModel() {
    val userId get() = repo.currentUserId
}
