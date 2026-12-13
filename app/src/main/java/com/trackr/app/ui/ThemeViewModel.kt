package com.trackr.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trackr.app.data.local.UserPrefs
import com.trackr.app.ui.theme.AppStyle
import com.trackr.app.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(private val prefs: UserPrefs) : ViewModel() {
    val design = prefs.design.stateIn(viewModelScope, SharingStarted.Eagerly, com.trackr.app.ui.theme.Personalization())
    fun setDesign(value: com.trackr.app.ui.theme.Personalization) { viewModelScope.launch { prefs.setDesign(value) } }

    val style = prefs.appStyle.stateIn(viewModelScope, SharingStarted.Eagerly, AppStyle.CINEMA)
    fun setStyle(style: AppStyle) { viewModelScope.launch { prefs.setAppStyle(style) } }

    val mode: StateFlow<ThemeMode> = prefs.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)
}
