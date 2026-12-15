package com.codingku.editor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codingku.editor.ui.ai.AiAssistantDrawer
import com.codingku.editor.ui.ai.AiAssistantViewModel
import com.codingku.editor.ui.editor.EditorScreen
import com.codingku.editor.ui.editor.EditorViewModel
import com.codingku.editor.ui.home.HomeScreen
import com.codingku.editor.ui.home.HomeViewModel
import com.codingku.editor.ui.settings.SettingsScreen
import com.codingku.editor.ui.settings.SettingsViewModel
import com.codingku.editor.ui.terminal.TerminalScreen
import com.codingku.editor.ui.terminal.TerminalViewModel
import com.codingku.editor.ui.theme.CodingkuTheme
import com.codingku.editor.ui.theme.isDark

sealed class Tab(val id: String, val label: String, val icon: ImageVector) {
    object Home : Tab("home", "Home", Icons.Filled.Home)
    object Editor : Tab("editor", "Editor", Icons.Filled.Code)
    object Terminal : Tab("terminal", "Terminal", Icons.Filled.Computer)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodingkuApp() {
    val settings: SettingsViewModel = viewModel()
    val themeMode by settings.themeMode.collectAsState()
    val darkTheme = isDark(themeMode)
    CodingkuTheme(darkTheme = darkTheme) {
        val homeVm: HomeViewModel = viewModel()
        val editorVm: EditorViewModel = viewModel()
        val terminalVm: TerminalViewModel = viewModel()
        val aiVm: AiAssistantViewModel = viewModel()

        var selected by remember { mutableStateOf<Tab>(Tab.Editor) }
        var aiOpen by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                AiAssistantDrawer(
                    viewModel = aiVm,
                    contextCode = editorVm.uiState.value.activeFile?.content ?: "",
                    onClose = { aiOpen = false }
                )
            },
            gesturesEnabled = true
        ) {
            Scaffold(
                topBar = {
                    SmallTopAppBar(
                        title = { Text("Codingku") },
                        colors = TopAppBarDefaults.smallTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        actions = {
                            IconButton(onClick = { aiOpen = true }) {
                                Icon(Icons.Filled.SmartToy, contentDescription = "AI Assistant")
                            }
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Filled.Settings, contentDescription = "Settings")
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        val tabs = listOf(Tab.Home, Tab.Editor, Tab.Terminal)
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = selected == tab,
                                onClick = { selected = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                alwaysShowLabel = true
                            )
                        }
                    }
                }
            ) { padding ->
                LaunchedEffect(aiOpen) {
                    if (aiOpen) drawerState.open() else drawerState.close()
                }
                LaunchedEffect(drawerState.currentValue) {
                    if (drawerState.currentValue == DrawerValue.Closed) aiOpen = false
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (selected) {
                        Tab.Home -> HomeScreen(homeVm, editorVm) { selected = Tab.Editor }
                        Tab.Editor -> EditorScreen(editorVm, settings)
                        Tab.Terminal -> TerminalScreen(terminalVm)
                    }
                }
                if (showSettings) {
                    SettingsScreen(onBack = { showSettings = false })
                }
                }
            }
        }
}
