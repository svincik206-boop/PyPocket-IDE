package com.pypocket.ide.ui.console

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pypocket.ide.data.ConsoleEntry
import com.pypocket.ide.data.ConsoleEntryKind
import com.pypocket.ide.data.ConsoleMode
import com.pypocket.ide.editor.AnsiParser
import com.pypocket.ide.editor.AnsiStyle
import com.pypocket.ide.editor.TracebackParser
import com.pypocket.ide.ui.IdeUiState
import com.pypocket.ide.ui.theme.IdePalette
import com.pypocket.ide.ui.theme.LocalIdePalette

@Composable
fun ConsoleScreen(
    state: IdeUiState,
    onModeChange: (ConsoleMode) -> Unit,
    onRun: () -> Unit,
    onStop: () -> Unit,
    onClearOutput: () -> Unit,
    onSubmitInput: (String) -> Unit,
    onSubmitRepl: (String) -> Unit,
    onResetRepl: () -> Unit,
    onJumpToTraceback: (String, Int) -> Unit
) {
    val palette = LocalIdePalette.current
    val context = LocalContext.current
    val entries = if (state.consoleMode == ConsoleMode.OUTPUT) state.consoleOutput else state.replOutput
    val listState = rememberLazyListState()

    var stdinInput by remember { mutableStateOf("") }
    var replInput by remember { mutableStateOf("") }
    var historyIndex by remember { mutableIntStateOf(-1) }

    val tracebackFrames = remember(state.consoleOutput, state.consoleMode) {
        if (state.consoleMode != ConsoleMode.OUTPUT) emptyList()
        else TracebackParser.parseFrames(state.consoleOutput.joinToString("") { it.text })
            .distinctBy { "${it.filePath}:${it.lineNumber}" }
    }

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Header with Mode Switch
        Surface(color = palette.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceAlt)
                        .padding(3.dp)
                ) {
                    ConsoleMode.entries.forEach { mode ->
                        val selected = mode == state.consoleMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accent else Color.Transparent)
                                .clickable { onModeChange(mode) }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) Color(0xFF11111B) else palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                if (state.consoleMode == ConsoleMode.OUTPUT) {
                    IconButton(
                        onClick = { if (state.isRunning) onStop() else onRun() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (state.isRunning) "Зупинити" else "Запустити",
                            tint = if (state.isRunning) palette.error else palette.success
                        )
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = AnsiParser.stripAnsi(state.consoleOutput.joinToString("") { it.text })
                            cm.setPrimaryClip(ClipData.newPlainText("PyPocket Console", text))
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Копіювати", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onClearOutput, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Очистити", tint = palette.textSecondary, modifier = Modifier.size(20.dp))
                    }
                } else {
                    IconButton(onClick = onResetRepl, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Скинути REPL", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Clickable Traceback Jumps Bar
        if (tracebackFrames.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.errorLineBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(tracebackFrames) { frame ->
                    val shortName = frame.filePath.substringAfterLast('/')
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.error.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable { onJumpToTraceback(frame.filePath, frame.lineNumber) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.BugReport, null, tint = palette.error, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$shortName:${frame.lineNumber}",
                            color = palette.error,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Terminal Scroll Area
        SelectionContainer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.bg)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(entries) { entry ->
                    ConsoleLineView(entry = entry, fontSizeSp = state.settings.fontSizeSp)
                }
            }
        }

        HorizontalDivider(color = palette.border, thickness = 1.dp)

        // Input Bar (Script stdin OR REPL prompt)
        if (state.consoleMode == ConsoleMode.OUTPUT) {
            if (state.waitingForInput || state.isRunning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.waitingForInput) "stdin>" else "...",
                        color = if (state.waitingForInput) palette.warning else palette.textSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = stdinInput,
                        onValueChange = { stdinInput = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            onSubmitInput(stdinInput)
                            stdinInput = ""
                        }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .background(palette.bg, RoundedCornerShape(8.dp))
                                    .border(
                                        1.dp,
                                        if (state.waitingForInput) palette.warning else palette.border,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                if (stdinInput.isEmpty()) {
                                    Text(
                                        text = if (state.waitingForInput) "Введіть відповідь для input()..." else "Очікування виводу...",
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            onSubmitInput(stdinInput)
                            stdinInput = ""
                        },
                        enabled = state.waitingForInput,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (state.waitingForInput) palette.accent else palette.surfaceAlt)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Надіслати",
                            tint = if (state.waitingForInput) Color(0xFF11111B) else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            // REPL Prompt Input + History Navigation
            Column(modifier = Modifier.background(palette.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val snippets = listOf("    ", "dir()", "help()", "import ", "print()", "for ", "def ")
                    snippets.forEach { snippet ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.surfaceAlt)
                                .clickable { replInput += snippet }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (snippet == "    ") "Tab" else snippet.trim(),
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            val hist = state.replHistory
                            if (hist.isNotEmpty()) {
                                val nextIdx = if (historyIndex == -1) hist.lastIndex else (historyIndex - 1).coerceAtLeast(0)
                                historyIndex = nextIdx
                                replInput = hist[nextIdx]
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, "Попередня", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            val hist = state.replHistory
                            if (historyIndex != -1 && hist.isNotEmpty()) {
                                val nextIdx = historyIndex + 1
                                if (nextIdx >= hist.size) {
                                    historyIndex = -1
                                    replInput = ""
                                } else {
                                    historyIndex = nextIdx
                                    replInput = hist[nextIdx]
                                }
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, "Наступна", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.replNeedMore) "..." else ">>>",
                        color = palette.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = replInput,
                        onValueChange = { replInput = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            onSubmitRepl(replInput)
                            replInput = ""
                            historyIndex = -1
                        }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .background(palette.bg, RoundedCornerShape(8.dp))
                                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                if (replInput.isEmpty()) {
                                    Text("print(2 + 2)", color = palette.textSecondary.copy(alpha = 0.7f), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            onSubmitRepl(replInput)
                            replInput = ""
                            historyIndex = -1
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accent)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Виконати", tint = Color(0xFF11111B), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleLineView(entry: ConsoleEntry, fontSizeSp: Int) {
    val palette = LocalIdePalette.current
    val color = when (entry.kind) {
        ConsoleEntryKind.STDOUT -> palette.textPrimary
        ConsoleEntryKind.STDERR -> palette.error
        ConsoleEntryKind.SYSTEM -> palette.textSecondary
        ConsoleEntryKind.INPUT_ECHO -> palette.warning
        ConsoleEntryKind.REPL_CMD -> palette.accent
    }
    val trimmed = entry.text.trimEnd('\n')
    val annotated = remember(trimmed, color, palette) {
        buildAnsiString(trimmed, color, palette)
    }
    Text(
        text = annotated,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.42f).sp,
        fontWeight = if (entry.kind == ConsoleEntryKind.REPL_CMD) FontWeight.SemiBold else FontWeight.Normal
    )
}

private fun buildAnsiString(text: String, baseColor: Color, palette: IdePalette): AnnotatedString {
    val spans = AnsiParser.parse(text).spans
    if (spans.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        spans.forEach { span ->
            val style = span.style
            withAnsiStyle(style, baseColor, palette) {
                append(span.text)
            }
        }
    }
}

private inline fun androidx.compose.ui.text.AnnotatedString.Builder.withAnsiStyle(
    style: AnsiStyle,
    baseColor: Color,
    palette: IdePalette,
    block: () -> Unit
) {
    val hasFormatting = style.foreground != null || style.background != null || style.bold ||
        style.dim || style.italic || style.underline || style.strikethrough || style.inverse
    if (!hasFormatting) {
        block()
        return
    }
    var fg: Color = when {
        style.foreground == null -> baseColor
        style.foreground == Color.Black && palette.isDark -> palette.textPrimary
        else -> style.foreground ?: baseColor
    }
    var bg = style.background
    if (style.inverse) {
        val inverseBg = bg ?: palette.bg
        bg = fg
        fg = inverseBg
    }
    if (style.dim) {
        fg = fg.copy(alpha = 0.65f)
    }
    val decorations = buildList {
        if (style.underline) add(TextDecoration.Underline)
        if (style.strikethrough) add(TextDecoration.LineThrough)
    }
    withStyle(
        SpanStyle(
            color = fg,
            background = bg ?: Color.Unspecified,
            fontWeight = if (style.bold) FontWeight.Bold else null,
            fontStyle = if (style.italic) FontStyle.Italic else null,
            textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations)
        )
    ) {
        block()
    }
}
