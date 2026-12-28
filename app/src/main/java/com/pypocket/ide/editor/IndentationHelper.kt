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
