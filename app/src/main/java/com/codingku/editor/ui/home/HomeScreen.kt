package com.codingku.editor.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codingku.editor.data.model.OpenFile
import com.codingku.editor.data.workspace.FileItem
import com.codingku.editor.data.workspace.WorkspaceManager
import com.codingku.editor.editor.Languages
import com.codingku.editor.ui.editor.EditorViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    editorVm: EditorViewModel,
    onOpenEditor: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showCreateFile by remember { mutableStateOf(false) }
    var showCreateDir by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }
    var deleteTarget by remember { mutableStateOf<FileItem?>(null) }

    Scaffold(
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FloatingActionButton(onClick = { showCreateDir = true }) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = "New folder")
                }
                FloatingActionButton(onClick = { showCreateFile = true }) {
                    Icon(Icons.Filled.NoteAdd, contentDescription = "New file")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // path bar
            Surface(
                tonalElevation = 2.dp,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.up() }, enabled = state.currentDir.absolutePath != state.rootPath) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Up")
                    }
                    Text(
                        text = state.currentDir.absolutePath,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (state.files.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Empty folder", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.files, key = { it.file.absolutePath }) { item ->
                        FileRow(
                            item = item,
                            onOpen = {
                                if (item.isDirectory) viewModel.openDir(item.file)
                                else {
                                    viewModel.openFile(item.file)
                                    editorVm.openFile(item.file)
                                    onOpenEditor()
                                }
                            },
                            onRename = { renameTarget = item },
                            onDelete = { deleteTarget = item }
                        )
                    }
                }
            }
        }
    }

    if (showCreateFile) {
        CreateDialog(
            title = "New file",
            onDismiss = { showCreateFile = false },
            onCreate = { name ->
                viewModel.createFile(name)
                showCreateFile = false
            }
        )
    }
    if (showCreateDir) {
        CreateDialog(
            title = "New folder",
            onDismiss = { showCreateDir = false },
            onCreate = { name ->
                viewModel.createDir(name)
                showCreateDir = false
            }
        )
    }
    renameTarget?.let { target ->
        CreateDialog(
            title = "Rename",
            initial = target.name,
            onDismiss = { renameTarget = null },
            onCreate = { name ->
                viewModel.rename(target, name)
                renameTarget = null
            }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(target); deleteTarget = null }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FileRow(
    item: FileItem,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.isDirectory) Icons.Filled.Folder else fileIcon(item.name),
            contentDescription = null,
            tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More")
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Rename") },
                    leadingIcon = { Icon(Icons.Filled.Edit, null) },
                    onClick = { menu = false; onRename() }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    leadingIcon = { Icon(Icons.Filled.Delete, null) },
                    onClick = { menu = false; onDelete() }
                )
            }
        }
    }
    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
}

private fun fileIcon(name: String): ImageVector {
    val ext = name.substringAfterLast('.', "")
    return when (ext) {
        "kt", "kts" -> Icons.Filled.Code
        "java" -> Icons.Filled.Coffee
        "py" -> Icons.Filled.Terminal
        "js", "ts", "tsx", "jsx" -> Icons.Filled.Javascript
        "html", "css", "xml" -> Icons.Filled.Html
        "json" -> Icons.Filled.DataObject
        "md" -> Icons.Filled.Description
        "png", "jpg", "jpeg", "gif", "webp" -> Icons.Filled.Image
        else -> Icons.Filled.InsertDriveFile
    }
}

@Composable
private fun CreateDialog(
    title: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text("name") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onCreate(text.trim()) }
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
