package com.pypocket.ide.data

import com.pypocket.ide.editor.UndoRedoManager
import com.pypocket.ide.ui.theme.IdeThemeId
import java.io.File

enum class IdeDestination(val label: String) {
    EDITOR("Редактор"),
    FILES("Файли"),
    CONSOLE("Консоль"),
    PACKAGES("Пакети"),
    SETTINGS("Налаштування")
}

enum class ConsoleMode(val label: String) {
    OUTPUT("Вивід"),
    REPL("REPL")
}

data class FileItem(
    val file: File,
    val relativePath: String,
    val isDirectory: Boolean,
    val depth: Int,
    val sizeBytes: Long
) {
    val name: String get() = file.name
    val extension: String get() = file.extension.lowercase()
}

data class OpenTab(
    val file: File,
    val relativePath: String,
    val content: String,
    val cursor: Int = 0,
    val isDirty: Boolean = false,
    val undoRedo: UndoRedoManager = UndoRedoManager()
) {
    val name: String get() = file.name
    val extension: String get() = file.extension.lowercase()
}

enum class ConsoleEntryKind {
    STDOUT, STDERR, SYSTEM, INPUT_ECHO, REPL_CMD
}

data class ConsoleEntry(
    val text: String,
    val kind: ConsoleEntryKind,
    val timestampMs: Long = System.currentTimeMillis()
)

data class IdeSettings(
    val themeId: IdeThemeId = IdeThemeId.CATPPUCCIN,
    val fontSizeSp: Int = 14,
    val tabSize: Int = 4,
    val wordWrap: Boolean = false,
    val showLineNumbers: Boolean = true,
    val showSymbolBar: Boolean = true,
    val autoSave: Boolean = true,
    val releaseRepo: String = "svincik206-boop/PyPocket-IDE"
)
