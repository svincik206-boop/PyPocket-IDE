package com.pypocket.ide

import androidx.compose.ui.graphics.Color
import com.pypocket.ide.data.ZipUtils
import com.pypocket.ide.editor.AnsiParser
import com.pypocket.ide.editor.IndentationHelper
import com.pypocket.ide.editor.PythonAutocomplete
import com.pypocket.ide.editor.PythonSyntaxHighlighter
import com.pypocket.ide.editor.SearchEngine
import com.pypocket.ide.editor.SuggestionKind
import com.pypocket.ide.editor.TokenType
import com.pypocket.ide.editor.TracebackParser
import com.pypocket.ide.editor.UndoRedoManager
import com.pypocket.ide.python.PythonVersionCatalog
import com.pypocket.ide.ui.theme.IdeThemeId
import com.pypocket.ide.ui.theme.paletteFor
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

    @Test
    fun smartBackspaceDeletesFullIndentLevel() {
        // 4 spaces -> 0 spaces in one Backspace
        val r1 = IndentationHelper.smartBackspace(
            oldText = "def f():\n    ",
            oldCursor = 13,
            newText = "def f():\n   ",
            newCursor = 12,
            tabSize = 4
        )
        assertNotNull(r1)
        assertEquals("def f():\n", r1!!.text)
        assertEquals(9, r1.cursor)

        // 8 spaces -> 4 spaces
        val r2 = IndentationHelper.smartBackspace(
            oldText = "        x = 1",
            oldCursor = 8,
            newText = "       x = 1",
            newCursor = 7,
            tabSize = 4
        )
        assertNotNull(r2)
        assertEquals("    x = 1", r2!!.text)
        assertEquals(4, r2.cursor)

        // 6 spaces -> snaps back to 4 spaces (previous tab stop)
        val r3 = IndentationHelper.smartBackspace(
            oldText = "      ",
            oldCursor = 6,
            newText = "     ",
            newCursor = 5,
            tabSize = 4
        )
        assertNotNull(r3)
        assertEquals("    ", r3!!.text)
        assertEquals(4, r3.cursor)

        // 2-space tab size
        val r4 = IndentationHelper.smartBackspace(
            oldText = "  print()",
            oldCursor = 2,
            newText = " print()",
            newCursor = 1,
            tabSize = 2
        )
        assertNotNull(r4)
        assertEquals("print()", r4!!.text)
        assertEquals(0, r4.cursor)

        // Non-leading space must NOT trigger smart backspace
        val normal = IndentationHelper.smartBackspace(
            oldText = "a b",
            oldCursor = 2,
            newText = "ab",
            newCursor = 1,
            tabSize = 4
        )
        assertNull(normal)

        // Forward delete (cursor unchanged) must NOT trigger smart backspace
        val fwd = IndentationHelper.smartBackspace(
            oldText = "    x",
            oldCursor = 0,
            newText = "   x",
            newCursor = 0,
            tabSize = 4
        )
        assertNull(fwd)
    }

    @Test
    fun themesCatalogContainsSixteenValidPalettes() {
        val all = IdeThemeId.entries
        assertEquals(16, all.size)
        assertEquals(12, all.count { it.isDark })
        assertEquals(4, all.count { !it.isDark })
        all.forEach { id ->
            val p = paletteFor(id)
            assertEquals(id, p.id)
            assertEquals(id.isDark, p.isDark)
        }
    }

    @Test
    fun ansiParserHandlesColorsStylesAndNonSgrSequences() {
        val raw = "\u001B[31mred\u001B[0m plain \u001B[1;4;44mstyled\u001B[0m \u001B[2J\u001B]0;title\u0007end"
        val spans = AnsiParser.parse(raw).spans
        assertEquals("red", spans[0].text)
        assertEquals(Color(0xFFCD3131), spans[0].style.foreground)
        assertEquals(" plain ", spans[1].text)
        assertNull(spans[1].style.foreground)
        assertEquals("styled", spans[2].text)
        assertTrue(spans[2].style.bold)
        assertTrue(spans[2].style.underline)
        assertEquals(Color(0xFF2472C8), spans[2].style.background)
        assertEquals(" end", spans.last().text)
        assertEquals("red plain styled  end", AnsiParser.stripAnsi(raw))
    }

    @Test
    fun ansiParserSupports256AndTrueColor() {
        val spans = AnsiParser.parse("\u001B[38;5;196mA\u001B[38;2;10;20;30mB\u001B[48;5;232mC").spans
        assertEquals(Color(255, 0, 0), spans[0].style.foreground)
        assertEquals(Color(10, 20, 30), spans[1].style.foreground)
        assertEquals(Color(8, 8, 8), spans[2].style.background)
    }

    @Test
    fun ansiParserKeepsIncompleteTailForNextChunk() {
        val (clean, tail) = AnsiParser.splitIncompleteTail("\u001B[31mred\u001B[3")
        assertEquals("\u001B[31mred", clean)
        assertEquals("\u001B[3", tail)
    }

    @Test
    fun pythonVersionCatalogCoversChaquopyFlavors() {
        val versions = PythonVersionCatalog.ALL.map { it.version }
        assertEquals(listOf("3.10", "3.11", "3.12", "3.13", "3.14", "3.15"), versions)
        assertEquals("PyPocketIDE-py3.13.apk", PythonVersionCatalog.expectedApkAssetName("3.13"))
    }
}
