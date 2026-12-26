package com.ultrafile.explorer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ultrafile.explorer.model.FileItem
import com.ultrafile.explorer.util.FileUtils

@Composable
fun FileThumbnailOrIcon(
    item: FileItem,
    size: Dp = 44.dp
) {
    if (!item.isDirectory && FileUtils.isImage(item.extension)) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(item.file)
                .crossfade(true)
                .size(128)
                .build(),
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        return
    }

    val (icon, tint, bg) = when {
        item.isDirectory -> Triple(
            Icons.Rounded.Folder,
            Color(0xFF1B6EF3),
            Color(0xFF1B6EF3).copy(alpha = 0.14f)
        )
        FileUtils.isVideo(item.extension) -> Triple(
            Icons.Rounded.VideoFile,
            Color(0xFFE91E63),
            Color(0xFFE91E63).copy(alpha = 0.14f)
        )
        FileUtils.isAudio(item.extension) -> Triple(
            Icons.Rounded.AudioFile,
            Color(0xFF9C27B0),
            Color(0xFF9C27B0).copy(alpha = 0.14f)
        )
        item.extension == "pdf" -> Triple(
            Icons.Rounded.PictureAsPdf,
            Color(0xFFD32F2F),
            Color(0xFFD32F2F).copy(alpha = 0.14f)
        )
        FileUtils.isArchive(item.extension) -> Triple(
            Icons.Rounded.Archive,
            Color(0xFFF57C00),
            Color(0xFFF57C00).copy(alpha = 0.14f)
        )
        FileUtils.isApk(item.extension) -> Triple(
            Icons.Rounded.Android,
            Color(0xFF2E7D32),
            Color(0xFF2E7D32).copy(alpha = 0.14f)
        )
        FileUtils.isTextOrCode(item.extension) -> Triple(
            Icons.Rounded.Code,
            Color(0xFF00838F),
            Color(0xFF00838F).copy(alpha = 0.14f)
        )
        item.extension in FileUtils.documentExtensions -> Triple(
            Icons.Rounded.Description,
            Color(0xFF1976D2),
            Color(0xFF1976D2).copy(alpha = 0.14f)
        )
        else -> Triple(
            Icons.Rounded.InsertDriveFile,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}
