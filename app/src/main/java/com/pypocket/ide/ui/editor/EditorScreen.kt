package com.pypocket.ide.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypocket.ide.data.OpenTab
import com.pypocket.ide.editor.AutocompleteSuggestion
import com.pypocket.ide.editor.HighlightRange
import com.pypocket.ide.editor.IndentationHelper
import com.pypocket.ide.editor.PythonSyntaxHighlighter
import com.pypocket.ide.editor.SuggestionKind
import com.pypocket.ide.ui.IdeUiState
import com.pypocket.ide.ui.theme.LocalIdePalette

private val QUICK_SYMBOLS = listOf(
    "TAB" to "Tab",
    "DEDENT" to "⇤",
    ":" to ":",
    "()" to "( )",
    "[]" to "[ ]",
    "{}" to "{ }",
    "=" to "=",
    "\"\"" to "\" \"",
    "''" to "' '",
    "_" to "_",
    "#" to "#",
    "COMMENT" to "#/",
    "." to ".",
    "," to ",",
    "+" to "+",
    "-" to "-",
    "*" to "*",
    "/" to "/",
    "<" to "<",
    ">" to ">",
    "!" to "!",
    "\\" to "\\"
)

@Composable
fun EditorScreen(
    state: IdeUiState,
    onSelectTab: (OpenTab) -> Unit,
    onCloseTab: (String) -> Unit,
    onCreateNewFile: (String) -> Unit,
    onTextChanged: (String, Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onRun: () -> Unit,
    onStop: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onToggleCase: () -> Unit,
    onToggleRegex: () -> Unit,
    onNextMatch: () -> Unit,
    onPrevMatch: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onInsertSymbol: (String) -> Unit,
    onApplySuggestion: (AutocompleteSuggestion) -> Unit,
    onExportFile: () -> Unit,
    onShareCode: () -> Unit,
    onJumpConsumed: () -> Unit
) {
    val palette = LocalIdePalette.current
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Top Action Bar
        Surface(color = palette.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.activeProject?.name ?: "PyPocket",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.activeTab?.name ?: "Немає відкритих файлів",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onUndo,
                    enabled = state.activeTab?.undoRedo?.canUndo == true,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Скасувати",
                        tint = if (state.activeTab?.undoRedo?.canUndo == true) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = state.activeTab?.undoRedo?.canRedo == true,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Повторити",
                        tint = if (state.activeTab?.undoRedo?.canRedo == true) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onToggleSearch, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Пошук і заміна",
                        tint = if (state.isSearchVisible) palette.accent else palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Run / Stop pill button
                Surface(
                    color = if (state.isRunning) palette.error else palette.success,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(34.dp)
                        .clickable { if (state.isRunning) onStop() else onRun() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (state.isRunning) "Зупинити" else "Запустити",
                            tint = Color(0xFF11111B),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = if (state.isRunning) "Стоп" else "Run",
                            color = Color(0xFF11111B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Меню", tint = palette.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(palette.surfaceAlt)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Зберегти", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Save, null, tint = palette.accent) },
                            onClick = { showMenu = false; onSave() }
                        )
                        DropdownMenuItem(
                            text = { Text("Експортувати файл", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.UploadFile, null, tint = palette.textPrimary) },
                            onClick = { showMenu = false; onExportFile() }
                        )
                        DropdownMenuItem(
                            text = { Text("Поділитися кодом", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Share, null, tint = palette.textPrimary) },
                            onClick = { showMenu = false; onShareCode() }
                        )
                    }
                }
            }
        }

        // Open Tabs Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(palette.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.tabs.forEach { tab ->
                val isSelected = tab.file.absolutePath == state.activeTab?.file?.absolutePath
                Row(
                    modifier = Modifier
                        .padding(end = 3.dp, top = 4.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(if (isSelected) palette.bg else palette.surfaceAlt.copy(alpha = 0.55f))
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) palette.accent.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val extColor = when (tab.extension) {
                        "py" -> palette.accent
                        "json" -> palette.warning
                        "md" -> palette.success
                        else -> palette.textSecondary
                    }
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(extColor)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (tab.isDirty) "${tab.name} •" else tab.name,
                        color = if (isSelected) palette.textPrimary else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрити вкладку",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { onCloseTab(tab.file.absolutePath) }
                    )
                }
            }
            IconButton(
                onClick = { showNewFileDialog = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Новий файл", tint = palette.accent, modifier = Modifier.size(18.dp))
            }
        }

        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Collapsible Search & Replace Bar
        AnimatedVisibility(visible = state.isSearchVisible) {
            SearchReplaceBar(
                query = state.searchQuery,
                replaceQuery = state.replaceQuery,
                caseSensitive = state.searchCaseSensitive,
                useRegex = state.searchUseRegex,
                matchCount = state.searchMatches.size,
                activeMatchIndex = state.activeMatchIndex,
                onQueryChange = onSearchQueryChange,
                onReplaceChange = onReplaceQueryChange,
                onToggleCase = onToggleCase,
                onToggleRegex = onToggleRegex,
                onPrev = onPrevMatch,
                onNext = onNextMatch,
                onReplaceOne = onReplaceOne,
                onReplaceAll = onReplaceAll,
                onClose = onToggleSearch
            )
        }

        // Main Code Editor Area
        val activeTab = state.activeTab
        if (activeTab == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Немає відкритих файлів", color = palette.textSecondary, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = palette.accent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.clickable { showNewFileDialog = true }
                    ) {
                        Text(
                            "+ Створити файл .py",
                            color = Color(0xFF11111B),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        } else {
            val verticalScroll = rememberScrollState()
            val horizontalScroll = rememberScrollState()
            val fontSize = state.settings.fontSizeSp.sp
            val lineHeight = (state.settings.fontSizeSp * 1.48f).sp
            val searchRanges = remember(state.searchMatches, state.activeMatchIndex) {
                state.searchMatches.mapIndexed { idx, m ->
                    HighlightRange(m.start, m.end, isActive = idx == state.activeMatchIndex)
                }
            }

            var textFieldValue by remember(activeTab.file.absolutePath) {
                mutableStateOf(TextFieldValue(activeTab.content, TextRange(activeTab.cursor.coerceIn(0, activeTab.content.length))))
            }

            // Sync external updates (undo/redo, symbol bar, autocomplete, replace)
            LaunchedEffect(activeTab.content, activeTab.cursor) {
                if (textFieldValue.text != activeTab.content ||
                    textFieldValue.selection.start != activeTab.cursor
                ) {
                    val safeCursor = activeTab.cursor.coerceIn(0, activeTab.content.length)
                    textFieldValue = TextFieldValue(activeTab.content, TextRange(safeCursor))
                }
            }

            LaunchedEffect(state.jumpToLineRequest) {
                val targetLine = state.jumpToLineRequest ?: return@LaunchedEffect
                val offset = IndentationHelper.getOffsetForLine(activeTab.content, targetLine)
                textFieldValue = TextFieldValue(activeTab.content, TextRange(offset))
                val approxPx = ((targetLine - 3).coerceAtLeast(0) * state.settings.fontSizeSp * 3.2f).toInt()
                verticalScroll.animateScrollTo(approxPx.coerceAtMost(verticalScroll.maxValue))
                onJumpConsumed()
            }

            val lineCount = remember(textFieldValue.text) {
                textFieldValue.text.count { it == '\n' } + 1
            }
            val currentLine = remember(textFieldValue.text, textFieldValue.selection) {
                IndentationHelper.getLineNumberAt(textFieldValue.text, textFieldValue.selection.start)
            }
            val currentCol = remember(textFieldValue.text, textFieldValue.selection) {
                IndentationHelper.getColumnAt(textFieldValue.text, textFieldValue.selection.start)
            }

            val syntaxTransformation = remember(palette.syntax, activeTab.extension, searchRanges) {
                VisualTransformation { text ->
                    val highlighted = PythonSyntaxHighlighter.highlight(
                        code = text.text,
                        colors = palette.syntax,
                        fileExtension = activeTab.extension,
                        searchRanges = searchRanges
                    )
                    TransformedText(highlighted, OffsetMapping.Identity)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(palette.bg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(verticalScroll)
                ) {
                    if (state.settings.showLineNumbers) {
                        Column(
                            modifier = Modifier
                                .background(palette.gutterBg)
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                .width((lineCount.toString().length * 9 + 14).dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            for (line in 1..lineCount) {
                                val isErr = state.errorLineInActiveFile == line
                                val isCur = currentLine == line
                                Text(
                                    text = line.toString(),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = fontSize,
                                    lineHeight = lineHeight,
                                    textAlign = TextAlign.End,
                                    color = when {
                                        isErr -> palette.error
                                        isCur -> palette.accent
                                        else -> palette.textSecondary.copy(alpha = 0.65f)
                                    },
                                    fontWeight = if (isErr || isCur) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            when {
                                                isErr -> palette.errorLineBg
                                                isCur -> palette.currentLineBg
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }

                    val editorModifier = Modifier
                        .weight(1f)
                        .then(
                            if (state.settings.wordWrap) Modifier
                            else Modifier.horizontalScroll(horizontalScroll)
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp)

                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { incoming ->
                            val oldText = textFieldValue.text
                            val oldCursor = textFieldValue.selection.start
                            val newText = incoming.text
                            val cursor = incoming.selection.start
                            val isCollapsed = textFieldValue.selection.collapsed && incoming.selection.collapsed

                            val smartBack = if (isCollapsed) {
                                IndentationHelper.smartBackspace(
                                    oldText = oldText,
                                    oldCursor = oldCursor,
                                    newText = newText,
                                    newCursor = cursor,
                                    tabSize = state.settings.tabSize
                                )
                            } else null

                            // Auto-indent when user presses Enter
                            if (smartBack != null) {
                                textFieldValue = TextFieldValue(smartBack.text, TextRange(smartBack.cursor))
                                onTextChanged(smartBack.text, smartBack.cursor)
                            } else if (newText.length == oldText.length + 1 &&
                                cursor > 0 &&
                                newText[cursor - 1] == '\n'
                            ) {
                                val withoutNewline = newText.removeRange(cursor - 1, cursor)
                                val smart = IndentationHelper.insertSmartNewline(
                                    withoutNewline,
                                    cursor - 1,
                                    state.settings.tabSize
                                )
                                textFieldValue = TextFieldValue(smart.text, TextRange(smart.cursor))
                                onTextChanged(smart.text, smart.cursor)
                            } else {
                                textFieldValue = incoming
                                onTextChanged(newText, cursor)
                            }
                        },
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = fontSize,
                            lineHeight = lineHeight
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        visualTransformation = syntaxTransformation,
                        modifier = editorModifier
                    )
                }
            }

            // Compact Status Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Рядок $currentLine, Стовпець $currentCol • $lineCount рядків",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${activeTab.extension.uppercase()} • Tab:${state.settings.tabSize}",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Autocomplete Suggestion Strip
        AnimatedVisibility(visible = state.suggestions.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceAlt)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.suggestions, key = { "${it.kind}_${it.label}" }) { item ->
                    val badgeColor = when (item.kind) {
                        SuggestionKind.KEYWORD -> palette.syntax.keyword
                        SuggestionKind.BUILTIN -> palette.syntax.builtin
                        SuggestionKind.SNIPPET -> palette.success
                        SuggestionKind.MODULE -> palette.warning
                        SuggestionKind.SYMBOL -> palette.accent
                        SuggestionKind.MEMBER -> palette.syntax.decorator
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.bg)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable { onApplySuggestion(item) }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.kind.badge,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = item.label,
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Mobile Quick Symbol Toolbar
        if (state.settings.showSymbolBar) {
            HorizontalDivider(color = palette.border, thickness = 1.dp)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(QUICK_SYMBOLS) { (action, label) ->
                    Surface(
                        color = palette.surfaceAlt,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .clickable { onInsertSymbol(action) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (action == "TAB" || action == "DEDENT" || action == "COMMENT") {
                                    palette.accent
                                } else palette.textPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = palette.surface,
            title = { Text("Новий файл", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    placeholder = { Text("script.py", color = palette.textSecondary) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newFileName.isNotBlank()) {
                            onCreateNewFile(newFileName.trim())
                            newFileName = ""
                            showNewFileDialog = false
                        }
                    }
                ) { Text("Створити", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) {
                    Text("Скасувати", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SearchReplaceBar(
    query: String,
    replaceQuery: String,
    caseSensitive: Boolean,
    useRegex: Boolean,
    matchCount: Int,
    activeMatchIndex: Int,
    onQueryChange: (String) -> Unit,
    onReplaceChange: (String) -> Unit,
    onToggleCase: () -> Unit,
    onToggleRegex: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalIdePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceAlt)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                cursorBrush = SolidColor(palette.accent),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(palette.bg, RoundedCornerShape(6.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        if (query.isEmpty()) Text("Пошук...", color = palette.textSecondary, fontSize = 12.sp)
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (matchCount == 0) "0/0" else "${activeMatchIndex + 1}/$matchCount",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            ToggleChip("Aa", caseSensitive, onToggleCase)
            ToggleChip(".*", useRegex, onToggleRegex)
            IconButton(onClick = onPrev, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.KeyboardArrowUp, null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onNext, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.KeyboardArrowDown, null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Close, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = replaceQuery,
                onValueChange = onReplaceChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                cursorBrush = SolidColor(palette.accent),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .background(palette.bg, RoundedCornerShape(6.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        if (replaceQuery.isEmpty()) Text("Замінити на...", color = palette.textSecondary, fontSize = 12.sp)
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            SmallActionChip("1×", Icons.Default.FindReplace, onReplaceOne)
            Spacer(Modifier.width(4.dp))
            SmallActionChip("Все", null, onReplaceAll)
        }
    }
}

@Composable
private fun ToggleChip(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalIdePalette.current
    Box(
        modifier = Modifier
            .padding(start = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) palette.accentMuted else palette.bg)
            .border(1.dp, if (active) palette.accent else palette.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = if (active) palette.accent else palette.textSecondary,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit
) {
    val palette = LocalIdePalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(palette.bg)
            .border(1.dp, palette.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = palette.accent, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
        }
        Text(label, color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
