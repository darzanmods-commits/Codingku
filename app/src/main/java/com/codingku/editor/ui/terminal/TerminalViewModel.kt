package com.codingku.editor.ui.terminal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.codingku.editor.terminal.LocalShell
import com.codingku.editor.terminal.ShellResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class TerminalLine(
    val id: String,
    val text: String,
    val type: String // "input" | "output" | "error" | "system"
)

data class TerminalUiState(
    val lines: List<TerminalLine> = emptyList(),
    val cwd: String = "",
    val running: Boolean = false
)

class TerminalViewModel(app: Application) : AndroidViewModel(app) {

    private val root = File(app.getExternalFilesDir(null), "Codingku")
    private val shell = LocalShell(root)

    private val _uiState = MutableStateFlow(
        TerminalUiState(
            lines = listOf(
                TerminalLine(
                    UUID.randomUUID().toString(),
                    "Codingku Terminal ready. Working directory: ${shell.pwd()}",
                    "system"
                )
            ),
            cwd = shell.pwd()
        )
    )
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    fun submit(command: String) {
        if (command.isBlank()) return
        val sys = _uiState.value
        val inputLine = TerminalLine(UUID.randomUUID().toString(), "${sys.cwd} $ $command", "input")
        _uiState.value = sys.copy(lines = sys.lines + inputLine, running = true)

        viewModelScope.launch {
            val res: ShellResult = shell.exec(command)
            val out = if (res.output.isBlank()) "(no output)" else res.output
            val outLine = TerminalLine(
                UUID.randomUUID().toString(),
                out,
                if (res.exitCode == 0) "output" else "error"
            )
            _uiState.value = _uiState.value.copy(
                lines = _uiState.value.lines + outLine,
                running = false,
                cwd = shell.pwd()
            )
        }
    }

    fun clear() {
        _uiState.value = _uiState.value.copy(
            lines = listOf(
                TerminalLine(UUID.randomUUID().toString(), "Terminal cleared.", "system")
            ),
            cwd = shell.pwd()
        )
    }
}
