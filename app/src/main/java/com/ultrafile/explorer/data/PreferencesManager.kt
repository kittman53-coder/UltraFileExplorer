package com.ultrafile.explorer.data

import android.content.Context
import android.os.Environment
import com.ultrafile.explorer.model.SortBy
import com.ultrafile.explorer.model.SortOrder
import com.ultrafile.explorer.model.ViewMode
import java.io.File

class PreferencesManager(context: Context) {

    private val prefs = context.getSharedPreferences("ultrafile_prefs", Context.MODE_PRIVATE)

    var showHidden: Boolean
        get() = prefs.getBoolean("show_hidden", false)
        set(value) = prefs.edit().putBoolean("show_hidden", value).apply()

    var foldersFirst: Boolean
        get() = prefs.getBoolean("folders_first", true)
        set(value) = prefs.edit().putBoolean("folders_first", value).apply()

    var useTrash: Boolean
        get() = prefs.getBoolean("use_trash", true)
        set(value) = prefs.edit().putBoolean("use_trash", value).apply()

    var dualPane: Boolean
        get() = prefs.getBoolean("dual_pane", false)
        set(value) = prefs.edit().putBoolean("dual_pane", value).apply()

    var viewMode: ViewMode
        get() = runCatching {
            ViewMode.valueOf(prefs.getString("view_mode", ViewMode.LIST.name) ?: ViewMode.LIST.name)
        }.getOrDefault(ViewMode.LIST)
        set(value) = prefs.edit().putString("view_mode", value.name).apply()

    var sortBy: SortBy
        get() = runCatching {
            SortBy.valueOf(prefs.getString("sort_by", SortBy.NAME.name) ?: SortBy.NAME.name)
        }.getOrDefault(SortBy.NAME)
        set(value) = prefs.edit().putString("sort_by", value.name).apply()

    var sortOrder: SortOrder
        get() = runCatching {
            SortOrder.valueOf(prefs.getString("sort_order", SortOrder.ASC.name) ?: SortOrder.ASC.name)
        }.getOrDefault(SortOrder.ASC)
        set(value) = prefs.edit().putString("sort_order", value.name).apply()

    fun getBookmarks(): List<String> {
        val saved = prefs.getStringSet("bookmarks", null)
        if (saved != null) return saved.sorted()
        val root = Environment.getExternalStorageDirectory()
        return listOfNotNull(
            File(root, Environment.DIRECTORY_DOWNLOADS).takeIf { it.exists() }?.absolutePath,
            File(root, Environment.DIRECTORY_DCIM).takeIf { it.exists() }?.absolutePath,
            File(root, Environment.DIRECTORY_DOCUMENTS).takeIf { it.exists() }?.absolutePath,
            File(root, Environment.DIRECTORY_PICTURES).takeIf { it.exists() }?.absolutePath,
            File(root, Environment.DIRECTORY_MUSIC).takeIf { it.exists() }?.absolutePath
        ).also { saveBookmarks(it) }
    }

    fun addBookmark(path: String): List<String> {
        val current = getBookmarks().toMutableSet()
        current.add(path)
        val sorted = current.sorted()
        saveBookmarks(sorted)
        return sorted
    }

    fun removeBookmark(path: String): List<String> {
        val current = getBookmarks().toMutableSet()
        current.remove(path)
        val sorted = current.sorted()
        saveBookmarks(sorted)
        return sorted
    }

    private fun saveBookmarks(list: List<String>) {
        prefs.edit().putStringSet("bookmarks", list.toSet()).apply()
    }
}
