package com.codingku.editor.ui.editor

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codingku.editor.editor.CodeEditorController
import com.codingku.editor.editor.CodeEditorHost
import com.codingku.editor.runner.CodeRunner
import com.codingku.editor.runner.TextResult
import com.codingku.editor.runner.WebResult
import com.codingku.editor.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    settings: SettingsViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val fontSize by settings.fontSize.collectAsState()
    val wordWrap by settings.wordWrap.collectAsState()
    val showLineNumbers by settings.showLineNumbers.collectAsState()
    val themeMode by settings.themeMode.collectAsState()
    val runEndpoint by settings.runEndpoint.collectAsState()
    val darkTheme = remember(themeMode) { themeMode != "light" }

    val runner = remember { CodeRunner() }
    val scope = rememberCoroutineScope()

    var controller by remember { mutableStateOf<CodeEditorController?>(null) }
    var runHtml by remember { mutableStateOf<String?>(null) }
    var runText by remember { mutableStateOf<TextResult?>(null) }

    val active = state.activeFile

    Scaffold(
        topBar = {
            if (active != null) {
                TopAppBar(
                    title = { Text(active.name, maxLines = 1) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        IconButton(onClick = { viewModel.saveActive() }) {
                            Icon(Icons.Filled.Save, contentDescription = "Save")
                        }
                        IconButton(
                            onClick = {
                                val file = active
                                when (file.language.id) {
                                    "html", "css", "javascript" -> runHtml = runner.prepareWeb(file).html
                                    else -> scope.launch {
                                        val ep = runEndpoint
                                        runText = runner.runRemote(file, ep)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Run")
                        }
                        IconButton(onClick = { controller?.undo() }) {
                            Icon(Icons.Filled.Undo, contentDescription = "Undo")
                        }
                        IconButton(onClick = { controller?.redo() }) {
                            Icon(Icons.Filled.Redo, contentDescription = "Redo")
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // tabs
            if (state.tabs.isNotEmpty()) {
                TabRow(state, viewModel)
            }

            if (active == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text("Open a file from Home to start editing", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                val key = active.path
                CodeEditorHost(
                    filePath = key,
                    initialContent = active.content,
                    language = active.language,
                    fontSizeSp = fontSize,
                    darkTheme = darkTheme,
                    wordWrap = wordWrap,
                    showLineNumbers = showLineNumbers,
                    onTextChanged = { viewModel.updateActiveContent(it) },
                    onReady = { controller = it },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    runHtml?.let { html ->
        AlertDialog(
            onDismissRequest = { runHtml = null },
            modifier = Modifier.fillMaxSize(0.95f),
            title = { Text("Run ▸ Preview") },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).also { webView ->
                            webView.settings.setJavaScriptEnabled(true)
                            webView.settings.setDomStorageEnabled(true)
                        }
                    },
                    update = { it.loadDataWithBaseURL(null, html, "text/html", "utf-8", null) },
                    modifier = Modifier.fillMaxSize()
                )
            },
            confirmButton = { TextButton(onClick = { runHtml = null }) { Text("Close") } }
        )
    }

    runText?.let { res ->
        AlertDialog(
            onDismissRequest = { runText = null },
            modifier = Modifier.fillMaxSize(0.95f),
            title = { Text(if (res.success) "Run ▸ Output" else "Run ▸ Failed") },
            text = {
                Surface(
                    Modifier.fillMaxSize().background(Color(0xFF0E1117)),
                    color = Color(0xFF0E1117)
                ) {
                    LazyColumn(Modifier.fillMaxSize().padding(12.dp)) {
                        item { Text(res.text, color = Color(0xFFC9D1D9), fontFamily = FontFamily.Monospace) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { runText = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun TabRow(state: EditorUiState, viewModel: EditorViewModel) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 4.dp)
    ) {
        state.tabs.forEach { tab ->
            val selected = tab.path == state.activePath
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent,
                modifier = Modifier.clickable { viewModel.setActive(tab.path) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (tab.isDirty) {
                        Box(
                            Modifier.size(6.dp).background(
                                MaterialTheme.colorScheme.tertiary,
                                shape = MaterialTheme.shapes.small
                            )
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tab.name, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { viewModel.closeTab(tab.path) },
                        modifier = Modifier.size(18.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(14.dp))
                    }
                }
            }
            Divider(
                modifier = Modifier.fillMaxHeight().width(1.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        }
    }
}
