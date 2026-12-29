package com.pypocket.ide.editor

data class EditResult(
    val text: String,
    val cursor: Int
)

object IndentationHelper {

    fun insertSmartNewline(text: String, cursor: Int, tabSize: Int = 4): EditResult {
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0))
            .let { if (safeCursor == 0 || it < 0) 0 else it + 1 }
        val lineBeforeCursor = text.substring(lineStart, safeCursor)
        val currentIndent = lineBeforeCursor.takeWhile { it == ' ' || it == '\t' }
        val trimmed = lineBeforeCursor.trimEnd()
        val extraIndent = if (trimmed.endsWith(":")) " ".repeat(tabSize) else ""
        val insertion = "\n$currentIndent$extraIndent"
        val newText = text.substring(0, safeCursor) + insertion + text.substring(safeCursor)
        return EditResult(newText, safeCursor + insertion.length)
    }

    fun insertText(text: String, cursor: Int, insertion: String, cursorOffset: Int = insertion.length): EditResult {
        val safeCursor = cursor.coerceIn(0, text.length)
        val newText = text.substring(0, safeCursor) + insertion + text.substring(safeCursor)
        return EditResult(newText, (safeCursor + cursorOffset).coerceIn(0, newText.length))
    }

    fun dedentCurrentLine(text: String, cursor: Int, tabSize: Int = 4): EditResult {
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0))
            .let { if (safeCursor == 0 || it < 0) 0 else it + 1 }
        var removeCount = 0
        while (removeCount < tabSize && lineStart + removeCount < text.length) {
            val ch = text[lineStart + removeCount]
            if (ch == ' ') removeCount++
            else if (ch == '\t') {
                removeCount++
                break
            } else break
        }
        if (removeCount == 0) return EditResult(text, safeCursor)
        val newText = text.removeRange(lineStart, lineStart + removeCount)
        val newCursor = (safeCursor - removeCount).coerceAtLeast(lineStart)
        return EditResult(newText, newCursor)
    }

    /**
     * When the user presses Backspace inside a line's leading space indentation,
     * delete back to the previous tab stop in one tap instead of a single space.
     * Returns null when normal single-character deletion should proceed.
     */
    fun smartBackspace(
        oldText: String,
        oldCursor: Int,
        newText: String,
        newCursor: Int,
        tabSize: Int = 4
    ): EditResult? {
        if (tabSize <= 1) return null
        // Must be a single-character Backspace (not selection delete or forward delete)
        if (newText.length != oldText.length - 1) return null
        if (oldCursor != newCursor + 1) return null
        val deletedIdx = newCursor
        if (deletedIdx < 0 || deletedIdx >= oldText.length) return null
        if (oldText[deletedIdx] != ' ') return null

        val lineStart = oldText.lastIndexOf('\n', (deletedIdx - 1).coerceAtLeast(0))
            .let { if (deletedIdx == 0 || it < 0) 0 else it + 1 }

        // Only trigger inside leading indentation (all chars from lineStart to oldCursor are spaces)
        for (i in lineStart until oldCursor) {
            if (oldText[i] != ' ') return null
        }

        val leadingSpacesBeforeCursor = oldCursor - lineStart
        if (leadingSpacesBeforeCursor <= 1) return null

        val totalToRemove = if (leadingSpacesBeforeCursor % tabSize == 0) {
            tabSize
        } else {
            leadingSpacesBeforeCursor % tabSize
        }.coerceAtMost(leadingSpacesBeforeCursor)

        if (totalToRemove <= 1) return null

        val removeStart = oldCursor - totalToRemove
        val updated = oldText.removeRange(removeStart, oldCursor)
        return EditResult(updated, removeStart)
    }

    fun toggleLineComment(text: String, cursor: Int): EditResult {
        val safeCursor = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0))
            .let { if (safeCursor == 0 || it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', safeCursor).let { if (it < 0) text.length else it }
        val line = text.substring(lineStart, lineEnd)
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val body = line.substring(indent.length)

        val (newLine, delta) = if (body.startsWith("# ")) {
            indent + body.removePrefix("# ") to -2
        } else if (body.startsWith("#")) {
            indent + body.removePrefix("#") to -1
        } else {
            "$indent# $body" to 2
        }

        val newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd)
        val newCursor = (safeCursor + delta).coerceIn(lineStart, lineStart + newLine.length)
        return EditResult(newText, newCursor)
    }

    fun getLineNumberAt(text: String, cursor: Int): Int {
        val safeCursor = cursor.coerceIn(0, text.length)
        var line = 1
        for (i in 0 until safeCursor) {
            if (text[i] == '\n') line++
        }
        return line
    }

    fun getColumnAt(text: String, cursor: Int): Int {
        val safeCursor = cursor.coerceIn(0, text.length)
        val lastNl = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0))
        return if (safeCursor == 0 || lastNl < 0) safeCursor + 1 else safeCursor - lastNl
    }

    fun getOffsetForLine(text: String, targetLine: Int): Int {
        if (targetLine <= 1) return 0
        var line = 1
        for (i in text.indices) {
            if (text[i] == '\n') {
                line++
                if (line == targetLine) return i + 1
            }
        }
        return text.length
    }
}
