package com.pypocket.ide.python

interface PythonOutputCallback {
    fun onOutput(text: String, isError: Boolean)
}

interface PythonInputCallback {
    fun onInputRequested(prompt: String)
}

interface PackageLogCallback {
    fun onLog(message: String)
}

data class ExecutionResult(
    val ok: Boolean,
    val elapsedMs: Long,
    val error: String? = null
)

data class ReplResult(
    val needMore: Boolean,
    val elapsedMs: Long
)

data class PythonPackageInfo(
    val name: String,
    val version: String,
    val summary: String,
    val isUserInstalled: Boolean = false,
    val isPurePython: Boolean = true
)

data class PackageOpResult(
    val ok: Boolean,
    val message: String
)

data class RuntimeInfo(
    val pythonVersion: String,
    val implementation: String,
    val platform: String,
    val machine: String,
    val sitePackages: String,
    val executable: String
)
