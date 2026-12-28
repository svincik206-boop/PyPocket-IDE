package com.pypocket.ide.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

class FileRepository(private val context: Context) {

    val projectsRoot: File = File(context.filesDir, "projects").apply { mkdirs() }

    init {
        ensureStarterProject()
    }

    fun listProjects(): List<File> {
        return (projectsRoot.listFiles() ?: emptyArray())
            .filter { it.isDirectory }
            .sortedBy { it.name.lowercase() }
    }

    fun createProject(rawName: String): File {
        val safeName = sanitizeName(rawName).ifBlank { "project_${System.currentTimeMillis() % 10000}" }
        val dir = File(projectsRoot, safeName)
        dir.mkdirs()
        val mainFile = File(dir, "main.py")
        if (!mainFile.exists()) {
            mainFile.writeText(
                """
                # Проєкт: $safeName
                def main():
                    print("Привіт з PyPocket IDE!")


                if __name__ == "__main__":
                    main()
                """.trimIndent() + "\n"
            )
        }
        return dir
    }

    fun deleteProject(projectDir: File): Boolean {
        val deleted = projectDir.deleteRecursively()
        if (listProjects().isEmpty()) {
            ensureStarterProject()
        }
        return deleted
    }

    fun listFiles(projectDir: File, query: String = ""): List<FileItem> {
        if (!projectDir.exists()) return emptyList()
        val rootPath = projectDir.canonicalFile.toPath()
        val q = query.trim().lowercase()
        val items = ArrayList<FileItem>()

        fun walk(dir: File, depth: Int) {
            val children = (dir.listFiles() ?: emptyArray())
                .filter { !it.name.startsWith("__pycache__") }
                .sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
            for (child in children) {
                val rel = rootPath.relativize(child.canonicalFile.toPath())
                    .toString()
                    .replace(File.separatorChar, '/')
                val matches = q.isEmpty() || child.name.lowercase().contains(q) || rel.lowercase().contains(q)
                if (matches) {
                    items.add(
                        FileItem(
                            file = child,
                            relativePath = rel,
                            isDirectory = child.isDirectory,
                            depth = depth,
                            sizeBytes = if (child.isFile) child.length() else 0L
                        )
                    )
                }
                if (child.isDirectory) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(projectDir, 0)
        return items
    }

    fun readFile(file: File): String {
        return runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
    }

    fun writeFile(file: File, content: String) {
        file.parentFile?.mkdirs()
        file.writeText(content, Charsets.UTF_8)
    }

    fun createFile(projectDir: File, relativePath: String, content: String = ""): File {
        val cleaned = relativePath.trim().trimStart('/').replace('\\', '/')
        require(cleaned.isNotEmpty() && !cleaned.contains("..")) { "Некоректна назва файлу" }
        val file = File(projectDir, cleaned)
        file.parentFile?.mkdirs()
        if (!file.exists()) {
            file.writeText(content, Charsets.UTF_8)
        }
        return file
    }

    fun createFolder(projectDir: File, relativePath: String): File {
        val cleaned = relativePath.trim().trimStart('/').replace('\\', '/')
        require(cleaned.isNotEmpty() && !cleaned.contains("..")) { "Некоректна назва папки" }
        val dir = File(projectDir, cleaned)
        dir.mkdirs()
        return dir
    }

    fun rename(file: File, newName: String): File? {
        val safe = sanitizeName(newName)
        if (safe.isEmpty()) return null
        val target = File(file.parentFile, safe)
        if (target.exists()) return null
        return if (file.renameTo(target)) target else null
    }

    fun duplicate(file: File): File? {
        if (!file.isFile) return null
        val base = file.nameWithoutExtension
        val ext = if (file.extension.isNotEmpty()) ".${file.extension}" else ""
        var counter = 1
        var target: File
        do {
            target = File(file.parentFile, "${base}_copy${if (counter > 1) counter else ""}$ext")
            counter++
        } while (target.exists())
        return runCatching {
            file.copyTo(target, overwrite = false)
            target
        }.getOrNull()
    }

    fun delete(file: File): Boolean {
        return if (file.isDirectory) file.deleteRecursively() else file.delete()
    }

    fun importDocument(uri: Uri, projectDir: File): File {
        val resolver = context.contentResolver
        val rawName = queryDisplayName(uri) ?: "imported_${System.currentTimeMillis() % 10000}.py"
        val safeName = sanitizeName(rawName).ifBlank { "imported.py" }
        val target = uniqueFile(projectDir, safeName)
        resolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Не вдалося відкрити файл")
        return target
    }

    fun exportDocument(uri: Uri, content: String) {
        context.contentResolver.openOutputStream(uri)?.use { output ->
            output.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Не вдалося зберегти файл")
    }

    fun exportProjectZip(uri: Uri, projectDir: File): Int {
        return context.contentResolver.openOutputStream(uri)?.use { output ->
            ZipUtils.zipDirectory(projectDir, output)
        } ?: throw IllegalStateException("Не вдалося створити ZIP-архів")
    }

    fun importProjectZip(uri: Uri, projectNameHint: String? = null): Pair<File, Int> {
        val rawName = projectNameHint
            ?: queryDisplayName(uri)?.removeSuffix(".zip")
            ?: "imported_project"
        val safe = sanitizeName(rawName).ifBlank { "imported_project" }
        var projectDir = File(projectsRoot, safe)
        var idx = 1
        while (projectDir.exists()) {
            projectDir = File(projectsRoot, "${safe}_$idx")
            idx++
        }
        val count = context.contentResolver.openInputStream(uri)?.use { input ->
            ZipUtils.unzipSafely(input, projectDir)
        } ?: throw IllegalStateException("Не вдалося прочитати ZIP-архів")
        return projectDir to count
    }

    fun collectProjectSymbolsSource(projectDir: File, excludePath: String? = null): String {
        val sb = StringBuilder()
        projectDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "py" && it.absolutePath != excludePath && it.length() < 64_000 }
            .take(15)
            .forEach { f ->
                runCatching { sb.appendLine(f.readText(Charsets.UTF_8)) }
            }
        return sb.toString()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = candidate.nameWithoutExtension
        val ext = if (candidate.extension.isNotEmpty()) ".${candidate.extension}" else ""
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$i$ext")
            i++
        }
        return candidate
    }

    private fun sanitizeName(raw: String): String {
        return raw.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace("..", "_")
    }

    private fun ensureStarterProject() {
        val existing = projectsRoot.listFiles()?.any { it.isDirectory } == true
        if (existing) return

        val starter = File(projectsRoot, "Welcome_PyPocket").apply { mkdirs() }

        File(starter, "main.py").writeText(
            """
            # Вітаємо у PyPocket IDE (Python 3.12 + Jetpack Compose)
            import math
            from algorithms import fibonacci, is_prime


            def greet_user():
                name = input("Як тебе звати? ")
                name = name.strip() or "Розробник"
                print(f"\nПривіт, {name}! Python працює прямо на твоєму Android.")


            def demo():
                nums = [fibonacci(i) for i in range(1, 11)]
                primes = [n for n in nums if is_prime(n)]
                print(f"Числа Фібоначчі: {nums}")
                print(f"Прості серед них: {primes}")
                print(f"Золотий перетин ≈ {nums[-1] / nums[-2]:.6f} (φ = {(1 + math.sqrt(5)) / 2:.6f})")


            if __name__ == "__main__":
                demo()
                greet_user()
            """.trimIndent() + "\n"
        )

        File(starter, "algorithms.py").writeText(
            """
            \"\"\"Корисні алгоритми для тестування імпортів між файлами.\"\"\"

            from functools import lru_cache


            @lru_cache(maxsize=None)
            def fibonacci(n: int) -> int:
                if n <= 1:
                    return n
                return fibonacci(n - 1) + fibonacci(n - 2)


            def is_prime(n: int) -> bool:
                if n < 2:
                    return False
                if n in (2, 3):
                    return True
                if n % 2 == 0 or n % 3 == 0:
                    return False
                i = 5
                while i * i <= n:
                    if n % i == 0 or n % (i + 2) == 0:
                        return False
                    i += 6
                return True


            def binary_search(sorted_items: list[int], target: int) -> int:
                lo, hi = 0, len(sorted_items) - 1
                while lo <= hi:
                    mid = (lo + hi) // 2
                    if sorted_items[mid] == target:
                        return mid
                    if sorted_items[mid] < target:
                        lo = mid + 1
                    else:
                        hi = mid - 1
                return -1
            """.trimIndent() + "\n"
        )

        File(starter, "todo_app.py").writeText(
            """
            \"\"\"Демонстрація роботи з JSON-файлами всередині проєкту.\"\"\"

            import json
            from pathlib import Path

            NOTES_FILE = Path("notes.json")


            def load_notes() -> list[dict]:
                if not NOTES_FILE.exists():
                    return []
                return json.loads(NOTES_FILE.read_text(encoding="utf-8"))


            def save_notes(notes: list[dict]) -> None:
                NOTES_FILE.write_text(
                    json.dumps(notes, ensure_ascii=False, indent=2),
                    encoding="utf-8",
                )


            if __name__ == "__main__":
                notes = load_notes()
                print(f"Знайдено нотаток: {len(notes)}")
                for item in notes:
                    status = "✓" if item.get("done") else "○"
                    print(f"  {status} {item['title']}")
            """.trimIndent() + "\n"
        )

        File(starter, "notes.json").writeText(
            """
            [
              {
                "title": "Спробувати запуск main.py",
                "done": true
              },
              {
                "title": "Відкрити вкладку REPL та виконати 2 ** 32",
                "done": false
              },
              {
                "title": "Встановити пакет tabulate або requests",
                "done": false
              }
            ]
            """.trimIndent() + "\n"
        )

        File(starter, "README.md").writeText(
            """
            # Welcome_PyPocket

            Стартовий проєкт для **PyPocket IDE** на Android.

            ## Можливості
            - Реальне виконання Python 3.12 (Chaquopy)
            - Інтерактивний `input()` і кнопка зупинки (`KeyboardInterrupt`)
            - Повноцінна консоль **REPL** з історією команд
            - Менеджер пакетів **PyPI** (чисті Python wheel-пакети)
            - Підсвітка синтаксису, автодоповнення, пошук/заміна, Undo/Redo
            - Файловий менеджер + імпорт/експорт файлів і ZIP-проєктів
            """.trimIndent() + "\n"
        )
    }
}
