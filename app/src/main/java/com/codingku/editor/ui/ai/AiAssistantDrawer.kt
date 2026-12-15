package com.codingku.editor.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantDrawer(
    viewModel: AiAssistantViewModel,
    contextCode: String,
    onClose: () -> Unit,
    onApplyCode: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.size - 1)
    }

    ModalDrawerSheet(
        modifier = Modifier.fillMaxWidth(0.92f),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Coding Assistant")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.reset() }) {
                        Icon(Icons.Filled.Clear, contentDescription = "New chat")
                    }
                    IconButton(onClick = onClose) { Text("Close") }
                }
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.messages.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Ask anything about your code:\n• Explain this function\n• Fix the bug\n• Write a unit test\n• Refactor for readability",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                items(state.messages, key = { it.id }) { msg ->
                    ChatBubble(msg, canApplyCode = contextCode.isNotBlank(), onApplyCode = onApplyCode)
                }
            }

            Divider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
                    minLines = 1,
                    maxLines = 4,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            viewModel.send(input, contextCode)
                            input = ""
                        }
                    },
                    enabled = !state.isLoading
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatUiMessage, canApplyCode: Boolean, onApplyCode: (String) -> Unit) {
    val isUser = msg.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (isUser) 0.8f else 0.95f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .padding(12.dp)
        ) {
            Text(
                text = if (msg.isStreaming && msg.content.isEmpty())
                    "Thinking…" else msg.content.ifBlank { "…" },
                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                fontFamily = if (msg.role == "assistant") FontFamily.Default else FontFamily.Default,
                style = MaterialTheme.typography.bodyMedium
            )
            if (canApplyCode && msg.role == "assistant" && !msg.isStreaming && !msg.error) {
                val code = extractFirstCodeBlock(msg.content)
                if (code != null) {
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(onClick = { onApplyCode(code) }) {
                        Text("Apply code to open file")
                    }
                }
            }
            if (msg.error) {
                Spacer(Modifier.height(4.dp))
                Text("Check Settings ▸ AI for a valid API key, base URL, and model.", color = Color(0xFFFF7B72), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun extractFirstCodeBlock(message: String): String? {
    val match = Regex("```[^\\n]*\\n([\\s\\S]*?)```").find(message) ?: return null
    return match.groupValues[1].trimEnd().takeIf { it.isNotBlank() }
}
