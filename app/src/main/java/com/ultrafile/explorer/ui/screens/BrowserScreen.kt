package com.ultrafile.explorer.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ultrafile.explorer.model.FileItem
import com.ultrafile.explorer.model.ViewMode
import com.ultrafile.explorer.ui.components.FileThumbnailOrIcon
import com.ultrafile.explorer.util.FileUtils
import com.ultrafile.explorer.viewmodel.ExplorerUiState
import com.ultrafile.explorer.viewmodel.PaneState
import java.io.File

@Composable
fun BrowserScreen(
    state: ExplorerUiState,
    onSelectPane: (Int) -> Unit,
    onNavigateTo: (String, Int) -> Unit,
    onNavigateUp: (Int) -> Unit,
    onItemClick: (FileItem, Int) -> Unit,
    onItemLongClick: (FileItem, Int) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onTransferOtherPane: (isMove: Boolean) -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onZip: () -> Unit,
    onRename: (FileItem) -> Unit,
    onProperties: (FileItem) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            if (!state.dualPaneEnabled) {
                FilePaneView(
                    pane = state.panes[0],
                    paneIndex = 0,
                    isActive = true,
                    showActiveBorder = false,
                    viewMode = state.viewMode,
                    bookmarks = state.bookmarks,
                    onActivate = { onSelectPane(0) },
                    onNavigateTo = { onNavigateTo(it, 0) },
                    onNavigateUp = { onNavigateUp(0) },
                    onItemClick = { onItemClick(it, 0) },
                    onItemLongClick = { onItemLongClick(it, 0) },
                    onToggleBookmark = onToggleBookmark,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isLandscape) {
                Row(modifier = Modifier.fillMaxSize()) {
                    FilePaneView(
                        pane = state.panes[0],
                        paneIndex = 0,
                        isActive = state.activePaneIndex == 0,
                        showActiveBorder = true,
                        viewMode = state.viewMode,
                        bookmarks = state.bookmarks,
                        onActivate = { onSelectPane(0) },
                        onNavigateTo = { onNavigateTo(it, 0) },
                        onNavigateUp = { onNavigateUp(0) },
                        onItemClick = { onItemClick(it, 0) },
                        onItemLongClick = { onItemLongClick(it, 0) },
                        onToggleBookmark = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    Spacer(Modifier.width(4.dp))
                    FilePaneView(
                        pane = state.panes[1],
                        paneIndex = 1,
                        isActive = state.activePaneIndex == 1,
                        showActiveBorder = true,
                        viewMode = state.viewMode,
                        bookmarks = state.bookmarks,
                        onActivate = { onSelectPane(1) },
                        onNavigateTo = { onNavigateTo(it, 1) },
                        onNavigateUp = { onNavigateUp(1) },
                        onItemClick = { onItemClick(it, 1) },
                        onItemLongClick = { onItemLongClick(it, 1) },
                        onToggleBookmark = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    FilePaneView(
                        pane = state.panes[0],
                        paneIndex = 0,
                        isActive = state.activePaneIndex == 0,
                        showActiveBorder = true,
                        viewMode = state.viewMode,
                        bookmarks = state.bookmarks,
                        onActivate = { onSelectPane(0) },
                        onNavigateTo = { onNavigateTo(it, 0) },
                        onNavigateUp = { onNavigateUp(0) },
                        onItemClick = { onItemClick(it, 0) },
                        onItemLongClick = { onItemLongClick(it, 0) },
                        onToggleBookmark = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    FilePaneView(
                        pane = state.panes[1],
                        paneIndex = 1,
                        isActive = state.activePaneIndex == 1,
                        showActiveBorder = true,
                        viewMode = state.viewMode,
                        bookmarks = state.bookmarks,
                        onActivate = { onSelectPane(1) },
                        onNavigateTo = { onNavigateTo(it, 1) },
                        onNavigateUp = { onNavigateUp(1) },
                        onItemClick = { onItemClick(it, 1) },
                        onItemLongClick = { onItemLongClick(it, 1) },
                        onToggleBookmark = onToggleBookmark,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        val selectedPaths = state.activePane.selectedPaths
        if (selectedPaths.isNotEmpty()) {
            val selectedItems = state.activePane.items.filter { it.path in selectedPaths }
            SelectionActionBar(
                selectedItems = selectedItems,
                dualPaneEnabled = state.dualPaneEnabled,
                onCopy = onCopy,
                onCut = onCut,
                onTransferOtherPane = onTransferOtherPane,
                onDelete = onDelete,
                onShare = onShare,
                onZip = onZip,
                onRename = { selectedItems.firstOrNull()?.let(onRename) },
                onProperties = { selectedItems.firstOrNull()?.let(onProperties) },
                onSelectAll = onSelectAll,
                onClear = onClearSelection
            )
        }
    }
}

@Composable
private fun FilePaneView(
    pane: PaneState,
    paneIndex: Int,
    isActive: Boolean,
    showActiveBorder: Boolean,
    viewMode: ViewMode,
    bookmarks: List<String>,
    onActivate: () -> Unit,
    onNavigateTo: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onItemClick: (FileItem) -> Unit,
    onItemLongClick: (FileItem) -> Unit,
    onToggleBookmark: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderMod = if (showActiveBorder) {
        Modifier.border(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(10.dp)
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(borderMod)
            .clickable(onClick = onActivate)
    ) {
        // Breadcrumb / Path header
        Surface(
            color = if (isActive && showActiveBorder) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = onNavigateUp, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }

                if (pane.activeCategory != null) {
                    Text(
                        text = pane.activeCategory.label,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                } else {
                    BreadcrumbBar(
                        path = pane.currentPath,
                        onNavigate = onNavigateTo,
                        modifier = Modifier.weight(1f)
                    )
                    val isBookmarked = pane.currentPath in bookmarks
                    IconButton(
                        onClick = { onToggleBookmark(pane.currentPath) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Закладка",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (pane.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (pane.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Папка пуста", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (viewMode == ViewMode.LIST) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(pane.items, key = { it.path }) { item ->
                    val selected = item.path in pane.selectedPaths
                    FileListRow(
                        item = item,
                        selected = selected,
                        onClick = {
                            onActivate()
                            onItemClick(item)
                        },
                        onLongClick = {
                            onActivate()
                            onItemLongClick(item)
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 72.dp))
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pane.items, key = { it.path }) { item ->
                    val selected = item.path in pane.selectedPaths
                    FileGridCard(
                        item = item,
                        selected = selected,
                        onClick = {
                            onActivate()
                            onItemClick(item)
                        },
                        onLongClick = {
                            onActivate()
                            onItemLongClick(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbBar(
    path: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val segments = path.split(File.separatorChar).filter { it.isNotEmpty() }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        var acc = ""
        segments.forEachIndexed { index, segment ->
            acc += "/$segment"
            val targetPath = acc
            val display = if (targetPath == "/storage/emulated/0") "Память" else segment
            if (index > 0 && targetPath != "/storage/emulated/0") {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (targetPath != "/storage" && targetPath != "/storage/emulated") {
                Text(
                    text = display,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (index == segments.lastIndex) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onNavigate(targetPath) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    item: FileItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumbnailOrIcon(item = item, size = 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val subtitle = if (item.isDirectory) {
                val countText = item.childCount?.let { "$it элем." } ?: "Папка"
                "$countText • ${FileUtils.formatDate(item.lastModified)}"
            } else {
                "${FileUtils.formatFileSize(item.size)} • ${FileUtils.formatDate(item.lastModified)}"
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Выбрано",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
    item: FileItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            FileThumbnailOrIcon(item = item, size = 54.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (item.isDirectory) "${item.childCount ?: 0} элем." else FileUtils.formatFileSize(item.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectionActionBar(
    selectedItems: List<FileItem>,
    dualPaneEnabled: Boolean,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onTransferOtherPane: (isMove: Boolean) -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onZip: () -> Unit,
    onRename: () -> Unit,
    onProperties: () -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Close, contentDescription = "Снять выделение")
                }
                Text(
                    "Выбрано: ${selectedItems.size}",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSelectAll) {
                    Icon(Icons.Rounded.SelectAll, contentDescription = "Выбрать все")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActionIconText(Icons.Rounded.ContentCopy, "Копир.", onCopy)
                ActionIconText(Icons.Rounded.ContentCut, "Вырезать", onCut)
                if (dualPaneEnabled) {
                    ActionIconText(Icons.AutoMirrored.Rounded.DriveFileMove, "Во 2-ю") {
                        onTransferOtherPane(false)
                    }
                }
                ActionIconText(Icons.Rounded.Delete, "Удалить", onDelete)
                ActionIconText(Icons.Rounded.Archive, "В ZIP", onZip)
                ActionIconText(Icons.Rounded.Share, "Отправ.", onShare)
                if (selectedItems.size == 1) {
                    ActionIconText(Icons.Rounded.DriveFileRenameOutline, "Переим.", onRename)
                    ActionIconText(Icons.Rounded.Info, "Свойства", onProperties)
                }
            }
        }
    }
}

@Composable
private fun ActionIconText(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
