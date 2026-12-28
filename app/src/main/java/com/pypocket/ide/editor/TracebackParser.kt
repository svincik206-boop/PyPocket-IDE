package com.pypocket.ide.editor

data class TracebackFrame(
    val filePath: String,
    val lineNumber: Int,
    val rawMatch: String
)

object TracebackParser {
    private val FILE_LINE_REGEX = Regex("""File "([^"]+)", line (\d+)""")

    fun parseFrames(output: String): List<TracebackFrame> {
        return FILE_LINE_REGEX.findAll(output).mapNotNull { match ->
            val path = match.groupValues[1]
            val line = match.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            if (line <= 0) null else TracebackFrame(path, line, match.value)
        }.toList()
    }

    fun lastErrorLineForFile(output: String, filePath: String): Int? {
        return parseFrames(output)
            .lastOrNull { it.filePath == filePath || filePath.endsWith(it.filePath) || it.filePath.endsWith(filePath) }
            ?.lineNumber
    }
}
