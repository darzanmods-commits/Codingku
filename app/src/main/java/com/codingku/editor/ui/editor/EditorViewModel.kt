package com.codingku.editor.ui.editor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.codingku.editor.data.model.OpenFile
import com.codingku.editor.data.workspace.WorkspaceManager
import com.codingku.editor.editor.Languages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class EditorUiState(
    val tabs: List<OpenFile> = emptyList(),
    val activePath: String? = null
) {
    val activeFile: OpenFile? get() = tabs.firstOrNull { it.path == activePath }
    val hasUnsaved: Boolean get() = tabs.any { it.isDirty }
}

class EditorViewModel(app: Application) : AndroidViewModel(app) {

    private val root = File(app.getExternalFilesDir(null), "Codingku")
    private val ws = WorkspaceManager(root)

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    fun workspaceRoot(): File = root

    fun openFile(file: File) {
        val path = file.absolutePath
        val current = _uiState.value
        if (current.tabs.any { it.path == path }) {
            _uiState.value = current.copy(activePath = path)
            return
        }
        val content = ws.read(file)
        val lang = Languages.fromFileName(file.name)
        val of = OpenFile(path, file.name, lang, content, content)
        _uiState.value = current.copy(tabs = current.tabs + of, activePath = path)
    }

    fun openPath(path: String) = openFile(File(path))

    fun setActive(path: String) {
        if (_uiState.value.tabs.any { it.path == path }) {
            _uiState.value = _uiState.value.copy(activePath = path)
        }
    }

    fun updateActiveContent(content: String) {
        val s = _uiState.value
        val active = s.activePath ?: return
        _uiState.value = s.copy(
            tabs = s.tabs.map { if (it.path == active) it.copy(content = content) else it }
        )
    }

    fun saveActive(): Boolean {
        val s = _uiState.value
        val active = s.activeFile ?: return false
        ws.write(File(active.path), active.content)
        _uiState.value = s.copy(
            tabs = s.tabs.map { if (it.path == active.path) it.copy(savedContent = active.content) else it }
        )
        return true
    }

    fun saveAll() {
        val s = _uiState.value
        s.tabs.forEach { ws.write(File(it.path), it.content) }
        _uiState.value = s.copy(tabs = s.tabs.map { it.copy(savedContent = it.content) })
    }

    fun closeTab(path: String) {
        val s = _uiState.value
        val remaining = s.tabs.filter { it.path != path }
        val newActive = if (s.activePath == path) remaining.lastOrNull()?.path else s.activePath
        _uiState.value = s.copy(tabs = remaining, activePath = newActive)
    }
}
