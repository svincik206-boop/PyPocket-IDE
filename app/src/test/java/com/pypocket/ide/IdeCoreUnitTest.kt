package com.pypocket.ide

import com.pypocket.ide.data.ZipUtils
import com.pypocket.ide.editor.IndentationHelper
import com.pypocket.ide.editor.PythonAutocomplete
import com.pypocket.ide.editor.PythonSyntaxHighlighter
import com.pypocket.ide.editor.SearchEngine
import com.pypocket.ide.editor.SuggestionKind
import com.pypocket.ide.editor.TokenType
import com.pypocket.ide.editor.TracebackParser
import com.pypocket.ide.editor.UndoRedoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class IdeCoreUnitTest {

    @Test
    fun syntaxHighlighterDetectsPythonTokens() {
        val code = """
            @staticmethod
            def greet(name):
                # comment
                msg = f"Hello {name}"
                return 42
        """.trimIndent()
        val tokens = PythonSyntaxHighlighter.tokenize(code, "py")
        assertTrue(tokens.any { it.type == TokenType.DECORATOR && code.substring(it.start, it.end) == "@staticmethod" })
        assertTrue(tokens.any { it.type == TokenType.KEYWORD && code.substring(it.start, it.end) == "def" })
        assertTrue(tokens.any { it.type == TokenType.FUNCTION_NAME && code.substring(it.start, it.end) == "greet" })
        assertTrue(tokens.any { it.type == TokenType.COMMENT })
        assertTrue(tokens.any { it.type == TokenType.STRING })
        assertTrue(tokens.any { it.type == TokenType.NUMBER && code.substring(it.start, it.end) == "42" })
    }

    @Test
    fun syntaxHighlighterHandlesJsonKeysAndValues() {
        val json = """{"name": "PyPocket", "version": 1, "active": true}"""
        val tokens = PythonSyntaxHighlighter.tokenize(json, "json")
        assertTrue(tokens.any { it.type == TokenType.FUNCTION_NAME && json.substring(it.start, it.end) == "\"name\"" })
        assertTrue(tokens.any { it.type == TokenType.STRING && json.substring(it.start, it.end) == "\"PyPocket\"" })
        assertTrue(tokens.any { it.type == TokenType.KEYWORD && json.substring(it.start, it.end) == "true" })
        assertTrue(tokens.any { it.type == TokenType.NUMBER && json.substring(it.start, it.end) == "1" })
    }

    @Test
    fun undoRedoManagesHistoryAndBranching() {
        val mgr = UndoRedoManager(maxHistory = 3)
        mgr.reset("a", 1)
        mgr.recordChange("ab", 2)
        mgr.recordChange("abc", 3)
        assertTrue(mgr.canUndo)
        assertFalse(mgr.canRedo)

        val u1 = mgr.undo()
        assertNotNull(u1)
        assertEquals("ab", u1!!.text)
        assertTrue(mgr.canRedo)

        // Branching edit clears redo stack
        mgr.recordChange("abX", 3)
        assertFalse(mgr.canRedo)
        assertEquals("ab", mgr.undo()!!.text)
        assertEquals("abX", mgr.redo()!!.text)
    }

    @Test
    fun searchAndReplaceLiteralAndRegex() {
        val text = "Foo bar foo BAR foo"
        val literal = SearchEngine.findAll(text, "foo", caseSensitive = false)
        assertEquals(3, literal.size)

        val sensitive = SearchEngine.findAll(text, "foo", caseSensitive = true)
        assertEquals(2, sensitive.size)

        val replaced = SearchEngine.replaceAll(text, "foo", "baz", caseSensitive = true)
        assertEquals(2, replaced.replacements)
        assertEquals("Foo bar baz BAR baz", replaced.updatedText)

        val regex = SearchEngine.findAll("x1 y22 z333", """\d+""", useRegex = true)
        assertEquals(3, regex.size)
    }

    @Test
    fun autocompleteExtractsSymbolsAndSuggestsMatches() {
        val code = """
            import math
            def calculate_area(r):
                total_sum = r * r
                return total_sum
            calc
        """.trimIndent()
        val symbols = PythonAutocomplete.extractSymbols(code)
        assertTrue("math" in symbols)
        assertTrue("calculate_area" in symbols)
        assertTrue("total_sum" in symbols)

        val suggestions = PythonAutocomplete.suggest(code, code.length)
        assertTrue(suggestions.any { it.label == "calculate_area" && it.kind == SuggestionKind.SYMBOL })

        val dotQuery = PythonAutocomplete.extractDotQuery("result = math.sq", 16)
        assertNotNull(dotQuery)
        assertEquals("math", dotQuery!!.expression)
        assertEquals("sq", dotQuery.partial)
    }

    @Test
    fun indentationHelperSmartNewlineDedentAndComment() {
        val code = "if True:"
        val next = IndentationHelper.insertSmartNewline(code, code.length, tabSize = 4)
        assertEquals("if True:\n    ", next.text)
        assertEquals(next.text.length, next.cursor)

        val dedented = IndentationHelper.dedentCurrentLine("    print(1)", 10, tabSize = 4)
        assertEquals("print(1)", dedented.text)

        val commented = IndentationHelper.toggleLineComment("    x = 1", 6)
        assertEquals("    # x = 1", commented.text)

        val uncommented = IndentationHelper.toggleLineComment(commented.text, commented.cursor)
        assertEquals("    x = 1", uncommented.text)
    }

    @Test
    fun tracebackParserExtractsFramesAndLastLine() {
        val tb = """
            Traceback (most recent call last):
              File "/data/user/0/com.pypocket.ide/files/projects/demo/main.py", line 14, in <module>
                boom()
              File "/data/user/0/com.pypocket.ide/files/projects/demo/utils.py", line 3, in boom
                return 1 / 0
            ZeroDivisionError: division by zero
        """.trimIndent()
        val frames = TracebackParser.parseFrames(tb)
        assertEquals(2, frames.size)
        assertEquals(14, TracebackParser.lastErrorLineForFile(tb, "main.py"))
        assertEquals(3, TracebackParser.lastErrorLineForFile(tb, "utils.py"))
        assertNull(TracebackParser.lastErrorLineForFile(tb, "other.py"))
    }

    @Test
    fun zipUtilsRoundTripsAndBlocksZipSlip() {
        val srcDir = Files.createTempDirectory("pypocket_src").toFile()
        val dstDir = Files.createTempDirectory("pypocket_dst").toFile()
        try {
            srcDir.resolve("main.py").writeText("print('hi')")
            srcDir.resolve("sub").mkdirs()
            srcDir.resolve("sub/helper.py").writeText("X = 1")

            val baos = ByteArrayOutputStream()
            val zippedCount = ZipUtils.zipDirectory(srcDir, baos)
            assertEquals(2, zippedCount)

            val unzippedCount = ZipUtils.unzipSafely(ByteArrayInputStream(baos.toByteArray()), dstDir)
            assertEquals(2, unzippedCount)
            assertEquals("print('hi')", dstDir.resolve("main.py").readText())
            assertEquals("X = 1", dstDir.resolve("sub/helper.py").readText())

            // Craft malicious zip entry escaping targetDir
            val evilBaos = ByteArrayOutputStream()
            ZipOutputStream(evilBaos).use { zos ->
                zos.putNextEntry(ZipEntry("../../evil.txt"))
                zos.write("pwn".toByteArray())
                zos.closeEntry()
            }
            var threw = false
            try {
                ZipUtils.unzipSafely(ByteArrayInputStream(evilBaos.toByteArray()), dstDir)
            } catch (_: SecurityException) {
                threw = true
            }
            assertTrue("Zip Slip entry must be rejected", threw)
        } finally {
            srcDir.deleteRecursively()
            dstDir.deleteRecursively()
        }
    }
}
