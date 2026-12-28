package com.pypocket.ide.data

import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Safe ZIP export/import utilities with Zip Slip path traversal protection.
 */
object ZipUtils {

    fun zipDirectory(sourceDir: File, outputStream: OutputStream): Int {
        val rootPath = sourceDir.canonicalFile.toPath()
        var fileCount = 0
        ZipOutputStream(outputStream.buffered()).use { zos ->
            sourceDir.walkTopDown()
                .filter { it.isFile }
                .forEach { file ->
                    val relPath = rootPath.relativize(file.canonicalFile.toPath())
                        .toString()
                        .replace(File.separatorChar, '/')
                    zos.putNextEntry(ZipEntry(relPath))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                    fileCount++
                }
        }
        return fileCount
    }

    fun unzipSafely(inputStream: InputStream, targetDir: File): Int {
        targetDir.mkdirs()
        val canonicalTarget = targetDir.canonicalFile.toPath()
        var extractedCount = 0
        ZipInputStream(inputStream.buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val normalizedName = entry.name.replace('\\', '/').trimStart('/')
                if (normalizedName.isEmpty()) {
                    zis.closeEntry()
                    continue
                }
                val destFile = File(targetDir, normalizedName).canonicalFile
                if (!destFile.toPath().startsWith(canonicalTarget)) {
                    throw SecurityException("Небезпечний шлях в архіві: ${entry.name}")
                }
                if (entry.isDirectory) {
                    destFile.mkdirs()
                } else {
                    destFile.parentFile?.mkdirs()
                    destFile.outputStream().use { out ->
                        zis.copyTo(out)
                    }
                    extractedCount++
                }
                zis.closeEntry()
            }
        }
        return extractedCount
    }
}
