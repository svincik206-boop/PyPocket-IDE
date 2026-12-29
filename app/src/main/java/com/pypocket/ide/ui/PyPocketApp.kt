package com.pypocket.ide.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pypocket.ide.data.IdeDestination
import com.pypocket.ide.ui.console.ConsoleScreen
import com.pypocket.ide.ui.editor.EditorScreen
import com.pypocket.ide.ui.files.FilesScreen
import com.pypocket.ide.ui.packages.PackagesScreen
import com.pypocket.ide.ui.settings.SettingsScreen
import com.pypocket.ide.ui.theme.LocalIdePalette
import com.pypocket.ide.ui.theme.PyPocketTheme

@Composable
fun PyPocketApp(viewModel: IdeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importFileFromUri(uri) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/x-python")
    ) { uri -> if (uri != null) viewModel.exportActiveFileToUri(uri) }

    val importZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importProjectZipFromUri(uri) }

    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) viewModel.exportProjectZipToUri(uri) }

    val installApkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.installPythonVersionFromLocalUri(uri) }

    PyPocketTheme(themeId = state.settings.themeId) {
        val palette = LocalIdePalette.current
        Scaffold(
            containerColor = palette.bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = palette.surface,
                    tonalElevation = 0.dp
                ) {
                    val navItems = listOf(
                        IdeDestination.EDITOR to Icons.Default.Code,
                        IdeDestination.FILES to Icons.Default.Folder,
                        IdeDestination.CONSOLE to Icons.Default.Terminal,
                        IdeDestination.PACKAGES to Icons.Default.Inventory2,
                        IdeDestination.SETTINGS to Icons.Default.Settings
                    )
                    navItems.forEach { (dest, icon) ->
                        val selected = state.destination == dest
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.navigate(dest) },
                            icon = {
                                if (dest == IdeDestination.CONSOLE && state.isRunning) {
                                    BadgedBox(
                                        badge = {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.success)
                                            )
                                        }
                                    ) {
                                        Icon(icon, contentDescription = dest.label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = dest.label)
                                }
                            },
                            label = { Text(dest.label, fontSize = 10.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.accent,
                                selectedTextColor = palette.accent,
                                unselectedIconColor = palette.textSecondary,
                                unselectedTextColor = palette.textSecondary,
                                indicatorColor = palette.accentMuted
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (state.destination) {
                    IdeDestination.EDITOR -> EditorScreen(
                        state = state,
                        onSelectTab = { viewModel.openFile(it.file, switchToEditor = false) },
                        onCloseTab = viewModel::closeTab,
                        onCreateNewFile = viewModel::createFile,
                        onTextChanged = { text, cursor -> viewModel.onEditorTextChanged(text, cursor) },
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onSave = viewModel::saveActiveTab,
                        onRun = viewModel::runActiveScript,
                        onStop = viewModel::stopExecution,
                        onToggleSearch = { viewModel.toggleSearch() },
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onReplaceQueryChange = viewModel::updateReplaceQuery,
                        onToggleCase = viewModel::toggleSearchCaseSensitive,
                        onToggleRegex = viewModel::toggleSearchRegex,
                        onNextMatch = viewModel::nextSearchMatch,
                        onPrevMatch = viewModel::prevSearchMatch,
                        onReplaceOne = viewModel::replaceCurrentMatch,
                        onReplaceAll = viewModel::replaceAllMatches,
                        onInsertSymbol = viewModel::insertQuickSymbol,
                        onApplySuggestion = viewModel::applySuggestion,
                        onExportFile = {
                            val name = state.activeTab?.name ?: "script.py"
                            exportFileLauncher.launch(name)
                        },
                        onShareCode = {
                            val tab = state.activeTab ?: return@EditorScreen
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, tab.name)
                                putExtra(Intent.EXTRA_TEXT, tab.content)
                            }
                            context.startActivity(Intent.createChooser(intent, "Поділитися ${tab.name}"))
                        },
                        onJumpConsumed = viewModel::clearJumpToLine
                    )

                    IdeDestination.FILES -> FilesScreen(
                        state = state,
                        onSelectProject = viewModel::selectProject,
                        onCreateProject = viewModel::createProject,
                        onDeleteProject = viewModel::deleteProject,
                        onSearchChange = viewModel::setFileSearchQuery,
                        onOpenFile = { viewModel.openFile(it, switchToEditor = true) },
                        onCreateFile = viewModel::createFile,
                        onCreateFolder = viewModel::createFolder,
                        onRenameItem = viewModel::renameItem,
                        onDuplicateItem = viewModel::duplicateItem,
                        onDeleteItem = viewModel::deleteItem,
                        onImportFile = { importFileLauncher.launch(arrayOf("*/*")) },
                        onImportZip = { importZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
                        onExportZip = {
                            val name = "${state.activeProject?.name ?: "project"}.zip"
                            exportZipLauncher.launch(name)
                        }
                    )

                    IdeDestination.CONSOLE -> ConsoleScreen(
                        state = state,
                        onModeChange = viewModel::setConsoleMode,
                        onRun = viewModel::runActiveScript,
                        onStop = viewModel::stopExecution,
                        onClearOutput = viewModel::clearConsole,
                        onSubmitInput = viewModel::submitScriptInput,
                        onSubmitRepl = viewModel::submitReplLine,
                        onResetRepl = viewModel::resetRepl,
                        onJumpToTraceback = viewModel::jumpToFileAndLine
                    )

                    IdeDestination.PACKAGES -> PackagesScreen(
                        state = state,
                        onSearch = viewModel::searchPackages,
                        onInstall = viewModel::installPackage,
                        onUninstall = viewModel::uninstallPackage,
                        onRefresh = viewModel::refreshPackages
                    )

                    IdeDestination.SETTINGS -> SettingsScreen(
                        state = state,
                        onThemeChange = viewModel::setTheme,
                        onFontSizeChange = viewModel::setFontSize,
                        onTabSizeChange = viewModel::setTabSize,
                        onWordWrapChange = viewModel::setWordWrap,
                        onLineNumbersChange = viewModel::setShowLineNumbers,
                        onSymbolBarChange = viewModel::setShowSymbolBar,
                        onAutoSaveChange = viewModel::setAutoSave,
                        onReleaseRepoChange = viewModel::setReleaseRepo,
                        onInstallVersionFromRepo = viewModel::installPythonVersionFromRepo,
                        onInstallVersionFromUrl = { url -> viewModel.installPythonVersionFromUrl(url) },
                        onInstallVersionFromLocalApk = {
                            installApkLauncher.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        onOpenUrl = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    )
                }
            }
        }
    }
}
