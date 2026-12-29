package com.pypocket.ide.python

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pypocket.ide.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class PythonVersionSpec(
    val version: String,
    val flavor: String,
    val patchHint: String,
    val badge: String,
    val description: String,
    val supports32Bit: Boolean = false,
    val recommendedFor16Kb: Boolean = false
)

sealed interface VersionInstallOutcome {
    data object InstallerLaunched : VersionInstallOutcome
    data object NeedsInstallPermission : VersionInstallOutcome
    data class NotFoundInReleases(val message: String, val actionsUrl: String) : VersionInstallOutcome
    data class Error(val message: String) : VersionInstallOutcome
}

object PythonVersionCatalog {
    val ALL: List<PythonVersionSpec> = listOf(
        PythonVersionSpec(
            version = "3.10",
            flavor = "py310",
            patchHint = "3.10.22",
            badge = "LTS",
            description = "Класична сумісність зі старими бібліотеками та проєктами.",
            supports32Bit = true
        ),
        PythonVersionSpec(
            version = "3.11",
            flavor = "py311",
            patchHint = "3.11.17",
            badge = "Стабільна",
            description = "Швидкий рантайм із широкою підтримкою сторонніх пакетів.",
            supports32Bit = true
        ),
        PythonVersionSpec(
            version = "3.12",
            flavor = "py312",
            patchHint = "3.12.15",
            badge = "За замовч.",
            description = "Рекомендована версія за замовчуванням (64-bit, покращені помилки та f-strings)."
        ),
        PythonVersionSpec(
            version = "3.13",
            flavor = "py313",
            patchHint = "3.13.16",
            badge = "16 KB",
            description = "Найкраща сумісність із новими Android 15/16 (сторінки пам’яті 16 KB).",
            recommendedFor16Kb = true
        ),
        PythonVersionSpec(
            version = "3.14",
            flavor = "py314",
            patchHint = "3.14.8",
            badge = "Нова",
            description = "Нові можливості Python 3.14 (менше готових нативних Android-пакетів).",
            recommendedFor16Kb = true
        ),
        PythonVersionSpec(
            version = "3.15",
            flavor = "py315",
            patchHint = "3.15.0",
            badge = "Beta",
            description = "Найновіша експериментальна гілка CPython у Chaquopy 17.2.",
            recommendedFor16Kb = true
        )
    )

    fun isInstalled(spec: PythonVersionSpec, installedVersion: String = BuildConfig.PYTHON_FLAVOR_VERSION): Boolean {
        return installedVersion.startsWith(spec.version)
    }

    fun expectedApkAssetName(version: String): String = "PyPocketIDE-py$version.apk"
}

/**
 * Manages downloading and installing matching Chaquopy Python flavor APKs in-place
 * (preserving user projects and settings because all flavors share com.pypocket.ide).
 */
class PythonVersionManager(private val context: Context) {

    private val updatesDir: File
        get() = File(context.cacheDir, "python_updates").apply { mkdirs() }

    val currentFlavorVersion: String
        get() = BuildConfig.PYTHON_FLAVOR_VERSION

    fun releasesUrl(repo: String): String = "https://github.com/${repo.trim()}/releases"
    fun actionsUrl(repo: String): String = "https://github.com/${repo.trim()}/actions"

    suspend fun findReleaseApkUrl(repo: String, version: String): String? = withContext(Dispatchers.IO) {
        val cleanRepo = repo.trim().trim('/')
        if (cleanRepo.isEmpty() || !cleanRepo.contains('/')) return@withContext null
        val apiUrl = "https://api.github.com/repos/$cleanRepo/releases?per_page=10"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "PyPocketIDE/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val releases = JSONArray(body)
            val targetSuffix = "py$version.apk"
            val altToken = "py${version.replace(".", "")}"
            for (i in 0 until releases.length()) {
                val assets = releases.getJSONObject(i).optJSONArray("assets") ?: continue
                for (j in 0 until assets.length()) {
                    val asset = assets.getJSONObject(j)
                    val name = asset.optString("name", "").lowercase()
                    if (name.endsWith(".apk") && (name.contains(targetSuffix) || name.contains(altToken))) {
                        return@withContext asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadAndInstallFromRepo(
        repo: String,
        version: String,
        onProgress: (Float, String) -> Unit
    ): VersionInstallOutcome {
        onProgress(0f, "Пошук збірки Python $version у Releases...")
        val assetUrl = findReleaseApkUrl(repo, version)
            ?: return VersionInstallOutcome.NotFoundInReleases(
                message = "APK для Python $version ще не знайдено у GitHub Releases ($repo). Запустіть workflow Build Android APK або вкажіть пряме посилання / локальний файл APK.",
                actionsUrl = actionsUrl(repo)
            )
        return downloadAndInstallFromUrl(assetUrl, version, onProgress)
    }

    suspend fun downloadAndInstallFromUrl(
        url: String,
        version: String,
        onProgress: (Float, String) -> Unit
    ): VersionInstallOutcome {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return VersionInstallOutcome.Error("Введіть коректне HTTP/HTTPS посилання на APK.")
        }
        val destFile = File(updatesDir, PythonVersionCatalog.expectedApkAssetName(version))
        val downloadOk = withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                onProgress(0f, "Підключення до сервера...")
                var currentUrl = cleanUrl
                var redirects = 0
                while (redirects < 5) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 45_000
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", "PyPocketIDE/${BuildConfig.VERSION_NAME}")
                    }
                    val code = conn.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        val next = conn.getHeaderField("Location") ?: return@withContext "Помилка редиректу"
                        conn.disconnect()
                        currentUrl = next
                        redirects++
                    } else if (code !in 200..299) {
                        return@withContext "HTTP помилка $code під час завантаження APK."
                    } else {
                        break
                    }
                }
                val finalConn = conn ?: return@withContext "Не вдалося встановити з’єднання."
                val totalBytes = finalConn.contentLengthLong
                var downloaded = 0L
                destFile.parentFile?.mkdirs()
                finalConn.inputStream.use { input ->
                    destFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val mbDone = downloaded / (1024f * 1024f)
                            val label = if (totalBytes > 0) {
                                val mbTotal = totalBytes / (1024f * 1024f)
                                "%.1f / %.1f МБ".format(mbDone, mbTotal)
                            } else {
                                "%.1f МБ".format(mbDone)
                            }
                            val frac = if (totalBytes > 0) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0.5f
                            onProgress(frac, "Завантаження Python $version: $label")
                        }
                    }
                }
                if (!isValidApkFile(destFile)) {
                    destFile.delete()
                    return@withContext "Завантажений файл не є коректним APK (перевірте посилання або доступ до приватного репозиторію)."
                }
                null
            } catch (e: Exception) {
                destFile.delete()
                "Помилка завантаження: ${e.message ?: "невідома помилка"}"
            } finally {
                conn?.disconnect()
            }
        }

        if (downloadOk != null) {
            return VersionInstallOutcome.Error(downloadOk)
        }
        return launchPackageInstaller(destFile)
    }

    suspend fun installFromLocalUri(uri: Uri, versionHint: String = "custom"): VersionInstallOutcome {
        val destFile = File(updatesDir, "PyPocketIDE-local-$versionHint.apk")
        val error = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext "Не вдалося прочитати обраний APK-файл."
                if (!isValidApkFile(destFile)) {
                    destFile.delete()
                    return@withContext "Обраний файл не є коректним APK."
                }
                null
            } catch (e: Exception) {
                destFile.delete()
                "Помилка читання APK: ${e.message}"
            }
        }
        if (error != null) return VersionInstallOutcome.Error(error)
        return launchPackageInstaller(destFile)
    }

    fun launchPackageInstaller(apkFile: File): VersionInstallOutcome {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
            }
            return VersionInstallOutcome.NeedsInstallPermission
        }
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            VersionInstallOutcome.InstallerLaunched
        }.getOrElse {
            VersionInstallOutcome.Error("Не вдалося запустити інсталятор Android: ${it.message}")
        }
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 512_000L) return false
        return runCatching {
            val magic = ByteArray(4)
            file.inputStream().use { it.read(magic) }
            // ZIP/APK magic bytes: PK\x03\x04
            magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte() &&
                magic[2] == 0x03.toByte() && magic[3] == 0x04.toByte()
        }.getOrDefault(false)
    }
}
