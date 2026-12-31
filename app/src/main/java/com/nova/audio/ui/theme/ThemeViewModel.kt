package com.nova.audio.ui.theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nova.audio.data.DEFAULT_THEME_INDEX
import com.nova.audio.data.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Owns the persisted gradient theme index so every screen shares one source of truth. */
class ThemeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = UserPreferencesRepository(application)

    val themeIndex: StateFlow<Int> = preferences.themeIndex.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DEFAULT_THEME_INDEX,
    )

    fun selectTheme(index: Int) {
        if (index !in NovaGradientThemes.indices) return
        viewModelScope.launch { preferences.setThemeIndex(index) }
    }
}
