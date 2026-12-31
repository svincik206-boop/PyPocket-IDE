package com.pypocket.ide.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pypocket.ide.data.ConsoleEntry
import com.pypocket.ide.data.ConsoleEntryKind
import com.pypocket.ide.data.ConsoleMode
import com.pypocket.ide.data.FileItem
import com.pypocket.ide.data.FileRepository
import com.pypocket.ide.data.IdeDestination
import com.pypocket.ide.data.IdeSettings
import com.pypocket.ide.data.OpenTab
import com.pypocket.ide.data.SettingsRepository
import com.pypocket.ide.editor.AnsiParser
import com.pypocket.ide.editor.AutocompleteSuggestion
import com.pypocket.ide.editor.IndentationHelper
import com.pypocket.ide.editor.PythonAutocomplete
import com.pypocket.ide.editor.SearchEngine
import com.pypocket.ide.editor.SearchMatch
import com.pypocket.ide.editor.TracebackParser
import com.pypocket.ide.python.PythonEngine
import com.pypocket.ide.python.PythonPackageInfo
import com.pypocket.ide.python.PythonVersionManager
import com.pypocket.ide.python.RuntimeInfo
import com.pypocket.ide.python.VersionInstallOutcome
import com.pypocket.ide.ui.theme.IdeThemeId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class IdeUiState(
    val destination: IdeDestination = IdeDestination.EDITOR,
    val projects: List<File> = emptyList(),
    val activeProject: File? = null,
    val fileItems: List<FileItem> = emptyList(),
    val fileSearchQuery: String = "",
    val tabs: List<OpenTab> = emptyList(),
    val activeTabPath: String? = null,
    val suggestions: List<AutocompleteSuggestion> = emptyList(),
    val projectSymbols: List<String> = emptyList(),
    // Search & replace
    val isSearchVisible: Boolean = false,
    val searchQuery: String = "",
    val replaceQuery: String = "",
    val searchCaseSensitive: Boolean = false,
    val searchUseRegex: Boolean = false,
    val searchMatches: List<SearchMatch> = emptyList(),
    val activeMatchIndex: Int = 0,
    // Execution & console
    val consoleMode: ConsoleMode = ConsoleMode.OUTPUT,
    val isRunning: Boolean = false,
    val waitingForInput: Boolean = false,
    val inputPrompt: String = "",
    val consoleOutput: List<ConsoleEntry> = listOf(
        ConsoleEntry("PyPocket IDE готовий. Натисніть ▶ для запуску скрипта.\n", ConsoleEntryKind.SYSTEM)
    ),
    val errorLineInActiveFile: Int? = null,
    // REPL
    val replOutput: List<ConsoleEntry> = listOf(
        ConsoleEntry("Інтерактивний Python REPL. Введіть команду нижче.\n", ConsoleEntryKind.SYSTEM)
    ),
    val replNeedMore: Boolean = false,
    val replHistory: List<String> = emptyList(),
    // Packages
    val installedPackages: List<PythonPackageInfo> = emptyList(),
    val searchPackagesResult: List<PythonPackageInfo> = emptyList(),
    val packageSearchQuery: String = "",
    val packageLogs: List<String> = emptyList(),
    val isPackageBusy: Boolean = false,
    // Python version installer
    val isInstallingVersion: Boolean = false,
    val installingVersion: String? = null,
    val versionInstallProgress: Float = 0f,
    val versionInstallMessage: String = "",
    val versionFallbackActionsUrl: String? = null,
    // Runtime info & settings
    val runtimeInfo: RuntimeInfo? = null,
    val settings: IdeSettings = IdeSettings(),
    val statusMessage: String? = null,
    val jumpToLineRequest: Int? = null
) {
    val activeTab: OpenTab?
        get() = tabs.firstOrNull { it.file.absolutePath == activeTabPath } ?: tabs.firstOrNull()
}

class IdeViewModel(
    private val fileRepo: FileRepository,
    private val settingsRepo: SettingsRepository,
    private val pythonEngine: PythonEngine,
    private val versionManager: PythonVersionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdeUiState(settings = settingsRepo.settings.value))
    val uiState: StateFlow<IdeUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private var completionJob: Job? = null
    private var runJob: Job? = null
    private val outputBuffer = StringBuilder()
    private var pendingAnsiTail = ""

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { newSettings ->
                _uiState.update { it.copy(settings = newSettings) }
            }
        }
        loadInitialProject()
        refreshRuntimeInfo()
        refreshPackages()
        searchPackages("")
    }

    private fun loadInitialProject() {
        val projects = fileRepo.listProjects()
        val firstProject = projects.firstOrNull() ?: fileRepo.createProject("Welcome_PyPocket")
        _uiState.update { it.copy(projects = projects.ifEmpty { listOf(firstProject) }) }
        selectProject(firstProject)
    }

    fun navigate(destination: IdeDestination) {
        _uiState.update { it.copy(destination = destination) }
        if (destination == IdeDestination.FILES) {
            refreshFiles()
        } else if (destination == IdeDestination.PACKAGES) {
            refreshPackages()
        } else if (destination == IdeDestination.SETTINGS) {
            refreshRuntimeInfo()
        }
    }

    fun setConsoleMode(mode: ConsoleMode) {
        _uiState.update { it.copy(consoleMode = mode) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun showStatus(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    // ---- Projects & files ----

    fun selectProject(projectDir: File) {
        val items = fileRepo.listFiles(projectDir)
        val defaultFile = items.firstOrNull { !it.isDirectory && it.name == "main.py" }?.file
            ?: items.firstOrNull { !it.isDirectory && it.extension == "py" }?.file
            ?: items.firstOrNull { !it.isDirectory }?.file

        _uiState.update {
            it.copy(
                activeProject = projectDir,
                projects = fileRepo.listProjects(),
                fileItems = items,
                tabs = emptyList(),
                activeTabPath = null,
                errorLineInActiveFile = null
            )
        }
        if (defaultFile != null) {
            openFile(defaultFile, switchToEditor = false)
        }
        refreshProjectSymbols()
    }

    fun createProject(name: String) {
        runCatching {
            val dir = fileRepo.createProject(name)
            selectProject(dir)
            showStatus("Створено проєкт «${dir.name}»")
        }.onFailure { showStatus("Помилка: ${it.message}") }
    }

    fun deleteProject(projectDir: File) {
        runCatching {
            fileRepo.deleteProject(projectDir)
            loadInitialProject()
            showStatus("Проєкт «${projectDir.name}» видалено")
        }.onFailure { showStatus("Не вдалося видалити проєкт: ${it.message}") }
    }

    fun setFileSearchQuery(query: String) {
        _uiState.update { it.copy(fileSearchQuery = query) }
        refreshFiles()
    }

    fun refreshFiles() {
        val project = _uiState.value.activeProject ?: return
        val items = fileRepo.listFiles(project, _uiState.value.fileSearchQuery)
        _uiState.update { it.copy(fileItems = items, projects = fileRepo.listProjects()) }
    }

    fun openFile(file: File, switchToEditor: Boolean = true) {
        if (!file.isFile) return
        val project = _uiState.value.activeProject ?: return
        val relPath = file.relativeToOrSelf(project).path.replace(File.separatorChar, '/')
        val existing = _uiState.value.tabs.firstOrNull { it.file.absolutePath == file.absolutePath }
        if (existing != null) {
            _uiState.update {
                it.copy(
                    activeTabPath = existing.file.absolutePath,
                    destination = if (switchToEditor) IdeDestination.EDITOR else it.destination,
                    errorLineInActiveFile = null
                )
            }
            recomputeSearch()
            return
        }
        val content = fileRepo.readFile(file)
        val tab = OpenTab(
            file = file,
            relativePath = relPath,
            content = content,
            cursor = 0,
            isDirty = false
        ).apply { undoRedo.reset(content, 0) }
        _uiState.update {
            it.copy(
                tabs = it.tabs + tab,
                activeTabPath = file.absolutePath,
                destination = if (switchToEditor) IdeDestination.EDITOR else it.destination,
                errorLineInActiveFile = null
            )
        }
        recomputeSearch()
    }

    fun closeTab(filePath: String) {
        val tabs = _uiState.value.tabs
        val closing = tabs.firstOrNull { it.file.absolutePath == filePath } ?: return
        if (closing.isDirty && _uiState.value.settings.autoSave) {
            fileRepo.writeFile(closing.file, closing.content)
        }
        val idx = tabs.indexOfFirst { it.file.absolutePath == filePath }
        val remaining = tabs.filterNot { it.file.absolutePath == filePath }
        val nextActive = if (_uiState.value.activeTabPath == filePath) {
            remaining.getOrNull(idx.coerceAtMost(remaining.lastIndex))?.file?.absolutePath
        } else {
            _uiState.value.activeTabPath
        }
        _uiState.update { it.copy(tabs = remaining, activeTabPath = nextActive, suggestions = emptyList()) }
    }

    fun createFile(relativePath: String) {
        val project = _uiState.value.activeProject ?: return
        runCatching {
            val normalized = if (!relativePath.contains('.')) "$relativePath.py" else relativePath
            val file = fileRepo.createFile(project, normalized)
            refreshFiles()
            openFile(file, switchToEditor = true)
            showStatus("Створено ${file.name}")
        }.onFailure { showStatus("Помилка: ${it.message}") }
    }

    fun createFolder(relativePath: String) {
        val project = _uiState.value.activeProject ?: return
        runCatching {
            fileRepo.createFolder(project, relativePath)
            refreshFiles()
            showStatus("Папку створено")
        }.onFailure { showStatus("Помилка: ${it.message}") }
    }

    fun renameItem(file: File, newName: String) {
        val renamed = fileRepo.rename(file, newName)
        if (renamed == null) {
            showStatus("Не вдалося перейменувати (можливо, ім’я зайняте)")
            return
        }
        val project = _uiState.value.activeProject
        val newRel = project?.let { renamed.relativeToOrSelf(it).path.replace(File.separatorChar, '/') } ?: renamed.name
        _uiState.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.file.absolutePath == file.absolutePath) {
                    tab.copy(file = renamed, relativePath = newRel)
                } else tab
            }
            val newActive = if (state.activeTabPath == file.absolutePath) renamed.absolutePath else state.activeTabPath
            state.copy(tabs = updatedTabs, activeTabPath = newActive)
        }
        refreshFiles()
        showStatus("Перейменовано на ${renamed.name}")
    }

    fun duplicateItem(file: File) {
        val copy = fileRepo.duplicate(file)
        if (copy != null) {
            refreshFiles()
            openFile(copy, switchToEditor = false)
            showStatus("Створено копію ${copy.name}")
        } else {
            showStatus("Не вдалося дублювати файл")
        }
    }

    fun deleteItem(file: File) {
        val path = file.absolutePath
        if (fileRepo.delete(file)) {
            _uiState.update { state ->
                val remaining = state.tabs.filterNot { it.file.absolutePath == path || it.file.absolutePath.startsWith("$path/") }
                val active = if (remaining.any { it.file.absolutePath == state.activeTabPath }) {
                    state.activeTabPath
                } else remaining.firstOrNull()?.file?.absolutePath
                state.copy(tabs = remaining, activeTabPath = active)
            }
            refreshFiles()
            showStatus("Видалено ${file.name}")
        } else {
            showStatus("Не вдалося видалити ${file.name}")
        }
    }

    fun importFileFromUri(uri: Uri) {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            runCatching {
                val imported = fileRepo.importDocument(uri, project)
                refreshFiles()
                openFile(imported, switchToEditor = true)
                refreshProjectSymbols()
                showStatus("Імпортовано ${imported.name}")
            }.onFailure { showStatus("Помилка імпорту: ${it.message}") }
        }
    }

    fun exportActiveFileToUri(uri: Uri) {
        val tab = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            runCatching {
                fileRepo.exportDocument(uri, tab.content)
                showStatus("Експортовано ${tab.name}")
            }.onFailure { showStatus("Помилка експорту: ${it.message}") }
        }
    }

    fun exportProjectZipToUri(uri: Uri) {
        val project = _uiState.value.activeProject ?: return
        saveAllDirtyTabs()
        viewModelScope.launch {
            runCatching {
                val count = fileRepo.exportProjectZip(uri, project)
                showStatus("Експортовано ZIP ($count файлів)")
            }.onFailure { showStatus("Помилка експорту ZIP: ${it.message}") }
        }
    }

    fun importProjectZipFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val (dir, count) = fileRepo.importProjectZip(uri)
                selectProject(dir)
                showStatus("Імпортовано проєкт «${dir.name}» ($count файлів)")
            }.onFailure { showStatus("Помилка імпорту ZIP: ${it.message}") }
        }
    }

    private fun refreshProjectSymbols() {
        val project = _uiState.value.activeProject ?: return
        val activePath = _uiState.value.activeTabPath
        viewModelScope.launch {
            val source = fileRepo.collectProjectSymbolsSource(project, excludePath = activePath)
            val symbols = PythonAutocomplete.extractSymbols(source)
            _uiState.update { it.copy(projectSymbols = symbols) }
        }
    }

    // ---- Editor editing ----

    fun onEditorTextChanged(newText: String, newCursor: Int, recordUndo: Boolean = true) {
        val active = _uiState.value.activeTab ?: return
        val changedContent = newText != active.content
        if (changedContent && recordUndo) {
            active.undoRedo.recordChange(newText, newCursor)
        }
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.file.absolutePath == active.file.absolutePath) {
                        tab.copy(
                            content = newText,
                            cursor = newCursor.coerceIn(0, newText.length),
                            isDirty = tab.isDirty || changedContent
                        )
                    } else tab
                },
                errorLineInActiveFile = if (changedContent) null else state.errorLineInActiveFile
            )
        }
        if (changedContent) {
            if (_uiState.value.settings.autoSave) {
                scheduleAutoSave()
            }
            if (_uiState.value.isSearchVisible) {
                recomputeSearch()
            }
        }
        updateAutocomplete(newText, newCursor)
    }

    fun saveActiveTab() {
        val active = _uiState.value.activeTab ?: return
        fileRepo.writeFile(active.file, active.content)
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.file.absolutePath == active.file.absolutePath) tab.copy(isDirty = false) else tab
                }
            )
        }
        refreshProjectSymbols()
        showStatus("Збережено ${active.name}")
    }

    fun saveAllDirtyTabs() {
        val dirty = _uiState.value.tabs.filter { it.isDirty }
        if (dirty.isEmpty()) return
        dirty.forEach { fileRepo.writeFile(it.file, it.content) }
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { it.copy(isDirty = false) })
        }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(700)
            saveAllDirtyTabs()
        }
    }

    fun undo() {
        val active = _uiState.value.activeTab ?: return
        val snap = active.undoRedo.undo() ?: return
        onEditorTextChanged(snap.text, snap.cursor, recordUndo = false)
    }

    fun redo() {
        val active = _uiState.value.activeTab ?: return
        val snap = active.undoRedo.redo() ?: return
        onEditorTextChanged(snap.text, snap.cursor, recordUndo = false)
    }

    fun insertQuickSymbol(symbol: String) {
        val active = _uiState.value.activeTab ?: return
        val tabSize = _uiState.value.settings.tabSize
        val result = when (symbol) {
            "TAB" -> IndentationHelper.insertText(active.content, active.cursor, " ".repeat(tabSize))
            "DEDENT" -> IndentationHelper.dedentCurrentLine(active.content, active.cursor, tabSize)
            "ENTER" -> IndentationHelper.insertSmartNewline(active.content, active.cursor, tabSize)
            "COMMENT" -> IndentationHelper.toggleLineComment(active.content, active.cursor)
            "()" -> IndentationHelper.insertText(active.content, active.cursor, "()", 1)
            "[]" -> IndentationHelper.insertText(active.content, active.cursor, "[]", 1)
            "{}" -> IndentationHelper.insertText(active.content, active.cursor, "{}", 1)
            "\"\"" -> IndentationHelper.insertText(active.content, active.cursor, "\"\"", 1)
            "''" -> IndentationHelper.insertText(active.content, active.cursor, "''", 1)
            else -> IndentationHelper.insertText(active.content, active.cursor, symbol)
        }
        onEditorTextChanged(result.text, result.cursor, recordUndo = true)
    }

    fun applySuggestion(suggestion: AutocompleteSuggestion) {
        val active = _uiState.value.activeTab ?: return
        val dotQuery = PythonAutocomplete.extractDotQuery(active.content, active.cursor)
        val replaceStart = if (dotQuery != null && suggestion.kind.badge == "attr") {
            dotQuery.replaceStart
        } else {
            PythonAutocomplete.extractWordPrefix(active.content, active.cursor).second
        }
        val before = active.content.substring(0, replaceStart.coerceIn(0, active.content.length))
        val after = active.content.substring(active.cursor.coerceIn(0, active.content.length))
        val newText = before + suggestion.insertText + after
        val cursorOffset = if (suggestion.insertText.endsWith("()")) -1 else 0
        val newCursor = (before.length + suggestion.insertText.length + cursorOffset).coerceIn(0, newText.length)
        onEditorTextChanged(newText, newCursor, recordUndo = true)
        _uiState.update { it.copy(suggestions = emptyList()) }
    }

    private fun updateAutocomplete(text: String, cursor: Int) {
        completionJob?.cancel()
        val active = _uiState.value.activeTab
        if (active != null && active.extension !in setOf("py", "pyw", "pyi")) {
            _uiState.update { it.copy(suggestions = emptyList()) }
            return
        }
        val dotQuery = PythonAutocomplete.extractDotQuery(text, cursor)
        if (dotQuery != null) {
            completionJob = viewModelScope.launch {
                delay(120)
                val members = pythonEngine.getMemberCompletions(dotQuery.expression, dotQuery.partial)
                val list = PythonAutocomplete.suggest(text, cursor, _uiState.value.projectSymbols, members)
                _uiState.update { it.copy(suggestions = list) }
            }
        } else {
            val list = PythonAutocomplete.suggest(text, cursor, _uiState.value.projectSymbols)
            _uiState.update { it.copy(suggestions = list) }
        }
    }

    fun clearJumpToLine() {
        _uiState.update { it.copy(jumpToLineRequest = null) }
    }

    fun jumpToFileAndLine(filePath: String, lineNumber: Int) {
        val project = _uiState.value.activeProject ?: return
        val file = File(filePath).let { if (it.isAbsolute && it.exists()) it else File(project, filePath) }
        if (file.exists() && file.isFile) {
            openFile(file, switchToEditor = true)
            _uiState.update { it.copy(errorLineInActiveFile = lineNumber, jumpToLineRequest = lineNumber) }
        } else {
            _uiState.update { it.copy(destination = IdeDestination.EDITOR, errorLineInActiveFile = lineNumber, jumpToLineRequest = lineNumber) }
        }
    }

    // ---- Search & replace ----

    fun toggleSearch(visible: Boolean? = null) {
        val next = visible ?: !_uiState.value.isSearchVisible
        _uiState.update { it.copy(isSearchVisible = next) }
        if (next) recomputeSearch()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, activeMatchIndex = 0) }
        recomputeSearch()
    }

    fun updateReplaceQuery(query: String) {
        _uiState.update { it.copy(replaceQuery = query) }
    }

    fun toggleSearchCaseSensitive() {
        _uiState.update { it.copy(searchCaseSensitive = !it.searchCaseSensitive, activeMatchIndex = 0) }
        recomputeSearch()
    }

    fun toggleSearchRegex() {
        _uiState.update { it.copy(searchUseRegex = !it.searchUseRegex, activeMatchIndex = 0) }
        recomputeSearch()
    }

    fun nextSearchMatch() {
        val matches = _uiState.value.searchMatches
        if (matches.isEmpty()) return
        val nextIdx = (_uiState.value.activeMatchIndex + 1) % matches.size
        _uiState.update { it.copy(activeMatchIndex = nextIdx) }
        moveCursorToMatch(matches[nextIdx])
    }

    fun prevSearchMatch() {
        val matches = _uiState.value.searchMatches
        if (matches.isEmpty()) return
        val prevIdx = if (_uiState.value.activeMatchIndex <= 0) matches.lastIndex else _uiState.value.activeMatchIndex - 1
        _uiState.update { it.copy(activeMatchIndex = prevIdx) }
        moveCursorToMatch(matches[prevIdx])
    }

    fun replaceCurrentMatch() {
        val active = _uiState.value.activeTab ?: return
        val state = _uiState.value
        val match = state.searchMatches.getOrNull(state.activeMatchIndex) ?: return
        val updated = SearchEngine.replaceOne(
            active.content,
            match,
            state.replaceQuery,
            state.searchQuery,
            state.searchCaseSensitive,
            state.searchUseRegex
        )
        onEditorTextChanged(updated, match.start + state.replaceQuery.length, recordUndo = true)
        recomputeSearch()
    }

    fun replaceAllMatches() {
        val active = _uiState.value.activeTab ?: return
        val state = _uiState.value
        val res = SearchEngine.replaceAll(
            active.content,
            state.searchQuery,
            state.replaceQuery,
            state.searchCaseSensitive,
            state.searchUseRegex
        )
        if (res.replacements > 0) {
            onEditorTextChanged(res.updatedText, active.cursor.coerceAtMost(res.updatedText.length), recordUndo = true)
            showStatus("Замінено входжень: ${res.replacements}")
        } else {
            showStatus("Збігів не знайдено")
        }
        recomputeSearch()
    }

    private fun recomputeSearch() {
        val active = _uiState.value.activeTab ?: return
        val state = _uiState.value
        val matches = SearchEngine.findAll(
            active.content,
            state.searchQuery,
            state.searchCaseSensitive,
            state.searchUseRegex
        )
        val clampedIdx = if (matches.isEmpty()) 0 else state.activeMatchIndex.coerceIn(0, matches.lastIndex)
        _uiState.update { it.copy(searchMatches = matches, activeMatchIndex = clampedIdx) }
    }

    private fun moveCursorToMatch(match: SearchMatch) {
        val active = _uiState.value.activeTab ?: return
        val line = IndentationHelper.getLineNumberAt(active.content, match.start)
        onEditorTextChanged(active.content, match.end, recordUndo = false)
        _uiState.update { it.copy(jumpToLineRequest = line) }
    }

    // ---- Execution & Console ----

    fun runActiveScript() {
        if (_uiState.value.isRunning) return
        val project = _uiState.value.activeProject ?: return
        val active = _uiState.value.activeTab ?: run {
            showStatus("Відкрийте Python-файл для запуску")
            return
        }
        saveAllDirtyTabs()
        outputBuffer.clear()
        pendingAnsiTail = ""

        _uiState.update {
            it.copy(
                destination = IdeDestination.CONSOLE,
                consoleMode = ConsoleMode.OUTPUT,
                isRunning = true,
                waitingForInput = false,
                inputPrompt = "",
                errorLineInActiveFile = null,
                consoleOutput = listOf(
                    ConsoleEntry("▶ Запуск ${active.relativePath}...\n", ConsoleEntryKind.SYSTEM)
                )
            )
        }

        runJob = viewModelScope.launch {
            val result = pythonEngine.runScript(
                scriptPath = active.file.absolutePath,
                code = active.content,
                projectDir = project,
                onOutput = { chunk, isError ->
                    synchronized(outputBuffer) { outputBuffer.append(chunk) }
                    _uiState.update { state ->
                        val next = appendEntry(
                            state.consoleOutput,
                            chunk,
                            if (isError) ConsoleEntryKind.STDERR else ConsoleEntryKind.STDOUT
                        )
                        state.copy(consoleOutput = next)
                    }
                },
                onInputRequested = { prompt ->
                    _uiState.update { state ->
                        state.copy(waitingForInput = true, inputPrompt = prompt)
                    }
                }
            )

            val fullText = synchronized(outputBuffer) { outputBuffer.toString() }
            val errLine = if (!result.ok) TracebackParser.lastErrorLineForFile(fullText, active.file.absolutePath) else null
            val summary = if (result.ok) {
                "\n✓ Завершено успішно (${result.elapsedMs} мс)\n"
            } else {
                "\n✗ Завершено з помилкою (${result.elapsedMs} мс)\n"
            }
            _uiState.update { state ->
                state.copy(
                    isRunning = false,
                    waitingForInput = false,
                    inputPrompt = "",
                    errorLineInActiveFile = errLine,
                    consoleOutput = state.consoleOutput + ConsoleEntry(summary, ConsoleEntryKind.SYSTEM)
                )
            }
            refreshFiles()
        }
    }

    fun submitScriptInput(inputText: String) {
        if (!_uiState.value.isRunning) return
        _uiState.update {
            it.copy(
                waitingForInput = false,
                inputPrompt = "",
                consoleOutput = it.consoleOutput + ConsoleEntry("$inputText\n", ConsoleEntryKind.INPUT_ECHO)
            )
        }
        pythonEngine.provideInput(inputText)
    }

    fun stopExecution() {
        if (!_uiState.value.isRunning) return
        pythonEngine.interruptExecution()
        _uiState.update { it.copy(waitingForInput = false, inputPrompt = "") }
        showStatus("Переривання виконання...")
    }

    fun clearConsole() {
        outputBuffer.clear()
        pendingAnsiTail = ""
        _uiState.update { it.copy(consoleOutput = emptyList()) }
    }

    // ---- REPL ----

    fun submitReplLine(line: String) {
        val project = _uiState.value.activeProject ?: return
        val promptPrefix = if (_uiState.value.replNeedMore) "... " else ">>> "
        _uiState.update { state ->
            val updatedHistory = if (line.isNotBlank() && state.replHistory.lastOrNull() != line) {
                (state.replHistory + line).takeLast(60)
            } else state.replHistory
            state.copy(
                replHistory = updatedHistory,
                replOutput = state.replOutput + ConsoleEntry("$promptPrefix$line\n", ConsoleEntryKind.REPL_CMD)
            )
        }
        viewModelScope.launch {
            val res = pythonEngine.replPush(line, project) { chunk, isError ->
                _uiState.update { state ->
                    state.copy(
                        replOutput = appendEntry(
                            state.replOutput,
                            chunk,
                            if (isError) ConsoleEntryKind.STDERR else ConsoleEntryKind.STDOUT
                        )
                    )
                }
            }
            _uiState.update { it.copy(replNeedMore = res.needMore) }
        }
    }

    fun resetRepl() {
        viewModelScope.launch {
            pendingAnsiTail = ""
            pythonEngine.replReset()
            _uiState.update {
                it.copy(
                    replNeedMore = false,
                    replOutput = listOf(
                        ConsoleEntry("REPL сесію скинуто.\n", ConsoleEntryKind.SYSTEM)
                    )
                )
            }
        }
    }

    // ---- Packages ----

    fun refreshPackages() {
        viewModelScope.launch {
            val list = pythonEngine.listPackages()
            _uiState.update { it.copy(installedPackages = list) }
        }
    }

    fun searchPackages(query: String) {
        _uiState.update { it.copy(packageSearchQuery = query) }
        viewModelScope.launch {
            val found = pythonEngine.searchPyPi(query)
            _uiState.update { it.copy(searchPackagesResult = found) }
        }
    }

    fun installPackage(spec: String) {
        val clean = spec.trim()
        if (clean.isEmpty() || _uiState.value.isPackageBusy) return
        _uiState.update {
            it.copy(
                isPackageBusy = true,
                packageLogs = listOf("Початок встановлення '$clean'...")
            )
        }
        viewModelScope.launch {
            val res = pythonEngine.installPackage(clean) { line ->
                _uiState.update { it.copy(packageLogs = it.packageLogs + line) }
            }
            refreshPackages()
            _uiState.update { it.copy(isPackageBusy = false) }
            showStatus(if (res.ok) "Встановлено: ${res.message}" else "Помилка встановлення")
        }
    }

    fun uninstallPackage(name: String) {
        if (_uiState.value.isPackageBusy) return
        _uiState.update { it.copy(isPackageBusy = true) }
        viewModelScope.launch {
            val res = pythonEngine.uninstallPackage(name)
            refreshPackages()
            _uiState.update {
                it.copy(
                    isPackageBusy = false,
                    packageLogs = it.packageLogs + (if (res.ok) "✓ ${res.message}" else "✗ ${res.message}")
                )
            }
            showStatus(res.message)
        }
    }

    // ---- Settings & Runtime ----

    fun refreshRuntimeInfo() {
        viewModelScope.launch {
            val info = pythonEngine.getRuntimeInfo()
            _uiState.update { it.copy(runtimeInfo = info) }
        }
    }

    fun setTheme(themeId: IdeThemeId) = settingsRepo.update { it.copy(themeId = themeId) }
    fun setFontSize(sizeSp: Int) = settingsRepo.update { it.copy(fontSizeSp = sizeSp.coerceIn(11, 24)) }
    fun setTabSize(tabSize: Int) = settingsRepo.update { it.copy(tabSize = if (tabSize == 2) 2 else 4) }
    fun setWordWrap(enabled: Boolean) = settingsRepo.update { it.copy(wordWrap = enabled) }
    fun setShowLineNumbers(enabled: Boolean) = settingsRepo.update { it.copy(showLineNumbers = enabled) }
    fun setShowSymbolBar(enabled: Boolean) = settingsRepo.update { it.copy(showSymbolBar = enabled) }
    fun setAutoSave(enabled: Boolean) = settingsRepo.update { it.copy(autoSave = enabled) }
    fun setReleaseRepo(repo: String) = settingsRepo.update { it.copy(releaseRepo = repo.trim()) }

    fun installPythonVersionFromRepo(version: String) {
        if (_uiState.value.isInstallingVersion) return
        val repo = _uiState.value.settings.releaseRepo
        _uiState.update {
            it.copy(
                isInstallingVersion = true,
                installingVersion = version,
                versionInstallProgress = 0f,
                versionInstallMessage = "Пошук Python $version у $repo...",
                versionFallbackActionsUrl = null
            )
        }
        viewModelScope.launch {
            val outcome = versionManager.downloadAndInstallFromRepo(repo, version) { progress, msg ->
                _uiState.update { it.copy(versionInstallProgress = progress, versionInstallMessage = msg) }
            }
            handleVersionOutcome(outcome)
        }
    }

    fun installPythonVersionFromUrl(url: String, versionLabel: String = "custom") {
        if (_uiState.value.isInstallingVersion) return
        _uiState.update {
            it.copy(
                isInstallingVersion = true,
                installingVersion = versionLabel,
                versionInstallProgress = 0f,
                versionInstallMessage = "Завантаження APK...",
                versionFallbackActionsUrl = null
            )
        }
        viewModelScope.launch {
            val outcome = versionManager.downloadAndInstallFromUrl(url, versionLabel) { progress, msg ->
                _uiState.update { it.copy(versionInstallProgress = progress, versionInstallMessage = msg) }
            }
            handleVersionOutcome(outcome)
        }
    }

    fun installPythonVersionFromLocalUri(uri: Uri) {
        if (_uiState.value.isInstallingVersion) return
        _uiState.update {
            it.copy(
                isInstallingVersion = true,
                installingVersion = "local",
                versionInstallProgress = 0.5f,
                versionInstallMessage = "Перевірка локального APK...",
                versionFallbackActionsUrl = null
            )
        }
        viewModelScope.launch {
            val outcome = versionManager.installFromLocalUri(uri)
            handleVersionOutcome(outcome)
        }
    }

    private fun handleVersionOutcome(outcome: VersionInstallOutcome) {
        when (outcome) {
            is VersionInstallOutcome.InstallerLaunched -> {
                _uiState.update {
                    it.copy(
                        isInstallingVersion = false,
                        installingVersion = null,
                        versionInstallProgress = 1f,
                        versionInstallMessage = "Інсталятор Android відкрито. Підтвердьте оновлення — ваші проєкти збережуться."
                    )
                }
            }
            is VersionInstallOutcome.NeedsInstallPermission -> {
                _uiState.update {
                    it.copy(
                        isInstallingVersion = false,
                        installingVersion = null,
                        versionInstallMessage = "Надайте дозвіл на встановлення невідомих додатків і повторіть спробу."
                    )
                }
            }
            is VersionInstallOutcome.NotFoundInReleases -> {
                _uiState.update {
                    it.copy(
                        isInstallingVersion = false,
                        installingVersion = null,
                        versionInstallMessage = outcome.message,
                        versionFallbackActionsUrl = outcome.actionsUrl
                    )
                }
            }
            is VersionInstallOutcome.Error -> {
                _uiState.update {
                    it.copy(
                        isInstallingVersion = false,
                        installingVersion = null,
                        versionInstallMessage = outcome.message
                    )
                }
                showStatus(outcome.message)
            }
        }
    }

    private fun appendEntry(
        entries: List<ConsoleEntry>,
        chunk: String,
        kind: ConsoleEntryKind
    ): List<ConsoleEntry> {
        val combined = pendingAnsiTail + chunk
        val parsed = AnsiParser.parse(combined)
        pendingAnsiTail = parsed.incompleteTail
        val cleanEnd = combined.length - parsed.incompleteTail.length
        val clearEnd = parsed.screenClearEnd
        val base = if (clearEnd >= 0) emptyList() else entries
        val clean = if (clearEnd >= 0) combined.substring(clearEnd, cleanEnd) else combined.substring(0, cleanEnd)
        if (clean.isEmpty()) return base
        val last = base.lastOrNull()
        val updated = if (last != null && last.kind == kind && last.text.length < 4000) {
            base.dropLast(1) + last.copy(text = last.text + clean)
        } else {
            base + ConsoleEntry(clean, kind)
        }
        return if (updated.size > 500) updated.takeLast(500) else updated
    }

    class Factory(
        private val fileRepo: FileRepository,
        private val settingsRepo: SettingsRepository,
        private val pythonEngine: PythonEngine,
        private val versionManager: PythonVersionManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IdeViewModel(fileRepo, settingsRepo, pythonEngine, versionManager) as T
        }
    }
}
