package com.ultrafile.explorer.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import com.ultrafile.explorer.model.FileItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FileUtils {

    private val dateFormatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "dng", "svg")
    val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp", "m4v")
    val audioExtensions = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus")
    val documentExtensions = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf", "epub")
    val codeTextExtensions = setOf(
        "txt", "md", "json", "xml", "html", "htm", "css", "js", "ts", "kt", "kts",
        "java", "py", "c", "cpp", "h", "hpp", "sh", "bash", "yaml", "yml", "toml",
        "ini", "cfg", "conf", "log", "properties", "gradle", "sql", "csv"
    )
    val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 Б"
        val units = arrayOf("Б", "КБ", "МБ", "ГБ", "ТБ")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) {
            "$bytes Б"
        } else {
            String.format(Locale.getDefault(), "%.2f %s", value, units[digitGroups])
        }
    }

    fun formatDate(timestamp: Long): String {
        if (timestamp <= 0L) return "—"
        return dateFormatter.format(Date(timestamp))
    }

    fun getMimeType(file: File): String {
        val ext = file.extension.lowercase()
        if (ext.isEmpty()) return "*/*"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
            "apk" -> "application/vnd.android.package-archive"
            "md", "log", "kt", "kts", "py", "json", "yaml", "yml" -> "text/plain"
            else -> "*/*"
        }
    }

    fun isImage(ext: String): Boolean = ext.lowercase() in imageExtensions
    fun isVideo(ext: String): Boolean = ext.lowercase() in videoExtensions
    fun isAudio(ext: String): Boolean = ext.lowercase() in audioExtensions
    fun isTextOrCode(ext: String): Boolean = ext.lowercase() in codeTextExtensions
    fun isArchive(ext: String): Boolean = ext.lowercase() in archiveExtensions
    fun isApk(ext: String): Boolean = ext.lowercase() == "apk"

    fun getPermissionsString(file: File): String {
        val r = if (file.canRead()) "r" else "-"
        val w = if (file.canWrite()) "w" else "-"
        val x = if (file.canExecute()) "x" else "-"
        return "$r$w$x"
    }

    fun hasAllFilesPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun openAllFilesPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun getFileUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun openFileExternal(context: Context, file: File) {
        try {
            val uri = getFileUri(context, file)
            val mime = getMimeType(file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Открыть с помощью"))
        } catch (e: Exception) {
            Toast.makeText(context, "Не найдено приложение для открытия файла", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareFiles(context: Context, items: List<FileItem>) {
        val files = items.filter { !it.isDirectory }.map { it.file }
        if (files.isEmpty()) {
            Toast.makeText(context, "Выберите файлы (не папки) для отправки", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = if (files.size == 1) {
                val uri = getFileUri(context, files.first())
                Intent(Intent.ACTION_SEND).apply {
                    type = getMimeType(files.first())
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                val uris = ArrayList(files.map { getFileUri(context, it) })
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(Intent.createChooser(intent, "Поделиться").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            Toast.makeText(context, "Ошибка отправки: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
