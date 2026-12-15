package com.codingku.editor.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codingku.editor.data.prefs.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = UserPreferences(app)

    val themeMode = prefs.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")
    val fontSize = prefs.fontSize.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 14)
    val aiApiKey = prefs.aiApiKey.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val aiBaseUrl = prefs.aiBaseUrl.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val aiModel = prefs.aiModel.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val runEndpoint = prefs.runEndpoint.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val wordWrap = prefs.wordWrap.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val showLineNumbers = prefs.showLineNumbers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setThemeMode(v: String) = viewModelScope.launch { prefs.setThemeMode(v) }
    fun setFontSize(v: Int) = viewModelScope.launch { prefs.setFontSize(v) }
    fun setAiApiKey(v: String) = viewModelScope.launch { prefs.setAiApiKey(v) }
    fun setAiBaseUrl(v: String) = viewModelScope.launch { prefs.setAiBaseUrl(v) }
    fun setAiModel(v: String) = viewModelScope.launch { prefs.setAiModel(v) }
    fun setRunEndpoint(v: String) = viewModelScope.launch { prefs.setRunEndpoint(v) }
    fun setWordWrap(v: Boolean) = viewModelScope.launch { prefs.setWordWrap(v) }
    fun setShowLineNumbers(v: Boolean) = viewModelScope.launch { prefs.setShowLineNumbers(v) }
}
