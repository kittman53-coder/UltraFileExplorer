package com.ultrafile.explorer.data

import android.content.Context
import android.os.Environment
import android.os.StatFs
import com.ultrafile.explorer.model.CategoryStorageStat
import com.ultrafile.explorer.model.FileCategory
import com.ultrafile.explorer.model.FileHashes
import com.ultrafile.explorer.model.FileItem
import com.ultrafile.explorer.model.SortBy
import com.ultrafile.explorer.model.SortOrder
import com.ultrafile.explorer.model.StorageAnalysisResult
import com.ultrafile.explorer.model.StorageVolumeInfo
import com.ultrafile.explorer.util.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

class FileRepository(private val context: Context) {

    val internalRoot: File
        get() = Environment.getExternalStorageDirectory()

    val trashDir: File
        get() = File(internalRoot, ".UltraFileTrash").apply { if (!exists()) mkdirs() }

    suspend fun listDirectory(
        path: String,
        showHidden: Boolean,
        sortBy: SortBy,
        sortOrder: SortOrder,
        foldersFirst: Boolean
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val dir = File(path)
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        val raw = dir.listFiles() ?: return@withContext emptyList()

        val items = raw.asSequence()
            .filter { showHidden || (!it.isHidden && !it.name.startsWith(".")) }
            .map { file ->
                val count = if (file.isDirectory) file.list()?.size else null
                FileItem(file = file, childCount = count)
            }
            .toList()

        sortItems(items, sortBy, sortOrder, foldersFirst)
    }

    fun sortItems(
        items: List<FileItem>,
        sortBy: SortBy,
        sortOrder: SortOrder,
        foldersFirst: Boolean
    ): List<FileItem> {
        val baseComparator: Comparator<FileItem> = when (sortBy) {
            SortBy.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortBy.SIZE -> compareBy<FileItem> { it.size }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortBy.DATE -> compareBy<FileItem> { it.lastModified }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortBy.TYPE -> compareBy<FileItem> { it.extension }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        val ordered = if (sortOrder == SortOrder.DESC) baseComparator.reversed() else baseComparator
        return if (foldersFirst) {
            items.sortedWith(compareBy<FileItem> { !it.isDirectory }.then(ordered))
        } else {
            items.sortedWith(ordered)
        }
    }

    suspend fun searchFiles(
        rootPath: String,
        query: String,
        includeHidden: Boolean,
        extensionFilter: String = "",
        maxResults: Int = 300
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val root = File(rootPath)
        if (!root.exists()) return@withContext emptyList()

        val results = mutableListOf<FileItem>()
        val cleanQuery = query.trim().lowercase()
        val cleanExt = extensionFilter.trim().lowercase().removePrefix(".")
        val queue = ArrayDeque<File>()
        queue.add(root)

        while (queue.isNotEmpty() && results.size < maxResults) {
            coroutineContext.ensureActive()
            val current = queue.removeFirst()
            val children = current.listFiles() ?: continue
            for (child in children) {
                coroutineContext.ensureActive()
                if (!includeHidden && (child.isHidden || child.name.startsWith("."))) continue
                val matchesName = cleanQuery.isEmpty() || child.name.lowercase().contains(cleanQuery)
                val matchesExt = cleanExt.isEmpty() || (!child.isDirectory && child.extension.lowercase() == cleanExt)

                if (matchesName && matchesExt) {
                    results.add(FileItem(file = child))
                    if (results.size >= maxResults) break
                }
                if (child.isDirectory && child.name != "Android") {
                    queue.add(child)
                }
            }
        }
        results.sortedWith(compareBy<FileItem> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    suspend fun getCategoryFiles(category: FileCategory): List<FileItem> = withContext(Dispatchers.IO) {
        if (category == FileCategory.DOWNLOADS) {
            val dl = File(internalRoot, Environment.DIRECTORY_DOWNLOADS)
            return@withContext listDirectory(dl.absolutePath, false, SortBy.DATE, SortOrder.DESC, true)
        }

        val results = mutableListOf<FileItem>()
        val queue = ArrayDeque<File>()
        queue.add(internalRoot)
        val now = System.currentTimeMillis()
        val sevenDaysMs = 7L * 24 * 60 * 60 * 1000

        while (queue.isNotEmpty() && results.size < 500) {
            coroutineContext.ensureActive()
            val dir = queue.removeFirst()
            val children = dir.listFiles() ?: continue
            for (child in children) {
                coroutineContext.ensureActive()
                if (child.isHidden || child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (child.name != "Android") queue.add(child)
                } else {
                    val ext = child.extension.lowercase()
                    val match = when (category) {
                        FileCategory.IMAGES -> ext in FileUtils.imageExtensions
                        FileCategory.VIDEOS -> ext in FileUtils.videoExtensions
                        FileCategory.AUDIO -> ext in FileUtils.audioExtensions
                        FileCategory.DOCUMENTS -> ext in FileUtils.documentExtensions
                        FileCategory.ARCHIVES -> ext in FileUtils.archiveExtensions
                        FileCategory.APKS -> ext == "apk"
                        FileCategory.RECENT -> (now - child.lastModified()) <= sevenDaysMs
                        FileCategory.DOWNLOADS -> true
                    }
                    if (match) {
                        results.add(FileItem(file = child))
                    }
                }
            }
        }
        results.sortedByDescending { it.lastModified }
    }

    fun getStorageVolumes(): List<StorageVolumeInfo> {
        val volumes = mutableListOf<StorageVolumeInfo>()
        val primary = internalRoot
        runCatching {
            val stat = StatFs(primary.absolutePath)
            volumes.add(
                StorageVolumeInfo(
                    name = "Внутренняя память",
                    path = primary.absolutePath,
                    totalBytes = stat.totalBytes,
                    freeBytes = stat.availableBytes,
                    isRemovable = false
                )
            )
        }

        // Detect external SD / USB OTG volumes via app external dirs
        val extDirs = context.getExternalFilesDirs(null)
        for (dir in extDirs) {
            if (dir == null) continue
            val rootPath = dir.absolutePath.substringBefore("/Android/data")
            if (rootPath != primary.absolutePath && File(rootPath).exists()) {
                runCatching {
                    val stat = StatFs(rootPath)
                    volumes.add(
                        StorageVolumeInfo(
                            name = "Внешний накопитель (${File(rootPath).name})",
                            path = rootPath,
                            totalBytes = stat.totalBytes,
                            freeBytes = stat.availableBytes,
                            isRemovable = true
                        )
                    )
                }
            }
        }
        return volumes
    }

    suspend fun analyzeStorage(rootPath: String = internalRoot.absolutePath): StorageAnalysisResult =
        withContext(Dispatchers.IO) {
            val stat = StatFs(rootPath)
            val totalBytes = stat.totalBytes
            val freeBytes = stat.availableBytes
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

            var imagesBytes = 0L; var imagesCount = 0
            var videosBytes = 0L; var videosCount = 0
            var audioBytes = 0L; var audioCount = 0
            var docsBytes = 0L; var docsCount = 0
            var archivesBytes = 0L; var archivesCount = 0
            var apksBytes = 0L; var apksCount = 0
            var otherBytes = 0L; var otherCount = 0

            val largestFiles = mutableListOf<FileItem>()
            val emptyFolders = mutableListOf<FileItem>()

            val queue = ArrayDeque<File>()
            queue.add(File(rootPath))

            while (queue.isNotEmpty()) {
                coroutineContext.ensureActive()
                val dir = queue.removeFirst()
                val children = dir.listFiles() ?: continue
                if (children.isEmpty() && dir.absolutePath != rootPath && !dir.name.startsWith(".")) {
                    emptyFolders.add(FileItem(file = dir))
                    continue
                }
                for (child in children) {
                    coroutineContext.ensureActive()
                    if (child.name == ".UltraFileTrash") continue
                    if (child.isDirectory) {
                        queue.add(child)
                    } else {
                        val size = child.length()
                        val ext = child.extension.lowercase()
                        when {
                            ext in FileUtils.imageExtensions -> { imagesBytes += size; imagesCount++ }
                            ext in FileUtils.videoExtensions -> { videosBytes += size; videosCount++ }
                            ext in FileUtils.audioExtensions -> { audioBytes += size; audioCount++ }
                            ext in FileUtils.documentExtensions -> { docsBytes += size; docsCount++ }
                            ext in FileUtils.archiveExtensions -> { archivesBytes += size; archivesCount++ }
                            ext == "apk" -> { apksBytes += size; apksCount++ }
                            else -> { otherBytes += size; otherCount++ }
                        }
                        if (size > 1024 * 1024) { // track > 1MB for top largest
                            largestFiles.add(FileItem(file = child))
                        }
                    }
                }
            }

            val stats = listOf(
                CategoryStorageStat("Изображения", imagesBytes, imagesCount),
                CategoryStorageStat("Видео", videosBytes, videosCount),
                CategoryStorageStat("Аудио", audioBytes, audioCount),
                CategoryStorageStat("Документы", docsBytes, docsCount),
                CategoryStorageStat("Архивы", archivesBytes, archivesCount),
                CategoryStorageStat("APK", apksBytes, apksCount),
                CategoryStorageStat("Другое", otherBytes, otherCount)
            ).filter { it.bytes > 0L }.sortedByDescending { it.bytes }

            StorageAnalysisResult(
                totalBytes = totalBytes,
                freeBytes = freeBytes,
                usedBytes = usedBytes,
                categoryStats = stats,
                largestFiles = largestFiles.sortedByDescending { it.size }.take(50),
                emptyFolders = emptyFolders.take(100)
            )
        }

    suspend fun copyOrMoveFiles(
        sources: List<File>,
        destDir: File,
        isMove: Boolean,
        onProgress: (currentName: String, processed: Int, total: Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        if (!destDir.exists()) destDir.mkdirs()
        val total = sources.size.coerceAtLeast(1)
        sources.forEachIndexed { index, src ->
            coroutineContext.ensureActive()
            onProgress(src.name, index, total)
            if (src.parentFile?.absolutePath == destDir.absolutePath && isMove) {
                return@forEachIndexed
            }
            val target = resolveUniqueTarget(destDir, src.name)
            if (isMove) {
                val renamed = src.renameTo(target)
                if (!renamed) {
                    copyRecursively(src, target)
                    src.deleteRecursively()
                }
            } else {
                copyRecursively(src, target)
            }
            onProgress(src.name, index + 1, total)
        }
    }

    private fun resolveUniqueTarget(destDir: File, fileName: String): File {
        var candidate = File(destDir, fileName)
        if (!candidate.exists()) return candidate

        val dotIndex = fileName.lastIndexOf('.')
        val base = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        val ext = if (dotIndex > 0) fileName.substring(dotIndex) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(destDir, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    private fun copyRecursively(src: File, dest: File) {
        if (src.isDirectory) {
            if (!dest.exists()) dest.mkdirs()
            src.listFiles()?.forEach { child ->
                copyRecursively(child, File(dest, child.name))
            }
        } else {
            src.inputStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
        }
    }

    suspend fun deleteFiles(
        files: List<File>,
        moveToTrash: Boolean,
        onProgress: (currentName: String, processed: Int, total: Int) -> Unit
    ) = withContext(Dispatchers.IO) {
        val total = files.size.coerceAtLeast(1)
        files.forEachIndexed { index, file ->
            coroutineContext.ensureActive()
            onProgress(file.name, index, total)
            if (moveToTrash && !file.absolutePath.startsWith(trashDir.absolutePath)) {
                val target = resolveUniqueTarget(trashDir, file.name)
                if (!file.renameTo(target)) {
                    copyRecursively(file, target)
                    file.deleteRecursively()
                }
            } else {
                file.deleteRecursively()
            }
            onProgress(file.name, index + 1, total)
        }
    }

    suspend fun listTrash(): List<FileItem> = withContext(Dispatchers.IO) {
        val files = trashDir.listFiles() ?: return@withContext emptyList()
        files.map { FileItem(file = it) }.sortedByDescending { it.lastModified }
    }

    suspend fun restoreFromTrash(files: List<File>): Int = withContext(Dispatchers.IO) {
        val restoreDir = File(internalRoot, Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
        var count = 0
        for (file in files) {
            val target = resolveUniqueTarget(restoreDir, file.name)
            if (file.renameTo(target)) count++
        }
        count
    }

    suspend fun emptyTrash(): Boolean = withContext(Dispatchers.IO) {
        trashDir.listFiles()?.all { it.deleteRecursively() } ?: true
    }

    suspend fun renameFile(file: File, newName: String): Boolean = withContext(Dispatchers.IO) {
        val parent = file.parentFile ?: return@withContext false
        val target = File(parent, newName.trim())
        if (target.exists()) return@withContext false
        file.renameTo(target)
    }

    suspend fun createFolder(parentDir: File, name: String): Boolean = withContext(Dispatchers.IO) {
        val target = File(parentDir, name.trim())
        if (target.exists()) return@withContext false
        target.mkdirs()
    }

    suspend fun createFile(parentDir: File, name: String): Boolean = withContext(Dispatchers.IO) {
        val target = File(parentDir, name.trim())
        if (target.exists()) return@withContext false
        target.createNewFile()
    }

    suspend fun computeHashes(file: File): FileHashes = withContext(Dispatchers.IO) {
        val md5 = MessageDigest.getInstance("MD5")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32 * 1024)

        FileInputStream(file).use { fis ->
            var read: Int
            while (fis.read(buffer).also { read = it } != -1) {
                coroutineContext.ensureActive()
                md5.update(buffer, 0, read)
                sha1.update(buffer, 0, read)
                sha256.update(buffer, 0, read)
            }
        }

        fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
        FileHashes(
            md5 = md5.digest().toHex(),
            sha1 = sha1.digest().toHex(),
            sha256 = sha256.digest().toHex()
        )
    }

    suspend fun readTextFile(file: File, maxBytes: Int = 512 * 1024): Pair<String, Boolean> =
        withContext(Dispatchers.IO) {
            val length = file.length()
            val truncated = length > maxBytes
            val bytesToRead = length.coerceAtMost(maxBytes.toLong()).toInt()
            val buffer = ByteArray(bytesToRead)
            FileInputStream(file).use { fis ->
                var offset = 0
                while (offset < bytesToRead) {
                    val read = fis.read(buffer, offset, bytesToRead - offset)
                    if (read == -1) break
                    offset += read
                }
            }
            String(buffer, Charsets.UTF_8) to truncated
        }

    suspend fun writeTextFile(file: File, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            file.writeText(content, Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }
}
