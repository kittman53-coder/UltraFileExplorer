package com.ultrafile.explorer.data

import com.ultrafile.explorer.model.ZipEntryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext

object ArchiveManager {

    suspend fun listZipEntries(zipFile: File): List<ZipEntryItem> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<ZipEntryItem>()
        ZipFile(zipFile).use { zip ->
            val enumEntries = zip.entries()
            while (enumEntries.hasMoreElements()) {
                coroutineContext.ensureActive()
                val entry = enumEntries.nextElement()
                val cleanPath = entry.name.trimEnd('/')
                val name = cleanPath.substringAfterLast('/')
                entries.add(
                    ZipEntryItem(
                        name = name.ifEmpty { entry.name },
                        path = entry.name,
                        isDirectory = entry.isDirectory,
                        size = entry.size.coerceAtLeast(0L),
                        compressedSize = entry.compressedSize.coerceAtLeast(0L),
                        lastModified = entry.time.coerceAtLeast(0L)
                    )
                )
            }
        }
        entries.sortedWith(compareBy<ZipEntryItem> { !it.isDirectory }.thenBy { it.path.lowercase() })
    }

    suspend fun compressToZip(
        sources: List<File>,
        destZipFile: File,
        onProgress: (currentName: String, processed: Int, total: Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        val allFiles = mutableListOf<Pair<File, String>>()
        for (src in sources) {
            collectFilesForZip(src, src.parentFile ?: src, allFiles)
        }
        val total = allFiles.size.coerceAtLeast(1)
        var processed = 0

        ZipOutputStream(BufferedOutputStream(FileOutputStream(destZipFile))).use { zos ->
            val buffer = ByteArray(16 * 1024)
            for ((file, entryName) in allFiles) {
                coroutineContext.ensureActive()
                onProgress(file.name, processed, total)
                if (file.isDirectory) {
                    val dirEntry = if (entryName.endsWith("/")) entryName else "$entryName/"
                    zos.putNextEntry(ZipEntry(dirEntry))
                    zos.closeEntry()
                } else {
                    zos.putNextEntry(ZipEntry(entryName))
                    BufferedInputStream(FileInputStream(file)).use { bis ->
                        var count: Int
                        while (bis.read(buffer).also { count = it } != -1) {
                            coroutineContext.ensureActive()
                            zos.write(buffer, 0, count)
                        }
                    }
                    zos.closeEntry()
                }
                processed++
                onProgress(file.name, processed, total)
            }
        }
    }

    private fun collectFilesForZip(
        file: File,
        baseDir: File,
        out: MutableList<Pair<File, String>>
    ) {
        val relativePath = file.absolutePath
            .removePrefix(baseDir.absolutePath)
            .trimStart(File.separatorChar)
            .replace(File.separatorChar, '/')

        if (file.isDirectory) {
            val children = file.listFiles()
            if (children.isNullOrEmpty()) {
                out.add(file to "$relativePath/")
            } else {
                for (child in children) {
                    collectFilesForZip(child, baseDir, out)
                }
            }
        } else {
            out.add(file to relativePath)
        }
    }

    suspend fun extractZip(
        zipFile: File,
        destDir: File,
        onProgress: (currentName: String, processed: Int, total: Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!destDir.exists()) destDir.mkdirs()
        val destCanonical = destDir.canonicalPath

        val totalEntries = ZipFile(zipFile).use { it.size() }.coerceAtLeast(1)
        var processed = 0

        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            val buffer = ByteArray(16 * 1024)
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                coroutineContext.ensureActive()
                val outFile = File(destDir, entry.name)
                // Prevent Zip Slip vulnerability
                if (!outFile.canonicalPath.startsWith(destCanonical + File.separator) &&
                    outFile.canonicalPath != destCanonical
                ) {
                    throw SecurityException("Небезопасный путь в архиве: ${entry.name}")
                }

                onProgress(outFile.name, processed, totalEntries)

                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(outFile)).use { bos ->
                        var count: Int
                        while (zis.read(buffer).also { count = it } != -1) {
                            coroutineContext.ensureActive()
                            bos.write(buffer, 0, count)
                        }
                    }
                }
                zis.closeEntry()
                processed++
                onProgress(outFile.name, processed, totalEntries)
                entry = zis.nextEntry
            }
        }
    }
}
