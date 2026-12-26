package com.ultrafile.explorer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ultrafile.explorer.model.AppScreen
import com.ultrafile.explorer.model.FileItem
import com.ultrafile.explorer.model.ViewMode
import com.ultrafile.explorer.ui.components.ConfirmDeleteDialog
import com.ultrafile.explorer.ui.components.ImageViewerDialog
import com.ultrafile.explorer.ui.components.OperationProgressDialog
import com.ultrafile.explorer.ui.components.PropertiesDialog
import com.ultrafile.explorer.ui.components.SortOptionsDialog
import com.ultrafile.explorer.ui.components.TextEditorDialog
import com.ultrafile.explorer.ui.components.TextInputDialog
import com.ultrafile.explorer.ui.components.ZipViewerDialog
import com.ultrafile.explorer.ui.screens.BrowserScreen
import com.ultrafile.explorer.ui.screens.HomeScreen
import com.ultrafile.explorer.ui.screens.SearchScreen
import com.ultrafile.explorer.ui.screens.StorageAnalyzerScreen
import com.ultrafile.explorer.ui.screens.TrashScreen
import com.ultrafile.explorer.ui.theme.UltraFileTheme
import com.ultrafile.explorer.util.FileUtils
import com.ultrafile.explorer.viewmodel.ExplorerViewModel

class MainActivity : ComponentActivity() {

    private var vmRef: ExplorerViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: ExplorerViewModel = viewModel()
            vmRef = vm
            UltraFileTheme {
                UltraFileApp(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vmRef?.checkPermissionAndRefresh()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UltraFileApp(vm: ExplorerViewModel) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showZipDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    BackHandler(enabled = state.screen != AppScreen.HOME || state.activePane.selectedPaths.isNotEmpty()) {
        if (state.activePane.selectedPaths.isNotEmpty()) {
            vm.clearSelection()
        } else if (state.screen == AppScreen.BROWSER) {
            if (!vm.navigateUp()) {
                vm.setScreen(AppScreen.HOME)
            }
        } else {
            vm.setScreen(AppScreen.HOME)
        }
    }

    fun openFileItem(item: FileItem, paneIndex: Int = state.activePaneIndex) {
        if (item.isDirectory) {
            vm.navigateTo(item.path, paneIndex)
        } else {
            when {
                FileUtils.isImage(item.extension) -> vm.openImageViewer(item.file)
                item.extension.equals("zip", ignoreCase = true) -> vm.openZipViewer(item.file)
                FileUtils.isTextOrCode(item.extension) -> vm.openTextViewer(item.file)
                else -> FileUtils.openFileExternal(context, item.file)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (state.screen) {
                            AppScreen.HOME -> "UltraFile"
                            AppScreen.BROWSER -> if (state.dualPaneEnabled) "Две панели" else "Файлы"
                            AppScreen.SEARCH -> "Поиск"
                            AppScreen.STORAGE_ANALYZER -> "Анализатор памяти"
                            AppScreen.TRASH -> "Корзина"
                        }
                    )
                },
                actions = {
                    if (state.screen == AppScreen.BROWSER) {
                        IconButton(onClick = { vm.toggleDualPane() }) {
                            Icon(
                                Icons.Rounded.Splitscreen,
                                contentDescription = "Две панели",
                                tint = if (state.dualPaneEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { vm.toggleViewMode() }) {
                            Icon(
                                if (state.viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.Rounded.ViewList,
                                contentDescription = "Вид"
                            )
                        }
                        IconButton(onClick = { showSortDialog = true }) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Сортировка")
                        }
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Меню")
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = state.showHidden, onCheckedChange = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Скрытые файлы")
                                    }
                                },
                                onClick = {
                                    vm.toggleShowHidden()
                                    showMoreMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = state.useTrash, onCheckedChange = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Удалять в корзину")
                                    }
                                },
                                onClick = {
                                    vm.toggleUseTrash()
                                    showMoreMenu = false
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.screen == AppScreen.HOME,
                    onClick = { vm.setScreen(AppScreen.HOME) },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                    label = { Text("Обзор") }
                )
                NavigationBarItem(
                    selected = state.screen == AppScreen.BROWSER,
                    onClick = { vm.setScreen(AppScreen.BROWSER) },
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                    label = { Text("Файлы") }
                )
                NavigationBarItem(
                    selected = state.screen == AppScreen.SEARCH,
                    onClick = { vm.setScreen(AppScreen.SEARCH) },
                    icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    label = { Text("Поиск") }
                )
                NavigationBarItem(
                    selected = state.screen == AppScreen.STORAGE_ANALYZER,
                    onClick = { vm.setScreen(AppScreen.STORAGE_ANALYZER) },
                    icon = { Icon(Icons.Rounded.PieChart, contentDescription = null) },
                    label = { Text("Память") }
                )
            }
        },
        floatingActionButton = {
            if (state.screen == AppScreen.BROWSER && state.activePane.selectedPaths.isEmpty()) {
                if (!state.clipboard.isEmpty) {
                    ExtendedFloatingActionButton(
                        onClick = { vm.pasteClipboard() },
                        icon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
                        text = { Text("Вставить (${state.clipboard.items.size})") }
                    )
                } else if (state.activePane.activeCategory == null) {
                    Box {
                        FloatingActionButton(onClick = { showCreateMenu = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Создать")
                        }
                        DropdownMenu(expanded = showCreateMenu, onDismissRequest = { showCreateMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Новая папка") },
                                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                                onClick = {
                                    showCreateMenu = false
                                    showNewFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Новый файл") },
                                leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null) },
                                onClick = {
                                    showCreateMenu = false
                                    showNewFileDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (state.screen) {
                AppScreen.HOME -> HomeScreen(
                    state = state,
                    onOpenVolume = { vm.navigateTo(it, 0) },
                    onOpenCategory = { vm.openCategory(it) },
                    onOpenBookmark = { vm.navigateTo(it, 0) },
                    onNavigateScreen = { vm.setScreen(it) }
                )
                AppScreen.BROWSER -> BrowserScreen(
                    state = state,
                    onSelectPane = { vm.setActivePane(it) },
                    onNavigateTo = { path, paneIdx -> vm.navigateTo(path, paneIdx) },
                    onNavigateUp = { paneIdx -> vm.navigateUp(paneIdx) },
                    onItemClick = { item, paneIdx ->
                        if (state.panes[paneIdx].selectedPaths.isNotEmpty()) {
                            vm.toggleSelection(item.path, paneIdx)
                        } else {
                            openFileItem(item, paneIdx)
                        }
                    },
                    onItemLongClick = { item, paneIdx ->
                        vm.toggleSelection(item.path, paneIdx)
                    },
                    onToggleBookmark = { vm.toggleBookmark(it) },
                    onCopy = { vm.copySelectedToClipboard(isCut = false) },
                    onCut = { vm.copySelectedToClipboard(isCut = true) },
                    onTransferOtherPane = { isMove -> vm.transferToOtherPane(isMove) },
                    onDelete = { showDeleteDialog = true },
                    onShare = {
                        val selected = state.activePane.items.filter { it.path in state.activePane.selectedPaths }
                        FileUtils.shareFiles(context, selected)
                    },
                    onZip = { showZipDialog = true },
                    onRename = { renameTarget = it },
                    onProperties = { vm.openProperties(it) },
                    onSelectAll = { vm.selectAll() },
                    onClearSelection = { vm.clearSelection() }
                )
                AppScreen.SEARCH -> SearchScreen(
                    state = state,
                    onQueryChange = { q, ext -> vm.updateSearch(q, ext) },
                    onItemClick = { item -> openFileItem(item) }
                )
                AppScreen.STORAGE_ANALYZER -> StorageAnalyzerScreen(
                    state = state,
                    onRefresh = { vm.runStorageAnalysis() },
                    onOpenFile = { item -> openFileItem(item) },
                    onDeleteEmptyFolders = { vm.deleteEmptyFolders(it) }
                )
                AppScreen.TRASH -> TrashScreen(
                    state = state,
                    onRestore = { vm.restoreFromTrash(it) },
                    onEmptyTrash = { vm.emptyTrash() }
                )
            }
        }
    }

    // Dialogs & Viewers
    if (showNewFolderDialog) {
        TextInputDialog(
            title = "Новая папка",
            label = "Имя папки",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = {
                vm.createFolder(it)
                showNewFolderDialog = false
            }
        )
    }

    if (showNewFileDialog) {
        TextInputDialog(
            title = "Новый файл",
            label = "Имя файла (например, notes.txt)",
            onDismiss = { showNewFileDialog = false },
            onConfirm = {
                vm.createFile(it)
                showNewFileDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = "Переименовать",
            label = "Новое имя",
            initialValue = target.name,
            confirmLabel = "Сохранить",
            onDismiss = { renameTarget = null },
            onConfirm = {
                vm.renameItem(target, it)
                renameTarget = null
            }
        )
    }

    if (showZipDialog) {
        TextInputDialog(
            title = "Создать ZIP-архив",
            label = "Имя архива",
            initialValue = "archive.zip",
            confirmLabel = "Сжать",
            onDismiss = { showZipDialog = false },
            onConfirm = {
                vm.compressSelected(it)
                showZipDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            count = state.activePane.selectedPaths.size,
            useTrash = state.useTrash,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { permanent ->
                vm.deleteSelected(permanent)
                showDeleteDialog = false
            }
        )
    }

    if (showSortDialog) {
        SortOptionsDialog(
            currentSortBy = state.sortBy,
            currentSortOrder = state.sortOrder,
            foldersFirst = state.foldersFirst,
            onDismiss = { showSortDialog = false },
            onApply = { by, order, folders ->
                vm.updateSort(by, order, folders)
                showSortDialog = false
            }
        )
    }

    OperationProgressDialog(state.operationProgress)

    state.propertiesItem?.let { item ->
        PropertiesDialog(
            item = item,
            hashes = state.propertiesHashes,
            isComputingHashes = state.isComputingHashes,
            onDismiss = { vm.closeProperties() }
        )
    }

    state.viewingTextFile?.let { file ->
        TextEditorDialog(
            file = file,
            initialContent = state.viewingTextContent,
            truncated = state.viewingTextTruncated,
            onDismiss = { vm.closeTextViewer() },
            onSave = { f, content -> vm.saveTextFile(f, content) }
        )
    }

    state.viewingImageFile?.let { file ->
        ImageViewerDialog(
            file = file,
            onDismiss = { vm.closeImageViewer() }
        )
    }

    state.viewingZipFile?.let { zipFile ->
        ZipViewerDialog(
            zipFile = zipFile,
            entries = state.zipEntries,
            onDismiss = { vm.closeZipViewer() },
            onExtractAll = { vm.extractZip(zipFile) }
        )
    }
}
