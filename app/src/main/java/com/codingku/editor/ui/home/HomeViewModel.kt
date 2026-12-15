package com.codingku.editor.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codingku.editor.data.workspace.FileItem
import com.codingku.editor.data.workspace.WorkspaceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class HomeUiState(
    val currentDir: File,
    val files: List<FileItem>,
    val rootPath: String
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val root = File(app.getExternalFilesDir(null), "Codingku")
    private val ws = WorkspaceManager(root)

    private val _uiState = MutableStateFlow(HomeUiState(root, ws.list(root), root.absolutePath))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private fun refresh() {
        val s = _uiState.value
        _uiState.value = s.copy(files = ws.list(s.currentDir))
    }

    fun openDir(dir: File) {
        if (dir.exists() && dir.isDirectory) {
            _uiState.value = _uiState.value.copy(currentDir = dir, files = ws.list(dir))
        }
    }

    fun up() {
        val cur = _uiState.value.currentDir
        val parent = cur.parentFile
        if (parent != null && parent.absolutePath.startsWith(root.absolutePath)) {
            openDir(parent)
        }
    }

    fun createFile(name: String) {
        ws.createFile(_uiState.value.currentDir, name)
        refresh()
    }

    fun createDir(name: String) {
        ws.createDir(_uiState.value.currentDir, name)
        refresh()
    }

    fun delete(item: FileItem) {
        ws.delete(item.file)
        refresh()
    }

    fun rename(item: FileItem, newName: String) {
        ws.rename(item.file, newName)
        refresh()
    }

    fun workspaceRoot(): File = root
}
