package com.ultrafile.explorer.viewmodel

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultrafile.explorer.data.ArchiveManager
import com.ultrafile.explorer.data.FileRepository
import com.ultrafile.explorer.data.PreferencesManager
import com.ultrafile.explorer.model.AppScreen
import com.ultrafile.explorer.model.ClipboardState
import com.ultrafile.explorer.model.FileCategory
import com.ultrafile.explorer.model.FileHashes
import com.ultrafile.explorer.model.FileItem
import com.ultrafile.explorer.model.OperationProgress
import com.ultrafile.explorer.model.SortBy
import com.ultrafile.explorer.model.SortOrder
import com.ultrafile.explorer.model.StorageAnalysisResult
import com.ultrafile.explorer.model.StorageVolumeInfo
import com.ultrafile.explorer.model.ViewMode
import com.ultrafile.explorer.model.ZipEntryItem
import com.ultrafile.explorer.util.FileUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PaneState(
    val currentPath: String = Environment.getExternalStorageDirectory().absolutePath,
    val items: List<FileItem> = emptyList(),
    val selectedPaths: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val activeCategory: FileCategory? = null
)

data class ExplorerUiState(
    val screen: AppScreen = AppScreen.HOME,
    val hasPermission: Boolean = true,
    val dualPaneEnabled: Boolean = false,
    val activePaneIndex: Int = 0,
    val panes: List<PaneState> = listOf(PaneState(), PaneState()),
    val viewMode: ViewMode = ViewMode.LIST,
    val sortBy: SortBy = SortBy.NAME,
    val sortOrder: SortOrder = SortOrder.ASC,
    val foldersFirst: Boolean = true,
    val showHidden: Boolean = false,
    val useTrash: Boolean = true,
    val clipboard: ClipboardState = ClipboardState(),
    val operationProgress: OperationProgress = OperationProgress(),
    val storageVolumes: List<StorageVolumeInfo> = emptyList(),
    val bookmarks: List<String> = emptyList(),
    val searchQuery: String = "",
    val searchExtFilter: String = "",
    val searchResults: List<FileItem> = emptyList(),
    val isSearching: Boolean = false,
    val storageAnalysis: StorageAnalysisResult? = null,
    val isAnalyzingStorage: Boolean = false,
    val trashItems: List<FileItem> = emptyList(),
    val snackbarMessage: String? = null,
    // Viewer / Dialog states
    val viewingTextFile: File? = null,
    val viewingTextContent: String = "",
    val viewingTextTruncated: Boolean = false,
    val viewingImageFile: File? = null,
    val viewingZipFile: File? = null,
    val zipEntries: List<ZipEntryItem> = emptyList(),
    val propertiesItem: FileItem? = null,
    val propertiesHashes: FileHashes? = null,
    val isComputingHashes: Boolean = false
) {
    val activePane: PaneState get() = panes[activePaneIndex]
    val otherPaneIndex: Int get() = if (activePaneIndex == 0) 1 else 0
    val otherPane: PaneState get() = panes[otherPaneIndex]
}

class ExplorerViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = FileRepository(application)
    private val prefs = PreferencesManager(application)

    private val _uiState = MutableStateFlow(
        ExplorerUiState(
            hasPermission = FileUtils.hasAllFilesPermission(application),
            dualPaneEnabled = prefs.dualPane,
            viewMode = prefs.viewMode,
            sortBy = prefs.sortBy,
            sortOrder = prefs.sortOrder,
            foldersFirst = prefs.foldersFirst,
            showHidden = prefs.showHidden,
            useTrash = prefs.useTrash,
            bookmarks = prefs.getBookmarks(),
            storageVolumes = repo.getStorageVolumes()
        )
    )
    val uiState: StateFlow<ExplorerUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var hashJob: Job? = null

    init {
        refreshAll()
    }

    fun checkPermissionAndRefresh() {
        val granted = FileUtils.hasAllFilesPermission(getApplication())
        _uiState.update { it.copy(hasPermission = granted) }
        refreshAll()
    }

    fun refreshAll() {
        _uiState.update {
            it.copy(
                storageVolumes = repo.getStorageVolumes(),
                bookmarks = prefs.getBookmarks()
            )
        }
        loadPane(0)
        if (_uiState.value.dualPaneEnabled) {
            loadPane(1)
        }
    }

    fun setScreen(screen: AppScreen) {
        _uiState.update { it.copy(screen = screen) }
        when (screen) {
            AppScreen.HOME -> {
                _uiState.update { it.copy(storageVolumes = repo.getStorageVolumes()) }
            }
            AppScreen.BROWSER -> loadPane(_uiState.value.activePaneIndex)
            AppScreen.TRASH -> loadTrash()
            AppScreen.STORAGE_ANALYZER -> {
                if (_uiState.value.storageAnalysis == null) {
                    runStorageAnalysis()
                }
            }
            AppScreen.SEARCH -> Unit
        }
    }

    fun setActivePane(index: Int) {
        if (index in 0..1) {
            _uiState.update { it.copy(activePaneIndex = index) }
        }
    }

    fun toggleDualPane() {
        val newValue = !_uiState.value.dualPaneEnabled
        prefs.dualPane = newValue
        _uiState.update { it.copy(dualPaneEnabled = newValue, screen = AppScreen.BROWSER) }
        loadPane(0)
        if (newValue) loadPane(1)
    }

    fun navigateTo(path: String, paneIndex: Int = _uiState.value.activePaneIndex) {
        updatePane(paneIndex) {
            it.copy(currentPath = path, selectedPaths = emptySet(), activeCategory = null)
        }
        _uiState.update { it.copy(screen = AppScreen.BROWSER, activePaneIndex = paneIndex) }
        loadPane(paneIndex)
    }

    fun openCategory(category: FileCategory) {
        val paneIndex = _uiState.value.activePaneIndex
        updatePane(paneIndex) {
            it.copy(activeCategory = category, selectedPaths = emptySet(), isLoading = true)
        }
        _uiState.update { it.copy(screen = AppScreen.BROWSER) }
        viewModelScope.launch {
            val items = repo.getCategoryFiles(category)
            updatePane(paneIndex) {
                it.copy(items = items, isLoading = false)
            }
        }
    }

    fun navigateUp(paneIndex: Int = _uiState.value.activePaneIndex): Boolean {
        val pane = _uiState.value.panes[paneIndex]
        if (pane.activeCategory != null) {
            updatePane(paneIndex) { it.copy(activeCategory = null) }
            _uiState.update { it.copy(screen = AppScreen.HOME) }
            return true
        }
        val current = File(pane.currentPath)
        val rootPath = repo.internalRoot.absolutePath
        val parent = current.parentFile
        return if (parent != null && pane.currentPath != rootPath && parent.canRead()) {
            navigateTo(parent.absolutePath, paneIndex)
            true
        } else {
            false
        }
    }

    fun loadPane(paneIndex: Int = _uiState.value.activePaneIndex) {
        val state = _uiState.value
        val pane = state.panes[paneIndex]
        if (pane.activeCategory != null) {
            openCategory(pane.activeCategory)
            return
        }
        updatePane(paneIndex) { it.copy(isLoading = true) }
        viewModelScope.launch {
            val items = repo.listDirectory(
                path = pane.currentPath,
                showHidden = state.showHidden,
                sortBy = state.sortBy,
                sortOrder = state.sortOrder,
                foldersFirst = state.foldersFirst
            )
            updatePane(paneIndex) {
                it.copy(items = items, isLoading = false)
            }
        }
    }

    fun toggleSelection(path: String, paneIndex: Int = _uiState.value.activePaneIndex) {
        updatePane(paneIndex) { pane ->
            val next = pane.selectedPaths.toMutableSet()
            if (!next.add(path)) next.remove(path)
            pane.copy(selectedPaths = next)
        }
    }

    fun selectAll(paneIndex: Int = _uiState.value.activePaneIndex) {
        updatePane(paneIndex) { pane ->
            pane.copy(selectedPaths = pane.items.map { it.path }.toSet())
        }
    }

    fun clearSelection(paneIndex: Int = _uiState.value.activePaneIndex) {
        updatePane(paneIndex) { it.copy(selectedPaths = emptySet()) }
    }

    fun invertSelection(paneIndex: Int = _uiState.value.activePaneIndex) {
        updatePane(paneIndex) { pane ->
            val all = pane.items.map { it.path }.toSet()
            pane.copy(selectedPaths = all - pane.selectedPaths)
        }
    }

    fun toggleViewMode() {
        val next = if (_uiState.value.viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        prefs.viewMode = next
        _uiState.update { it.copy(viewMode = next) }
    }

    fun updateSort(sortBy: SortBy, sortOrder: SortOrder, foldersFirst: Boolean) {
        prefs.sortBy = sortBy
        prefs.sortOrder = sortOrder
        prefs.foldersFirst = foldersFirst
        _uiState.update {
            it.copy(sortBy = sortBy, sortOrder = sortOrder, foldersFirst = foldersFirst)
        }
        loadPane(0)
        if (_uiState.value.dualPaneEnabled) loadPane(1)
    }

    fun toggleShowHidden() {
        val next = !_uiState.value.showHidden
        prefs.showHidden = next
        _uiState.update { it.copy(showHidden = next) }
        loadPane(0)
        if (_uiState.value.dualPaneEnabled) loadPane(1)
    }

    fun toggleUseTrash() {
        val next = !_uiState.value.useTrash
        prefs.useTrash = next
        _uiState.update { it.copy(useTrash = next) }
    }

    fun copySelectedToClipboard(isCut: Boolean) {
        val pane = _uiState.value.activePane
        val selected = pane.items.filter { it.path in pane.selectedPaths }
        if (selected.isEmpty()) return
        _uiState.update {
            it.copy(
                clipboard = ClipboardState(items = selected, isCut = isCut),
                snackbarMessage = if (isCut) "Вырезано: ${selected.size}" else "Скопировано: ${selected.size}"
            )
        }
        clearSelection()
    }

    fun pasteClipboard(targetPaneIndex: Int = _uiState.value.activePaneIndex) {
        val clipboard = _uiState.value.clipboard
        if (clipboard.isEmpty) return
        val destDir = File(_uiState.value.panes[targetPaneIndex].currentPath)
        runOperation(if (clipboard.isCut) "Перемещение" else "Копирование") {
            repo.copyOrMoveFiles(
                sources = clipboard.items.map { it.file },
                destDir = destDir,
                isMove = clipboard.isCut
            ) { name, done, total ->
                updateProgress(name, done, total)
            }
            if (clipboard.isCut) {
                _uiState.update { it.copy(clipboard = ClipboardState()) }
            }
            refreshAfterOp()
            showMessage("Готово")
        }
    }

    fun transferToOtherPane(isMove: Boolean) {
        val state = _uiState.value
        val selected = state.activePane.items.filter { it.path in state.activePane.selectedPaths }
        if (selected.isEmpty()) return
        val destDir = File(state.otherPane.currentPath)
        runOperation(if (isMove) "Перемещение во 2-ю панель" else "Копирование во 2-ю панель") {
            repo.copyOrMoveFiles(
                sources = selected.map { it.file },
                destDir = destDir,
                isMove = isMove
            ) { name, done, total ->
                updateProgress(name, done, total)
            }
            clearSelection(state.activePaneIndex)
            refreshAfterOp()
            showMessage("Передано: ${selected.size}")
        }
    }

    fun deleteSelected(permanent: Boolean = false) {
        val pane = _uiState.value.activePane
        val selected = pane.items.filter { it.path in pane.selectedPaths }
        if (selected.isEmpty()) return
        val useTrash = _uiState.value.useTrash && !permanent
        runOperation(if (useTrash) "Перемещение в корзину" else "Удаление") {
            repo.deleteFiles(selected.map { it.file }, moveToTrash = useTrash) { name, done, total ->
                updateProgress(name, done, total)
            }
            clearSelection()
            refreshAfterOp()
            showMessage(if (useTrash) "Перемещено в корзину: ${selected.size}" else "Удалено: ${selected.size}")
        }
    }

    fun renameItem(item: FileItem, newName: String) {
        viewModelScope.launch {
            val ok = repo.renameFile(item.file, newName)
            if (ok) {
                clearSelection()
                refreshAfterOp()
                showMessage("Переименовано")
            } else {
                showMessage("Не удалось переименовать (возможно, имя уже занято)")
            }
        }
    }

    fun createFolder(name: String) {
        val dir = File(_uiState.value.activePane.currentPath)
        viewModelScope.launch {
            if (repo.createFolder(dir, name)) {
                loadPane()
                showMessage("Папка создана")
            } else {
                showMessage("Ошибка создания папки")
            }
        }
    }

    fun createFile(name: String) {
        val dir = File(_uiState.value.activePane.currentPath)
        viewModelScope.launch {
            if (repo.createFile(dir, name)) {
                loadPane()
                showMessage("Файл создан")
            } else {
                showMessage("Ошибка создания файла")
            }
        }
    }

    fun compressSelected(archiveName: String) {
        val pane = _uiState.value.activePane
        val selected = pane.items.filter { it.path in pane.selectedPaths }
        if (selected.isEmpty()) return
        val cleanName = if (archiveName.endsWith(".zip", ignoreCase = true)) archiveName else "$archiveName.zip"
        val destZip = File(pane.currentPath, cleanName)
        runOperation("Сжатие в ZIP") {
            ArchiveManager.compressToZip(selected.map { it.file }, destZip) { name, done, total ->
                updateProgress(name, done, total)
            }
            clearSelection()
            loadPane()
            showMessage("Архив создан: $cleanName")
        }
    }

    fun openZipViewer(file: File) {
        viewModelScope.launch {
            runCatching {
                ArchiveManager.listZipEntries(file)
            }.onSuccess { entries ->
                _uiState.update { it.copy(viewingZipFile = file, zipEntries = entries) }
            }.onFailure {
                showMessage("Ошибка чтения архива: ${it.message}")
            }
        }
    }

    fun closeZipViewer() {
        _uiState.update { it.copy(viewingZipFile = null, zipEntries = emptyList()) }
    }

    fun extractZip(zipFile: File, destFolderName: String? = null) {
        val targetDir = if (destFolderName != null) {
            File(zipFile.parentFile, destFolderName)
        } else {
            File(zipFile.parentFile, zipFile.nameWithoutExtension)
        }
        closeZipViewer()
        runOperation("Распаковка ZIP") {
            ArchiveManager.extractZip(zipFile, targetDir) { name, done, total ->
                updateProgress(name, done, total)
            }
            loadPane()
            showMessage("Распаковано в ${targetDir.name}")
        }
    }

    fun openTextViewer(file: File) {
        viewModelScope.launch {
            val (content, truncated) = repo.readTextFile(file)
            _uiState.update {
                it.copy(
                    viewingTextFile = file,
                    viewingTextContent = content,
                    viewingTextTruncated = truncated
                )
            }
        }
    }

    fun saveTextFile(file: File, newContent: String) {
        viewModelScope.launch {
            val ok = repo.writeTextFile(file, newContent)
            if (ok) {
                loadPane()
                showMessage("Файл сохранён")
                closeTextViewer()
            } else {
                showMessage("Ошибка сохранения файла")
            }
        }
    }

    fun closeTextViewer() {
        _uiState.update { it.copy(viewingTextFile = null, viewingTextContent = "", viewingTextTruncated = false) }
    }

    fun openImageViewer(file: File) {
        _uiState.update { it.copy(viewingImageFile = file) }
    }

    fun closeImageViewer() {
        _uiState.update { it.copy(viewingImageFile = null) }
    }

    fun openProperties(item: FileItem) {
        hashJob?.cancel()
        _uiState.update {
            it.copy(propertiesItem = item, propertiesHashes = null, isComputingHashes = !item.isDirectory)
        }
        if (!item.isDirectory && item.file.canRead()) {
            hashJob = viewModelScope.launch {
                runCatching { repo.computeHashes(item.file) }
                    .onSuccess { hashes ->
                        _uiState.update { it.copy(propertiesHashes = hashes, isComputingHashes = false) }
                    }
                    .onFailure {
                        _uiState.update { it.copy(isComputingHashes = false) }
                    }
            }
        }
    }

    fun closeProperties() {
        hashJob?.cancel()
        _uiState.update { it.copy(propertiesItem = null, propertiesHashes = null, isComputingHashes = false) }
    }

    fun toggleBookmark(path: String) {
        val current = _uiState.value.bookmarks
        val updated = if (path in current) {
            showMessage("Удалено из закладок")
            prefs.removeBookmark(path)
        } else {
            showMessage("Добавлено в закладки")
            prefs.addBookmark(path)
        }
        _uiState.update { it.copy(bookmarks = updated) }
    }

    fun updateSearch(query: String, extFilter: String = _uiState.value.searchExtFilter) {
        _uiState.update { it.copy(searchQuery = query, searchExtFilter = extFilter) }
        searchJob?.cancel()
        if (query.isBlank() && extFilter.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val results = repo.searchFiles(
                rootPath = repo.internalRoot.absolutePath,
                query = query,
                includeHidden = _uiState.value.showHidden,
                extensionFilter = extFilter
            )
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun runStorageAnalysis() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingStorage = true) }
            val result = repo.analyzeStorage()
            _uiState.update { it.copy(storageAnalysis = result, isAnalyzingStorage = false) }
        }
    }

    fun deleteEmptyFolders(folders: List<FileItem>) {
        if (folders.isEmpty()) return
        runOperation("Удаление пустых папок") {
            repo.deleteFiles(folders.map { it.file }, moveToTrash = false) { name, done, total ->
                updateProgress(name, done, total)
            }
            runStorageAnalysis()
            showMessage("Удалено пустых папок: ${folders.size}")
        }
    }

    fun loadTrash() {
        viewModelScope.launch {
            val items = repo.listTrash()
            _uiState.update { it.copy(trashItems = items) }
        }
    }

    fun restoreFromTrash(items: List<FileItem>) {
        viewModelScope.launch {
            val count = repo.restoreFromTrash(items.map { it.file })
            loadTrash()
            showMessage("Восстановлено в Загрузки: $count")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repo.emptyTrash()
            loadTrash()
            showMessage("Корзина очищена")
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    private fun updateProgress(name: String, done: Int, total: Int) {
        _uiState.update {
            it.copy(
                operationProgress = it.operationProgress.copy(
                    currentFileName = name,
                    processedCount = done,
                    totalCount = total
                )
            )
        }
    }

    private fun runOperation(title: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(operationProgress = OperationProgress(isRunning = true, title = title))
            }
            runCatching { block() }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(snackbarMessage = "Ошибка: ${e.message}")
                    }
                }
            _uiState.update {
                it.copy(operationProgress = OperationProgress(isRunning = false))
            }
        }
    }

    private fun refreshAfterOp() {
        loadPane(0)
        if (_uiState.value.dualPaneEnabled) loadPane(1)
        _uiState.update { it.copy(storageVolumes = repo.getStorageVolumes()) }
    }

    private fun updatePane(index: Int, transform: (PaneState) -> PaneState) {
        _uiState.update { state ->
            val updated = state.panes.toMutableList()
            updated[index] = transform(updated[index])
            state.copy(panes = updated)
        }
    }
}
