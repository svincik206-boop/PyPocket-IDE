package com.pypocket.ide.editor

import androidx.compose.ui.graphics.Color

/**
 * Text style applied by ANSI SGR escape sequences (ESC [ ... m).
 */
data class AnsiStyle(
    val foreground: Color? = null,
    val background: Color? = null,
    val bold: Boolean = false,
    val dim: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val inverse: Boolean = false
)

data class AnsiSpan(
    val text: String,
    val style: AnsiStyle
)

/**
 * Parses ANSI escape sequences (SGR colors/styles) into styled spans.
 * Non-SGR CSI/OSC escape sequences are removed from the visible text.
 */
object AnsiParser {

    private const val ESC = '\u001B'

    data class Result(
        val spans: List<AnsiSpan>,
        val incompleteTail: String,
        /** Raw offset right after the last complete screen-clear sequence, or -1 if none. */
        val screenClearEnd: Int = -1
    )

    // Standard 16 ANSI colors (xterm palette).
    private val BASE_COLORS = longArrayOf(
        0xFF000000, 0xFFCD3131, 0xFF0DBC79, 0xFFE5E510, 0xFF2472C8, 0xFFBC3FBC, 0xFF11A8CD, 0xFFE5E5E5,
        0xFF666666, 0xFFF14C4C, 0xFF23D18B, 0xFFF5F543, 0xFF3B8EEA, 0xFFD670D6, 0xFF29B8DB, 0xFFFFFFFF
    )

    fun parse(text: String, baseStyle: AnsiStyle = AnsiStyle()): Result {
        val spans = ArrayList<AnsiSpan>()
        val plain = StringBuilder()
        var style = baseStyle
        var incompleteTail = ""
        var screenClearEnd = -1
        val n = text.length

        fun flush() {
            if (plain.isNotEmpty()) {
                spans.add(AnsiSpan(plain.toString(), style))
                plain.clear()
            }
        }

        var i = 0
        while (i < n) {
            val ch = text[i]
            if (ch != ESC) {
                plain.append(ch)
                i++
                continue
            }
            if (i + 1 >= n) {
                incompleteTail = text.substring(i)
                break
            }
            when (text[i + 1]) {
                '[' -> {
                    var j = i + 2
                    while (j < n && text[j] !in '\u0040'..'\u007E') j++
                    if (j >= n) {
                        incompleteTail = text.substring(i)
                        break
                    }
                    val finalChar = text[j]
                    val params = text.substring(i + 2, j)
                    if (finalChar == 'm') {
                        flush()
                        style = applySgr(params, style)
                    } else if (finalChar == 'J' && isScreenClear(params)) {
                        screenClearEnd = j + 1
                    }
                    i = j + 1
                }
                ']' -> {
                    val end = findStringTerminator(text, i + 2)
                    if (end == -1) {
                        incompleteTail = text.substring(i)
                        break
                    }
                    i = end
                }
                'P', 'X', '^', '_' -> {
                    val end = findStringTerminator(text, i + 2)
                    if (end == -1) {
                        incompleteTail = text.substring(i)
                        break
                    }
                    i = end
                }
                '(', ')', '*', '+', '-', '.', '/', '#', ' ' -> {
                    if (i + 2 >= n) {
                        incompleteTail = text.substring(i)
                        break
                    }
                    i += 3
                }
                else -> i += 2
            }
        }
        flush()
        return Result(spans, incompleteTail, screenClearEnd)
    }

    /** ESC[2J erases the whole display; ESC[3J also erases the scrollback. */
    private fun isScreenClear(params: String): Boolean {
        val code = params.substringBefore(';').trim().toIntOrNull() ?: 0
        return code == 2 || code == 3
    }

    /** Returns the text with every ANSI escape sequence removed. */
    fun stripAnsi(text: String): String = parse(text).spans.joinToString("") { it.text }

    /**
     * Splits [text] into the part whose escape sequences are complete and an
     * incomplete escape suffix that may continue in the next chunk.
     */
    fun splitIncompleteTail(text: String): Pair<String, String> {
        val res = parse(text)
        val tail = res.incompleteTail
        return if (tail.isEmpty()) text to "" else text.substring(0, text.length - tail.length) to tail
    }

    private fun findStringTerminator(text: String, start: Int): Int {
        var j = start
        while (j < text.length) {
            val c = text[j]
            if (c == '\u0007') return j + 1
            if (c == ESC) {
                if (j + 1 >= text.length) return -1
                if (text[j + 1] == '\\') return j + 2
            }
            j++
        }
        return -1
    }

    private fun applySgr(rawParams: String, current: AnsiStyle): AnsiStyle {
        var style = current
        val tokens = if (rawParams.isEmpty()) listOf("") else rawParams.split(';')
        var idx = 0
        while (idx < tokens.size) {
            val token = tokens[idx]
            if (token.contains(':')) {
                val sub = token.split(':')
                val code = sub[0].toIntOrNull() ?: 0
                if ((code == 38 || code == 48) && sub.size >= 3) {
                    val color = parseExtendedColor(sub.drop(1))
                    style = if (code == 38) style.copy(foreground = color) else style.copy(background = color)
                } else {
                    style = applyBasic(code, style)
                }
                idx++
                continue
            }
            val code = token.toIntOrNull() ?: 0
            if (code == 38 || code == 48) {
                val mode = tokens.getOrNull(idx + 1)?.toIntOrNull()
                if (mode == 5) {
                    val color = color256(tokens.getOrNull(idx + 2)?.toIntOrNull() ?: 0)
                    style = if (code == 38) style.copy(foreground = color) else style.copy(background = color)
                    idx += 3
                    continue
                } else if (mode == 2) {
                    val color = Color(
                        (tokens.getOrNull(idx + 2)?.toIntOrNull() ?: 0).coerceIn(0, 255),
                        (tokens.getOrNull(idx + 3)?.toIntOrNull() ?: 0).coerceIn(0, 255),
                        (tokens.getOrNull(idx + 4)?.toIntOrNull() ?: 0).coerceIn(0, 255)
                    )
                    style = if (code == 38) style.copy(foreground = color) else style.copy(background = color)
                    idx += 5
                    continue
                }
                idx++
                continue
            }
            style = applyBasic(code, style)
            idx++
        }
        return style
    }

    private fun parseExtendedColor(parts: List<String>): Color {
        val nums = parts.map { it.toIntOrNull() ?: 0 }
        return when (nums.firstOrNull()) {
            5 -> color256(nums.getOrNull(1) ?: 0)
            2 -> {
                // Colon form may carry a color-space id: 2:cs:r:g:b
                val rgb = if (nums.size >= 5) nums.drop(2) else nums.drop(1)
                Color(
                    (rgb.getOrNull(0) ?: 0).coerceIn(0, 255),
                    (rgb.getOrNull(1) ?: 0).coerceIn(0, 255),
                    (rgb.getOrNull(2) ?: 0).coerceIn(0, 255)
                )
            }
            else -> Color(BASE_COLORS[7])
        }
    }

    private fun applyBasic(code: Int, s: AnsiStyle): AnsiStyle = when (code) {
        0 -> AnsiStyle()
        1 -> s.copy(bold = true)
        2 -> s.copy(dim = true)
        3 -> s.copy(italic = true)
        4 -> s.copy(underline = true)
        7 -> s.copy(inverse = true)
        9 -> s.copy(strikethrough = true)
        21, 22 -> s.copy(bold = false, dim = false)
        23 -> s.copy(italic = false)
        24 -> s.copy(underline = false)
        27 -> s.copy(inverse = false)
        29 -> s.copy(strikethrough = false)
        in 30..37 -> s.copy(foreground = color16(code - 30))
        39 -> s.copy(foreground = null)
        in 40..47 -> s.copy(background = color16(code - 40))
        49 -> s.copy(background = null)
        in 90..97 -> s.copy(foreground = color16(8 + code - 90))
        in 100..107 -> s.copy(background = color16(8 + code - 100))
        else -> s
    }

    private fun color16(index: Int): Color = Color(BASE_COLORS[index.coerceIn(0, 15)])

    private fun color256(index: Int): Color {
        val v = index.coerceIn(0, 255)
        return when {
            v < 16 -> color16(v)
            v < 232 -> {
                val idx = v - 16
                val r = idx / 36
                val g = (idx / 6) % 6
                val b = idx % 6
                Color(cubeLevel(r), cubeLevel(g), cubeLevel(b))
            }
            else -> {
                val gray = 8 + (v - 232) * 10
                Color(gray, gray, gray)
            }
        }
    }

    private fun cubeLevel(x: Int): Int = if (x == 0) 0 else 55 + x * 40
}
