package com.ultrafile.explorer.model

import java.io.File

enum class SortBy(val label: String) {
    NAME("Имя"),
    SIZE("Размер"),
    DATE("Дата"),
    TYPE("Тип")
}

enum class SortOrder(val label: String) {
    ASC("По возрастанию"),
    DESC("По убыванию")
}

enum class ViewMode {
    LIST,
    GRID
}

enum class FileCategory(val label: String) {
    IMAGES("Изображения"),
    VIDEOS("Видео"),
    AUDIO("Аудио"),
    DOCUMENTS("Документы"),
    ARCHIVES("Архивы"),
    APKS("APK"),
    RECENT("Недавние"),
    DOWNLOADS("Загрузки")
}

data class FileItem(
    val file: File,
    val name: String = file.name,
    val path: String = file.absolutePath,
    val isDirectory: Boolean = file.isDirectory,
    val size: Long = if (file.isDirectory) 0L else file.length(),
    val lastModified: Long = file.lastModified(),
    val extension: String = if (file.isDirectory) "" else file.extension.lowercase(),
    val isHidden: Boolean = file.isHidden || file.name.startsWith("."),
    val childCount: Int? = null,
    val canRead: Boolean = file.canRead(),
    val canWrite: Boolean = file.canWrite()
)

data class ClipboardState(
    val items: List<FileItem> = emptyList(),
    val isCut: Boolean = false
) {
    val isEmpty: Boolean get() = items.isEmpty()
}

data class OperationProgress(
    val isRunning: Boolean = false,
    val title: String = "",
    val currentFileName: String = "",
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val error: String? = null
) {
    val fraction: Float
        get() = if (totalCount > 0) (processedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
}

data class StorageVolumeInfo(
    val name: String,
    val path: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val isRemovable: Boolean = false
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float get() = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

data class CategoryStorageStat(
    val category: String,
    val bytes: Long,
    val fileCount: Int
)

data class StorageAnalysisResult(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val categoryStats: List<CategoryStorageStat>,
    val largestFiles: List<FileItem>,
    val emptyFolders: List<FileItem>
)

data class ZipEntryItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val compressedSize: Long,
    val lastModified: Long
)

data class FileHashes(
    val md5: String,
    val sha1: String,
    val sha256: String
)

enum class AppScreen {
    HOME,
    BROWSER,
    SEARCH,
    STORAGE_ANALYZER,
    TRASH
}
