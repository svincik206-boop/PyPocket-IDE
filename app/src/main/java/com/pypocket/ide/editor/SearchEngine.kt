package com.pypocket.ide.editor

data class SearchMatch(val start: Int, val end: Int)

data class ReplaceResult(
    val updatedText: String,
    val replacements: Int
)

object SearchEngine {

    fun findAll(
        text: String,
        query: String,
        caseSensitive: Boolean = false,
        useRegex: Boolean = false
    ): List<SearchMatch> {
        if (query.isEmpty() || text.isEmpty()) return emptyList()
        return if (useRegex) {
            runCatching {
                val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                Regex(query, options).findAll(text)
                    .filter { it.range.first <= it.range.last }
                    .map { SearchMatch(it.range.first, it.range.last + 1) }
                    .toList()
            }.getOrDefault(emptyList())
        } else {
            val matches = ArrayList<SearchMatch>()
            var fromIndex = 0
            while (fromIndex <= text.length - query.length) {
                val found = text.indexOf(query, fromIndex, ignoreCase = !caseSensitive)
                if (found < 0) break
                matches.add(SearchMatch(found, found + query.length))
                fromIndex = found + query.length.coerceAtLeast(1)
            }
            matches
        }
    }

    fun replaceOne(
        text: String,
        match: SearchMatch,
        replacement: String,
        query: String,
        caseSensitive: Boolean = false,
        useRegex: Boolean = false
    ): String {
        if (match.start < 0 || match.end > text.length || match.start > match.end) return text
        val actualReplacement = if (useRegex) {
            runCatching {
                val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                val target = text.substring(match.start, match.end)
                Regex(query, options).replaceFirst(target, replacement)
            }.getOrDefault(replacement)
        } else {
            replacement
        }
        return text.substring(0, match.start) + actualReplacement + text.substring(match.end)
    }

    fun replaceAll(
        text: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        useRegex: Boolean = false
    ): ReplaceResult {
        if (query.isEmpty() || text.isEmpty()) return ReplaceResult(text, 0)
        return if (useRegex) {
            runCatching {
                val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
                val regex = Regex(query, options)
                val count = regex.findAll(text).count()
                if (count == 0) ReplaceResult(text, 0)
                else ReplaceResult(regex.replace(text, replacement), count)
            }.getOrDefault(ReplaceResult(text, 0))
        } else {
            val matches = findAll(text, query, caseSensitive, useRegex = false)
            if (matches.isEmpty()) return ReplaceResult(text, 0)
            val sb = StringBuilder(text.length)
            var last = 0
            for (m in matches) {
                sb.append(text, last, m.start)
                sb.append(replacement)
                last = m.end
            }
            sb.append(text, last, text.length)
            ReplaceResult(sb.toString(), matches.size)
        }
    }
}
