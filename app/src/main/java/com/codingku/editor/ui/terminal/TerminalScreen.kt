package com.codingku.editor.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collectAsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(viewModel: TerminalViewModel) {
    val state by viewModel.uiState.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.lines.size) {
        listState.animateScrollToItem(state.lines.size)
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = { Text("Terminal", color = Color.White) },
                colors = TopAppBarDefaults.smallTopAppBarColors(containerColor = Color(0xFF0E1117)),
                actions = {
                    IconButton(onClick = { viewModel.clear() }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear", tint = Color.White)
                    }
                }
            )
        },
        containerColor = Color(0xFF0E1117)
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFF0E1117))) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                items(state.lines, key = { it.id }) { line ->
                    val color = when (line.type) {
                        "input" -> Color(0xFF7EE787)
                        "error" -> Color(0xFFFF7B72)
                        "system" -> Color(0xFF8B949E)
                        else -> Color(0xFFC9D1D9)
                    }
                    Text(
                        text = line.text,
                        color = color,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (state.running) {
                    item { Text("…", color = Color(0xFF8B949E), fontFamily = FontFamily.Monospace) }
                }
            }
            Divider(color = Color(0xFF30363D))
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${state.cwd} $ ", color = Color(0xFF7EE787), fontFamily = FontFamily.Monospace)
                BasicTextField(
                    value = input,
                    onValueChange = { v ->
                        if (v.endsWith("\n")) {
                            val cmd = v.trimEnd('\n').trimEnd('\r')
                            if (cmd.isNotBlank()) viewModel.submit(cmd)
                            input = ""
                        } else {
                            input = v
                        }
                    },
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    textStyle = LocalTextStyle.current.copy(
                        color = Color(0xFFC9D1D9),
                        fontFamily = FontFamily.Monospace
                    ),
                    singleLine = true,
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF7EE787))
                )
            }
        }
    }
}
