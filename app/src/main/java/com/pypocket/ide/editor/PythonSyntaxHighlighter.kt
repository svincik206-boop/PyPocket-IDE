package com.pypocket.ide.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.pypocket.ide.ui.theme.SyntaxColors

enum class TokenType {
    PLAIN, KEYWORD, BUILTIN, STRING, COMMENT, NUMBER, DECORATOR, FUNCTION_NAME, CLASS_NAME, OPERATOR
}

data class SyntaxToken(
    val start: Int,
    val end: Int,
    val type: TokenType
)

data class HighlightRange(
    val start: Int,
    val end: Int,
    val isActive: Boolean = false
)

object PythonSyntaxHighlighter {

    val KEYWORDS = setOf(
        "False", "None", "True", "and", "as", "assert", "async", "await", "break",
        "class", "continue", "def", "del", "elif", "else", "except", "finally",
        "for", "from", "global", "if", "import", "in", "is", "lambda", "match",
        "case", "nonlocal", "not", "or", "pass", "raise", "return", "try", "type",
        "while", "with", "yield"
    )

    val BUILTINS = setOf(
        "abs", "all", "any", "ascii", "bin", "bool", "bytearray", "bytes",
        "callable", "chr", "classmethod", "compile", "complex", "delattr",
        "dict", "dir", "divmod", "enumerate", "eval", "exec", "filter", "float",
        "format", "frozenset", "getattr", "globals", "hasattr", "hash", "help",
        "hex", "id", "input", "int", "isinstance", "issubclass", "iter", "len",
        "list", "locals", "map", "max", "memoryview", "min", "next", "object",
        "oct", "open", "ord", "pow", "print", "property", "range", "repr",
        "reversed", "round", "set", "setattr", "slice", "sorted", "staticmethod",
        "str", "sum", "super", "tuple", "vars", "zip", "Exception", "ValueError",
        "TypeError", "KeyError", "IndexError", "RuntimeError", "FileNotFoundError",
        "ZeroDivisionError", "ImportError", "AttributeError", "StopIteration",
        "KeyboardInterrupt", "__name__", "__main__", "__init__", "self", "cls"
    )

    /**
     * Single-pass linear scanner that handles triple-quoted strings, prefixed strings,
     * comments, decorators, numbers, def/class names, keywords, builtins, and operators.
     */
    fun tokenize(code: String, fileExtension: String = "py"): List<SyntaxToken> {
        if (code.isEmpty()) return emptyList()
        return when (fileExtension.lowercase()) {
            "py", "pyw", "pyi" -> tokenizePython(code)
            "json" -> tokenizeJson(code)
            "md" -> tokenizeMarkdown(code)
            else -> emptyList()
        }
    }

    private fun tokenizePython(code: String): List<SyntaxToken> {
        val tokens = ArrayList<SyntaxToken>(code.length / 6 + 8)
        val n = code.length
        var i = 0
        var prevIdentKeyword: String? = null

        while (i < n) {
            val ch = code[i]

            // Comment
            if (ch == '#') {
                val start = i
                while (i < n && code[i] != '\n') i++
                tokens.add(SyntaxToken(start, i, TokenType.COMMENT))
                continue
            }

            // Decorator at start of line
            if (ch == '@' && (i == 0 || code[i - 1] == '\n' || isIndentBefore(code, i))) {
                val start = i
                i++
                while (i < n && (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '.')) i++
                tokens.add(SyntaxToken(start, i, TokenType.DECORATOR))
                prevIdentKeyword = null
                continue
            }

            // String with optional prefix (f, r, b, u, fr, rf, rb, br)
            val prefixLen = stringPrefixLength(code, i)
            if (prefixLen >= 0) {
                val quotePos = i + prefixLen
                val quoteChar = code[quotePos]
                val isTriple = quotePos + 2 < n && code[quotePos + 1] == quoteChar && code[quotePos + 2] == quoteChar
                val start = i
                i = quotePos + if (isTriple) 3 else 1
                while (i < n) {
                    val cur = code[i]
                    if (cur == '\\' && i + 1 < n) {
                        i += 2
                        continue
                    }
                    if (isTriple) {
                        if (cur == quoteChar && i + 2 < n && code[i + 1] == quoteChar && code[i + 2] == quoteChar) {
                            i += 3
                            break
                        }
                    } else {
                        if (cur == quoteChar || cur == '\n') {
                            if (cur == quoteChar) i++
                            break
                        }
                    }
                    i++
                }
                tokens.add(SyntaxToken(start, i, TokenType.STRING))
                prevIdentKeyword = null
                continue
            }

            // Number literal
            if (ch.isDigit() || (ch == '.' && i + 1 < n && code[i + 1].isDigit())) {
                val start = i
                if (ch == '0' && i + 1 < n && code[i + 1] in "xXbBoO") {
                    i += 2
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                } else {
                    while (i < n && (code[i].isDigit() || code[i] == '_' || code[i] == '.')) i++
                    if (i < n && (code[i] == 'e' || code[i] == 'E')) {
                        i++
                        if (i < n && (code[i] == '+' || code[i] == '-')) i++
                        while (i < n && code[i].isDigit()) i++
                    }
                    if (i < n && (code[i] == 'j' || code[i] == 'J')) i++
                }
                tokens.add(SyntaxToken(start, i, TokenType.NUMBER))
                prevIdentKeyword = null
                continue
            }

            // Identifier / keyword / builtin
            if (ch.isLetter() || ch == '_') {
                val start = i
                while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                val word = code.substring(start, i)
                val type = when {
                    prevIdentKeyword == "def" -> TokenType.FUNCTION_NAME
                    prevIdentKeyword == "class" -> TokenType.CLASS_NAME
                    word in KEYWORDS -> TokenType.KEYWORD
                    word in BUILTINS -> TokenType.BUILTIN
                    else -> TokenType.PLAIN
                }
                if (type != TokenType.PLAIN) {
                    tokens.add(SyntaxToken(start, i, type))
                }
                prevIdentKeyword = if (word == "def" || word == "class") word else null
                continue
            }

            // Whitespace doesn't reset prevIdentKeyword (e.g., `def foo`)
            if (ch == ' ' || ch == '\t') {
                i++
                continue
            }

            // Operators / punctuation
            if (ch in "+-*/%=<>!&|^~:") {
                tokens.add(SyntaxToken(i, i + 1, TokenType.OPERATOR))
                prevIdentKeyword = null
                i++
                continue
            }

            if (ch == '\n' || ch == '(' || ch == ')' || ch == ',' || ch == ';') {
                prevIdentKeyword = null
            }
            i++
        }
        return tokens
    }

    private fun tokenizeJson(code: String): List<SyntaxToken> {
        val tokens = ArrayList<SyntaxToken>()
        val n = code.length
        var i = 0
        while (i < n) {
            val ch = code[i]
            when {
                ch == '"' -> {
                    val start = i++
                    while (i < n) {
                        if (code[i] == '\\' && i + 1 < n) i += 2
                        else if (code[i] == '"') {
                            i++
                            break
                        } else i++
                    }
                    // Look ahead to check if this string is a key
                    var j = i
                    while (j < n && (code[j] == ' ' || code[j] == '\t')) j++
                    val type = if (j < n && code[j] == ':') TokenType.FUNCTION_NAME else TokenType.STRING
                    tokens.add(SyntaxToken(start, i, type))
                }
                ch.isDigit() || (ch == '-' && i + 1 < n && code[i + 1].isDigit()) -> {
                    val start = i++
                    while (i < n && (code[i].isDigit() || code[i] in ".eE+-")) i++
                    tokens.add(SyntaxToken(start, i, TokenType.NUMBER))
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < n && code[i].isLetter()) i++
                    val word = code.substring(start, i)
                    if (word == "true" || word == "false" || word == "null") {
                        tokens.add(SyntaxToken(start, i, TokenType.KEYWORD))
                    }
                }
                else -> i++
            }
        }
        return tokens
    }

    private fun tokenizeMarkdown(code: String): List<SyntaxToken> {
        val tokens = ArrayList<SyntaxToken>()
        var offset = 0
        for (line in code.split('\n')) {
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("#") -> tokens.add(SyntaxToken(offset, offset + line.length, TokenType.FUNCTION_NAME))
                trimmed.startsWith("```") -> tokens.add(SyntaxToken(offset, offset + line.length, TokenType.COMMENT))
                trimmed.startsWith("- ") || trimmed.startsWith("* ") ->
                    tokens.add(SyntaxToken(offset, offset + line.indexOf(trimmed[0]) + 1, TokenType.KEYWORD))
            }
            offset += line.length + 1
        }
        return tokens
    }

    private fun isIndentBefore(code: String, index: Int): Boolean {
        var j = index - 1
        while (j >= 0 && code[j] != '\n') {
            if (code[j] != ' ' && code[j] != '\t') return false
            j--
        }
        return true
    }

    private fun stringPrefixLength(code: String, i: Int): Int {
        val n = code.length
        if (i >= n) return -1
        val c0 = code[i]
        if (c0 == '"' || c0 == '\'') return 0
        val lower0 = c0.lowercaseChar()
        if (lower0 in "frbu" && i + 1 < n) {
            val c1 = code[i + 1]
            if (c1 == '"' || c1 == '\'') return 1
            val lower1 = c1.lowercaseChar()
            if ((lower0 == 'f' && lower1 == 'r') || (lower0 == 'r' && lower1 == 'f') ||
                (lower0 == 'b' && lower1 == 'r') || (lower0 == 'r' && lower1 == 'b')
            ) {
                if (i + 2 < n && (code[i + 2] == '"' || code[i + 2] == '\'')) return 2
            }
        }
        return -1
    }

    fun highlight(
        code: String,
        colors: SyntaxColors,
        fileExtension: String = "py",
        searchRanges: List<HighlightRange> = emptyList()
    ): AnnotatedString {
        val builder = AnnotatedString.Builder(code)
        builder.addStyle(SpanStyle(color = colors.plain), 0, code.length)

        for (token in tokenize(code, fileExtension)) {
            if (token.start >= token.end || token.end > code.length) continue
            val style = when (token.type) {
                TokenType.KEYWORD -> SpanStyle(color = colors.keyword, fontWeight = FontWeight.SemiBold)
                TokenType.BUILTIN -> SpanStyle(color = colors.builtin)
                TokenType.STRING -> SpanStyle(color = colors.string)
                TokenType.COMMENT -> SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic)
                TokenType.NUMBER -> SpanStyle(color = colors.number)
                TokenType.DECORATOR -> SpanStyle(color = colors.decorator, fontStyle = FontStyle.Italic)
                TokenType.FUNCTION_NAME -> SpanStyle(color = colors.functionName, fontWeight = FontWeight.Medium)
                TokenType.CLASS_NAME -> SpanStyle(color = colors.className, fontWeight = FontWeight.SemiBold)
                TokenType.OPERATOR -> SpanStyle(color = colors.operator)
                TokenType.PLAIN -> SpanStyle(color = colors.plain)
            }
            builder.addStyle(style, token.start, token.end)
        }

        for (range in searchRanges) {
            val s = range.start.coerceIn(0, code.length)
            val e = range.end.coerceIn(0, code.length)
            if (s < e) {
                builder.addStyle(
                    SpanStyle(
                        background = if (range.isActive) colors.searchActiveBg else colors.searchMatchBg,
                        color = if (range.isActive) Color(0xFF11111B) else Color.Unspecified
                    ),
                    s,
                    e
                )
            }
        }

        return builder.toAnnotatedString()
    }
}
