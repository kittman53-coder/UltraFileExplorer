package com.ultrafile.explorer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ultrafile.explorer.model.FileHashes
import com.ultrafile.explorer.model.FileItem
import com.ultrafile.explorer.model.OperationProgress
import com.ultrafile.explorer.model.SortBy
import com.ultrafile.explorer.model.SortOrder
import com.ultrafile.explorer.model.ZipEntryItem
import com.ultrafile.explorer.util.FileUtils
import java.io.File

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String = "ОК",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                enabled = text.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    count: Int,
    useTrash: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (permanent: Boolean) -> Unit
) {
    var permanent by remember { mutableStateOf(!useTrash) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить объекты ($count)?") },
        text = {
            Column {
                Text(
                    if (permanent) "Файлы будут удалены безвозвратно."
                    else "Файлы будут перемещены в корзину (.UltraFileTrash)."
                )
                if (useTrash) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = permanent, onCheckedChange = { permanent = it })
                        Text("Удалить навсегда (минуя корзину)")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(permanent) }) {
                Text(if (permanent) "Удалить" else "В корзину")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun SortOptionsDialog(
    currentSortBy: SortBy,
    currentSortOrder: SortOrder,
    foldersFirst: Boolean,
    onDismiss: () -> Unit,
    onApply: (SortBy, SortOrder, Boolean) -> Unit
) {
    var sortBy by remember { mutableStateOf(currentSortBy) }
    var sortOrder by remember { mutableStateOf(currentSortOrder) }
    var folders by remember { mutableStateOf(foldersFirst) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сортировка") },
        text = {
            Column {
                SortBy.entries.forEach { option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sortBy == option, onClick = { sortBy = option })
                        Text(option.label)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SortOrder.entries.forEach { order ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sortOrder == order, onClick = { sortOrder = order })
                        Text(order.label)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = folders, onCheckedChange = { folders = it })
                    Text("Сначала папки")
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(sortBy, sortOrder, folders) }) { Text("Применить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun OperationProgressDialog(progress: OperationProgress) {
    if (!progress.isRunning) return
    AlertDialog(
        onDismissRequest = {},
        title = { Text(progress.title) },
        text = {
            Column {
                Text(
                    text = progress.currentFileName.ifEmpty { "Подготовка..." },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${progress.processedCount} / ${progress.totalCount}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {}
    )
}

@Composable
fun PropertiesDialog(
    item: FileItem,
    hashes: FileHashes?,
    isComputingHashes: Boolean,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Свойства", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PropertyRow("Имя", item.name)
                PropertyRow("Путь", item.path, copyable = true) {
                    clipboard.setText(AnnotatedString(item.path))
                }
                PropertyRow("Тип", if (item.isDirectory) "Папка" else FileUtils.getMimeType(item.file))
                if (!item.isDirectory) {
                    PropertyRow("Размер", "${FileUtils.formatFileSize(item.size)} (${item.size} Б)")
                } else {
                    PropertyRow("Элементов", "${item.childCount ?: 0}")
                }
                PropertyRow("Изменён", FileUtils.formatDate(item.lastModified))
                PropertyRow("Права", FileUtils.getPermissionsString(item.file))

                if (!item.isDirectory) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Text("Контрольные суммы", fontWeight = FontWeight.SemiBold)
                    if (isComputingHashes) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Вычисление MD5 / SHA-1 / SHA-256...", style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (hashes != null) {
                        PropertyRow("MD5", hashes.md5, copyable = true) {
                            clipboard.setText(AnnotatedString(hashes.md5))
                        }
                        PropertyRow("SHA-1", hashes.sha1, copyable = true) {
                            clipboard.setText(AnnotatedString(hashes.sha1))
                        }
                        PropertyRow("SHA-256", hashes.sha256, copyable = true) {
                            clipboard.setText(AnnotatedString(hashes.sha256))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
private fun PropertyRow(
    label: String,
    value: String,
    copyable: Boolean = false,
    onCopy: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.bodySmall)
        }
        if (copyable) {
            IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorDialog(
    file: File,
    initialContent: String,
    truncated: Boolean,
    onDismiss: () -> Unit,
    onSave: (File, String) -> Unit
) {
    var content by remember(file, initialContent) { mutableStateOf(initialContent) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (truncated) {
                                Text(
                                    "Показаны первые 512 КБ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                        }
                    },
                    actions = {
                        if (!truncated && file.canWrite()) {
                            IconButton(onClick = { onSave(file, content) }) {
                                Icon(Icons.Rounded.Save, contentDescription = "Сохранить")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            OutlinedTextField(
                value = content,
                onValueChange = { if (!truncated) content = it },
                readOnly = truncated || !file.canWrite(),
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerDialog(
    file: File,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(color = Color.Black, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = file,
                    contentDescription = file.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                offset = if (nextScale > 1f) offset + pan else Offset.Zero
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )

                TopAppBar(
                    title = {
                        Text(file.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                        }
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZipViewerDialog(
    zipFile: File,
    entries: List<ZipEntryItem>,
    onDismiss: () -> Unit,
    onExtractAll: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(zipFile.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Объектов: ${entries.size}", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                        }
                    },
                    actions = {
                        Button(
                            onClick = onExtractAll,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Распаковать")
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(entries, key = { it.path }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                            contentDescription = null,
                            tint = if (entry.isDirectory) Color(0xFF1B6EF3) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.path, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (!entry.isDirectory) {
                                Text(
                                    "${FileUtils.formatFileSize(entry.size)} (сжато: ${FileUtils.formatFileSize(entry.compressedSize)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(start = 52.dp))
                }
            }
        }
    }
}
