package com.pypocket.ide.python

import android.content.Context
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Thread-safe facade around Chaquopy CPython 3.12 runtime and PyPI wheel manager.
 */
class PythonEngine(private val context: Context) {

    val sitePackagesDir: File = File(context.filesDir, "user_site_packages").apply { mkdirs() }
    val defaultHomeDir: File = File(context.filesDir, "projects").apply { mkdirs() }

    private fun ensureStarted(): Python {
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(context))
        }
        return Python.getInstance()
    }

    private fun runtimeModule(): PyObject {
        val py = ensureStarted()
        val module = py.getModule("ide_runtime")
        module.callAttr("setup_environment", sitePackagesDir.absolutePath, defaultHomeDir.absolutePath)
        return module
    }

    private fun pkgModule(): PyObject {
        val py = ensureStarted()
        return py.getModule("pkg_manager")
    }

    suspend fun runScript(
        scriptPath: String,
        code: String,
        projectDir: File,
        onOutput: (String, Boolean) -> Unit,
        onInputRequested: (String) -> Unit
    ): ExecutionResult = withContext(Dispatchers.IO) {
        val outCb = object : PythonOutputCallback {
            override fun onOutput(text: String, isError: Boolean) = onOutput(text, isError)
        }
        val inCb = object : PythonInputCallback {
            override fun onInputRequested(prompt: String) = onInputRequested(prompt)
        }
        try {
            val raw = runtimeModule().callAttr(
                "run_script",
                scriptPath,
                code,
                projectDir.absolutePath,
                sitePackagesDir.absolutePath,
                outCb,
                inCb
            ).toString()
            val json = JSONObject(raw)
            ExecutionResult(
                ok = json.optBoolean("ok", false),
                elapsedMs = json.optLong("elapsedMs", 0L),
                error = if (json.isNull("error")) null else json.optString("error")
            )
        } catch (e: Exception) {
            onOutput("Помилка запуску Python: ${e.message ?: e::class.simpleName}\n", true)
            ExecutionResult(ok = false, elapsedMs = 0L, error = e.message)
        }
    }

    fun provideInput(line: String) {
        runCatching {
            if (Python.isStarted()) {
                Python.getInstance().getModule("ide_runtime").callAttr("provide_stdin", line)
            }
        }
    }

    fun interruptExecution(): Boolean {
        return runCatching {
            if (Python.isStarted()) {
                Python.getInstance().getModule("ide_runtime")
                    .callAttr("interrupt_execution")
                    .toBoolean()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    suspend fun replPush(
        line: String,
        projectDir: File,
        onOutput: (String, Boolean) -> Unit
    ): ReplResult = withContext(Dispatchers.IO) {
        val outCb = object : PythonOutputCallback {
            override fun onOutput(text: String, isError: Boolean) = onOutput(text, isError)
        }
        try {
            val raw = runtimeModule().callAttr(
                "repl_push",
                line,
                projectDir.absolutePath,
                sitePackagesDir.absolutePath,
                outCb
            ).toString()
            val json = JSONObject(raw)
            ReplResult(
                needMore = json.optBoolean("more", false),
                elapsedMs = json.optLong("elapsedMs", 0L)
            )
        } catch (e: Exception) {
            onOutput("REPL помилка: ${e.message}\n", true)
            ReplResult(needMore = false, elapsedMs = 0L)
        }
    }

    suspend fun replReset() = withContext(Dispatchers.IO) {
        runCatching { runtimeModule().callAttr("repl_reset") }
    }

    suspend fun getMemberCompletions(expr: String, partial: String): List<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = runtimeModule().callAttr("get_member_completions", expr, partial).toString()
                val arr = JSONArray(raw)
                List(arr.length()) { arr.getString(it) }
            }.getOrDefault(emptyList())
        }

    suspend fun getRuntimeInfo(): RuntimeInfo = withContext(Dispatchers.IO) {
        runCatching {
            val raw = runtimeModule().callAttr("get_runtime_info", sitePackagesDir.absolutePath).toString()
            val json = JSONObject(raw)
            RuntimeInfo(
                pythonVersion = json.optString("pythonVersion", "3.12"),
                implementation = json.optString("implementation", "CPython"),
                platform = json.optString("platform", "android"),
                machine = json.optString("machine", "arm64"),
                sitePackages = json.optString("sitePackages", sitePackagesDir.absolutePath),
                executable = json.optString("executable", "embedded")
            )
        }.getOrDefault(
            RuntimeInfo(
                pythonVersion = "3.12",
                implementation = "CPython",
                platform = "android",
                machine = "unknown",
                sitePackages = sitePackagesDir.absolutePath,
                executable = "embedded-chaquopy"
            )
        )
    }

    suspend fun listPackages(): List<PythonPackageInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = pkgModule().callAttr("list_packages", sitePackagesDir.absolutePath).toString()
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                PythonPackageInfo(
                    name = obj.optString("name"),
                    version = obj.optString("version"),
                    summary = obj.optString("summary"),
                    isUserInstalled = obj.optBoolean("isUserInstalled", false),
                    isPurePython = obj.optBoolean("isPurePython", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchPyPi(query: String): List<PythonPackageInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = pkgModule().callAttr("search_pypi", query).toString()
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                PythonPackageInfo(
                    name = obj.optString("name"),
                    version = obj.optString("version"),
                    summary = obj.optString("summary"),
                    isUserInstalled = false,
                    isPurePython = obj.optBoolean("isPurePython", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun installPackage(
        spec: String,
        onLog: (String) -> Unit
    ): PackageOpResult = withContext(Dispatchers.IO) {
        val cb = object : PackageLogCallback {
            override fun onLog(message: String) = onLog(message)
        }
        runCatching {
            val raw = pkgModule().callAttr("install_package", spec, sitePackagesDir.absolutePath, cb).toString()
            val json = JSONObject(raw)
            PackageOpResult(
                ok = json.optBoolean("ok", false),
                message = json.optString("message", "")
            )
        }.getOrElse {
            PackageOpResult(ok = false, message = "Помилка: ${it.message ?: "невідома помилка"}")
        }
    }

    suspend fun uninstallPackage(name: String): PackageOpResult = withContext(Dispatchers.IO) {
        runCatching {
            val raw = pkgModule().callAttr("uninstall_package", name, sitePackagesDir.absolutePath).toString()
            val json = JSONObject(raw)
            PackageOpResult(
                ok = json.optBoolean("ok", false),
                message = json.optString("message", "")
            )
        }.getOrElse {
            PackageOpResult(ok = false, message = "Помилка: ${it.message}")
        }
    }
}
