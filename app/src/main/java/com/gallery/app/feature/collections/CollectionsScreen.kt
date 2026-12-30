package com.gallery.app.feature.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.gallery.app.core.designsystem.CapsuleSquircle
import com.gallery.app.core.designsystem.GalleryPalette
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalIsDarkTheme
import com.gallery.app.core.designsystem.LocalSurface
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.designsystem.squircle
import com.gallery.app.core.icons.GalleryIcons
import com.gallery.app.core.motion.dampedRubberBandOverscroll
import com.gallery.app.core.motion.galleryScaleFeedback
import com.gallery.app.core.ui.RustButtonKind
import com.gallery.app.core.ui.RustButtonSize
import com.gallery.app.core.ui.RustContentCard
import com.gallery.app.core.ui.RustGlassButton
import com.gallery.app.data.mediastore.MediaStoreOps
import com.gallery.app.data.repository.CollectionId
import com.gallery.app.data.repository.CollectionSummary
import com.gallery.app.data.repository.CollectionsSnapshot
import com.gallery.app.domain.model.MediaItem

/**
 * Collections screen restyled to match rust-glass `section` + `SettingsRow`
 * + `ui.card` (`preview/settings.jpg` & `preview/lists.jpg`).
 */
@Composable
fun CollectionsScreen(
    snapshot: CollectionsSnapshot,
    onOpenCollection: (CollectionSummary) -> Unit,
    onCreateAlbum: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    topContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val surface = LocalSurface.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }

    if (snapshot.isLoading && snapshot.smart.isEmpty() && snapshot.folders.isEmpty() && snapshot.albums.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(top = topContentPadding),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().dampedRubberBandOverscroll(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topContentPadding + 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Grouped Library section matching rust-glass Settings rows
        item(key = "smart_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.titleLarge,
                    color = surface.textColor,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                RustContentCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        snapshot.smart.forEachIndexed { idx, summary ->
                            val (icon, tint) = when (summary.id) {
                                CollectionId.Favorites -> GalleryIcons.FavoriteFilled to GalleryPalette.Pink
                                CollectionId.Videos -> GalleryIcons.Videocam to GalleryPalette.Blue
                                CollectionId.Screenshots -> GalleryIcons.Screenshot to GalleryPalette.Teal
                                CollectionId.Trash -> GalleryIcons.Delete to GalleryPalette.Red
                                else -> GalleryIcons.Collections to GalleryPalette.Purple
                            }
                            CollectionListRow(
                                icon = icon,
                                iconTint = tint,
                                title = summary.title,
                                subtitle = summary.subtitle,
                                count = summary.count,
                                onClick = { onOpenCollection(summary) },
                            )
                            if (idx < snapshot.smart.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 58.dp, end = 16.dp),
                                    color = surface.separatorColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Albums section
        item(key = "albums_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Albums",
                        style = MaterialTheme.typography.titleLarge,
                        color = surface.textColor,
                    )
                }

                RustContentCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                newAlbumName = ""
                                showCreateDialog = true
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(squircle(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = GalleryIcons.Add,
                                contentDescription = "New album",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = "Create an album to group trips or projects without duplicating files.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = surface.secondaryColor,
                        )
                    }
                }

                if (snapshot.albums.isNotEmpty()) {
                    snapshot.albums.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { album ->
                                FolderCard(
                                    summary = album,
                                    onClick = { onOpenCollection(album) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Device folders
        if (snapshot.folders.isNotEmpty()) {
            item(key = "folders_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "On this device",
                        style = MaterialTheme.typography.titleLarge,
                        color = surface.textColor,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    snapshot.folders.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { folder ->
                                FolderCard(
                                    summary = folder,
                                    onClick = { onOpenCollection(folder) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val isDark = LocalIsDarkTheme.current
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = if (isDark) GalleryPalette.DarkOpaqueSheet else Color.White,
            shape = squircle(30.dp), // modal corner = 30
            title = { Text("New album", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newAlbumName,
                    onValueChange = { newAlbumName = it },
                    label = { Text("Album name") },
                    singleLine = true,
                    shape = CapsuleSquircle,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                RustGlassButton(
                    label = "Create",
                    kind = RustButtonKind.Prominent,
                    onClick = {
                        if (newAlbumName.isNotBlank()) {
                            onCreateAlbum(newAlbumName.trim())
                            showCreateDialog = false
                        }
                    },
                )
            },
            dismissButton = {
                RustGlassButton(
                    label = "Cancel",
                    kind = RustButtonKind.Glass,
                    onClick = { showCreateDialog = false },
                )
            },
        )
    }
}

@Composable
private fun CollectionListRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String?,
    count: Int,
    onClick: () -> Unit,
) {
    val surface = LocalSurface.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 0.98f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(squircle(8.dp))
                .background(iconTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = surface.textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = surface.secondaryColor,
                )
            }
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.bodyMedium,
            color = surface.secondaryColor,
        )
    }
}

@Composable
private fun FolderCard(
    summary: CollectionSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val surface = LocalSurface.current
    Box(
        modifier = modifier
            .aspectRatio(1.06f)
            .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 1.03f)
            .clip(squircle(22.dp))
            .background(surface.fillColor)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        if (summary.coverUri != null) {
            val context = LocalContext.current
            val req = remember(summary.coverUri) {
                ImageRequest.Builder(context)
                    .data(summary.coverUri)
                    .size(Size(420, 420))
                    .precision(Precision.INEXACT)
                    .allowHardware(true)
                    .crossfade(false)
                    .memoryCacheKey("cover_${summary.coverUri}_420")
                    .build()
            }
            AsyncImage(
                model = req,
                contentDescription = summary.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.44f to Color.Transparent,
                                0.74f to Color.Black.copy(alpha = 0.56f),
                                1.00f to Color.Black.copy(alpha = 0.86f),
                            ),
                        ),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = summary.title,
                style = MaterialTheme.typography.titleLarge,
                color = if (summary.coverUri != null) Color.White else surface.textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${summary.count} items",
                style = MaterialTheme.typography.labelMedium,
                color = if (summary.coverUri != null) Color.White.copy(alpha = 0.8f) else surface.secondaryColor,
            )
        }
    }
}

@Composable
fun TrashScreen(
    items: List<MediaItem>,
    onBack: () -> Unit,
    onRestore: (MediaItem) -> Unit,
    onDeletePermanently: (MediaItem) -> Unit,
    onEmptyTrash: () -> Unit,
    topContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val surface = RustGlassSurface.content(dark = isDark)
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().padding(top = topContentPadding)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .rustGlass(CircleShape, GlassMaterial.REGULAR, isDark = isDark)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = GalleryIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = surface.textColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Trash", style = MaterialTheme.typography.titleLarge, color = surface.textColor)
                Text(
                    "Items are permanently removed after 30 days",
                    style = MaterialTheme.typography.labelSmall,
                    color = surface.secondaryColor,
                )
            }
            if (items.isNotEmpty()) {
                RustGlassButton(
                    label = "Empty",
                    kind = RustButtonKind.Glass,
                    size = RustButtonSize.Small,
                    tint = GalleryPalette.Red,
                    onClick = { confirmEmpty = true },
                )
            }
        }

        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RustContentCard(modifier = Modifier.padding(horizontal = 32.dp)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = GalleryIcons.Delete,
                            contentDescription = null,
                            tint = surface.tertiaryColor,
                            modifier = Modifier.size(38.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Trash is empty", style = MaterialTheme.typography.titleMedium, color = surface.textColor)
                    }
                }
            }
        } else {
            val context = LocalContext.current
            val density = LocalDensity.current
            val configuration = LocalConfiguration.current
            val thumbPx = remember(configuration.screenWidthDp) {
                val widthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
                (widthPx / 3f).toInt().coerceIn(96, 480)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(
                    items = items,
                    key = { it.id },
                    contentType = { if (it.isVideo) "video" else "image" },
                ) { item ->
                    val daysLeft = MediaStoreOps.remainingTrashDays(item.dateTrashedMs)
                    val req = remember(item.id, thumbPx) {
                        ImageRequest.Builder(context)
                            .data(item.contentUri)
                            .size(Size(thumbPx, thumbPx))
                            .precision(Precision.INEXACT)
                            .allowHardware(true)
                            .crossfade(false)
                            .memoryCacheKey("thumb_${item.id}_$thumbPx")
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(surface.fillColor),
                    ) {
                        AsyncImage(
                            model = req,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp),
                            shape = squircle(8.dp),
                            color = GalleryPalette.BadgeScrim,
                        ) {
                            Text(
                                text = "${daysLeft}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.56f))
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Icon(
                                imageVector = GalleryIcons.Restore,
                                contentDescription = "Restore",
                                tint = GalleryPalette.Blue,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onRestore(item) },
                            )
                            Icon(
                                imageVector = GalleryIcons.Delete,
                                contentDescription = "Delete forever",
                                tint = GalleryPalette.Red,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onDeletePermanently(item) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = if (isDark) GalleryPalette.DarkOpaqueSheet else Color.White,
            shape = squircle(30.dp),
            title = { Text("Empty Trash?") },
            text = { Text("All ${items.size} items in Trash will be permanently deleted.") },
            confirmButton = {
                RustGlassButton(
                    label = "Delete all",
                    tint = GalleryPalette.Red,
                    onClick = {
                        confirmEmpty = false
                        onEmptyTrash()
                    },
                )
            },
            dismissButton = {
                RustGlassButton(
                    label = "Cancel",
                    kind = RustButtonKind.Glass,
                    onClick = { confirmEmpty = false },
                )
            },
        )
    }
}
