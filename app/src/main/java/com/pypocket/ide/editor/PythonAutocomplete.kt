package com.pypocket.ide.editor

enum class SuggestionKind(val badge: String) {
    KEYWORD("kw"),
    BUILTIN("fn"),
    MODULE("mod"),
    SNIPPET("sn"),
    SYMBOL("var"),
    MEMBER("attr")
}

data class AutocompleteSuggestion(
    val label: String,
    val insertText: String,
    val kind: SuggestionKind,
    val detail: String = ""
)

data class DotQuery(
    val expression: String,
    val partial: String,
    val replaceStart: Int
)

object PythonAutocomplete {

    private val STDLIB_MODULES = listOf(
        "os", "sys", "math", "random", "json", "re", "time", "datetime", "collections",
        "itertools", "functools", "pathlib", "typing", "dataclasses", "csv", "sqlite3",
        "urllib", "http", "asyncio", "threading", "hashlib", "base64", "statistics",
        "decimal", "fractions", "string", "textwrap", "copy", "heapq", "bisect", "enum",
        "abc", "io", "shutil", "tempfile", "glob", "zipfile", "unittest", "logging"
    )

    private val SNIPPETS = listOf(
        AutocompleteSuggestion(
            label = "ifmain",
            insertText = "if __name__ == \"__main__\":\n    main()",
            kind = SuggestionKind.SNIPPET,
            detail = "Точка входу скрипта"
        ),
        AutocompleteSuggestion(
            label = "def",
            insertText = "def function_name(args):\n    pass",
            kind = SuggestionKind.SNIPPET,
            detail = "Оголошення функції"
        ),
        AutocompleteSuggestion(
            label = "class",
            insertText = "class MyClass:\n    def __init__(self):\n        pass",
            kind = SuggestionKind.SNIPPET,
            detail = "Клас з __init__"
        ),
        AutocompleteSuggestion(
            label = "fori",
            insertText = "for i in range(10):\n    print(i)",
            kind = SuggestionKind.SNIPPET,
            detail = "Цикл range"
        ),
        AutocompleteSuggestion(
            label = "try",
            insertText = "try:\n    pass\nexcept Exception as e:\n    print(f\"Помилка: {e}\")",
            kind = SuggestionKind.SNIPPET,
            detail = "Обробка виключень"
        ),
        AutocompleteSuggestion(
            label = "withopen",
            insertText = "with open(\"data.txt\", \"r\", encoding=\"utf-8\") as f:\n    content = f.read()",
            kind = SuggestionKind.SNIPPET,
            detail = "Читання файлу"
        ),
        AutocompleteSuggestion(
            label = "listcomp",
            insertText = "[x for x in items if x]",
            kind = SuggestionKind.SNIPPET,
            detail = "List comprehension"
        ),
        AutocompleteSuggestion(
            label = "asyncdef",
            insertText = "async def fetch():\n    pass",
            kind = SuggestionKind.SNIPPET,
            detail = "Асинхронна функція"
        )
    )

    private val DEF_REGEX = Regex("""^\s*(?:async\s+)?def\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(""", RegexOption.MULTILINE)
    private val CLASS_REGEX = Regex("""^\s*class\s+([A-Za-z_][A-Za-z0-9_]*)""", RegexOption.MULTILINE)
    private val VAR_REGEX = Regex("""^\s*([A-Za-z_][A-Za-z0-9_]*)\s*(?::[^=\n]+)?=""", RegexOption.MULTILINE)
    private val IMPORT_REGEX = Regex("""^\s*(?:import|from)\s+([A-Za-z_][A-Za-z0-9_.]*)""", RegexOption.MULTILINE)

    fun extractWordPrefix(text: String, cursor: Int): Pair<String, Int> {
        val safeCursor = cursor.coerceIn(0, text.length)
        var start = safeCursor
        while (start > 0 && (text[start - 1].isLetterOrDigit() || text[start - 1] == '_')) {
            start--
        }
        return text.substring(start, safeCursor) to start
    }

    fun extractDotQuery(text: String, cursor: Int): DotQuery? {
        val safeCursor = cursor.coerceIn(0, text.length)
        val (partial, wordStart) = extractWordPrefix(text, safeCursor)
        if (wordStart <= 0 || text[wordStart - 1] != '.') return null
        var exprEnd = wordStart - 1
        var exprStart = exprEnd
        while (exprStart > 0 && (text[exprStart - 1].isLetterOrDigit() || text[exprStart - 1] == '_' || text[exprStart - 1] == '.')) {
            exprStart--
        }
        val expr = text.substring(exprStart, exprEnd).trim('.')
        if (expr.isEmpty()) return null
        return DotQuery(expression = expr, partial = partial, replaceStart = wordStart)
    }

    fun extractSymbols(sourceCode: String): List<String> {
        val found = LinkedHashSet<String>()
        DEF_REGEX.findAll(sourceCode).forEach { found.add(it.groupValues[1]) }
        CLASS_REGEX.findAll(sourceCode).forEach { found.add(it.groupValues[1]) }
        VAR_REGEX.findAll(sourceCode).forEach { found.add(it.groupValues[1]) }
        IMPORT_REGEX.findAll(sourceCode).forEach {
            val raw = it.groupValues[1]
            found.add(raw.substringAfterLast('.'))
        }
        return found.toList()
    }

    fun suggest(
        text: String,
        cursor: Int,
        extraSymbols: Collection<String> = emptyList(),
        runtimeMembers: List<String> = emptyList(),
        maxItems: Int = 18
    ): List<AutocompleteSuggestion> {
        val dotQuery = extractDotQuery(text, cursor)
        if (dotQuery != null && runtimeMembers.isNotEmpty()) {
            return runtimeMembers.take(maxItems).map { member ->
                AutocompleteSuggestion(
                    label = member,
                    insertText = member,
                    kind = SuggestionKind.MEMBER
                )
            }
        }

        val (prefix, _) = extractWordPrefix(text, cursor)
        if (prefix.isEmpty()) return emptyList()

        val lower = prefix.lowercase()
        val seen = HashSet<String>()
        val results = ArrayList<AutocompleteSuggestion>()

        fun addIfMatch(item: AutocompleteSuggestion) {
            if (results.size >= maxItems) return
            if (item.label == prefix && item.kind != SuggestionKind.SNIPPET) return
            if (!item.label.lowercase().startsWith(lower)) return
            val key = "${item.label}:${item.kind.name}"
            if (seen.add(key)) results.add(item)
        }

        // Priority 1: snippets
        SNIPPETS.forEach(::addIfMatch)

        // Priority 2: symbols from current & project files
        (extractSymbols(text) + extraSymbols).forEach { sym ->
            addIfMatch(AutocompleteSuggestion(sym, sym, SuggestionKind.SYMBOL))
        }

        // Priority 3: keywords
        PythonSyntaxHighlighter.KEYWORDS.forEach { kw ->
            addIfMatch(AutocompleteSuggestion(kw, kw, SuggestionKind.KEYWORD))
        }

        // Priority 4: builtins
        PythonSyntaxHighlighter.BUILTINS.forEach { bi ->
            val insert = if (bi.first().isLowerCase() && bi !in setOf("self", "cls", "true", "false")) {
                "$bi()"
            } else bi
            addIfMatch(AutocompleteSuggestion(bi, insert, SuggestionKind.BUILTIN))
        }

        // Priority 5: stdlib modules
        STDLIB_MODULES.forEach { mod ->
            addIfMatch(AutocompleteSuggestion(mod, mod, SuggestionKind.MODULE))
        }

        return results.take(maxItems)
    }
}
