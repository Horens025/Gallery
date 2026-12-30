package com.gallery.app.feature.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.gallery.app.core.designsystem.GalleryPalette
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalIsDarkTheme
import com.gallery.app.core.designsystem.LocalSurface
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rememberIsDarkTheme
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.designsystem.squircle
import com.gallery.app.core.icons.GalleryIcons
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.RustTuning
import com.gallery.app.core.ui.RustButtonKind
import com.gallery.app.core.ui.RustContentCard
import com.gallery.app.core.ui.RustGlassButton
import com.gallery.app.core.ui.RustGlassProgressBar
import com.gallery.app.core.ui.RustGlassSlider
import com.gallery.app.core.ui.RustGlassToggle
import com.gallery.app.domain.model.MediaItem
import kotlinx.coroutines.launch

enum class StudioTool {
    NONE,
    COLLAGE,
    GIF,
    SLIDESHOW,
}

@Composable
fun StudioScreen(
    availablePhotos: List<MediaItem>,
    onExported: (Uri, String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    onActiveToolChanged: (StudioTool) -> Unit = {},
    topContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    var activeTool by remember { mutableStateOf(StudioTool.NONE) }
    androidx.compose.runtime.LaunchedEffect(activeTool) {
        onActiveToolChanged(activeTool)
    }
    val isDark = rememberIsDarkTheme()
    val reducedMotion = LocalReducedMotion.current

    AnimatedContent(
        targetState = activeTool,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(GallerySprings.resolve(true, RustTuning.SNAP.spec())) togetherWith
                    fadeOut(GallerySprings.resolve(true, RustTuning.SNAP.spec()))
            } else {
                val forward = targetState != StudioTool.NONE
                (fadeIn(RustTuning.SNAP.spec()) + slideInHorizontally(RustTuning.SMOOTH.spec()) { if (forward) it / 8 else -it / 8 } + scaleIn(initialScale = 0.96f, animationSpec = RustTuning.SMOOTH.spec())) togetherWith
                    (fadeOut(RustTuning.SNAP.spec()) + slideOutHorizontally(RustTuning.SMOOTH.spec()) { if (forward) -it / 8 else it / 8 } + scaleOut(targetScale = 0.96f, animationSpec = RustTuning.SMOOTH.spec()))
            }
        },
        label = "studio_tool_transition",
    ) { tool ->
    when (tool) {
        StudioTool.NONE -> {
            LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = topContentPadding + 8.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "collage_card") {
                    StudioToolCard(
                        icon = GalleryIcons.Collage,
                        title = "Collage",
                        subtitle = "Combine 2–9 photos into responsive grids with custom spacing, radius, and aspect ratios.",
                        isDark = isDark,
                        onClick = { activeTool = StudioTool.COLLAGE },
                    )
                }
                item(key = "gif_card") {
                    StudioToolCard(
                        icon = GalleryIcons.GifBadge,
                        title = "GIF maker",
                        subtitle = "Turn a sequence of photos into a looping animated GIF with custom speed and reverse playback.",
                        isDark = isDark,
                        onClick = { activeTool = StudioTool.GIF },
                    )
                }
                item(key = "slideshow_card") {
                    StudioToolCard(
                        icon = GalleryIcons.Slideshow,
                        title = "Slideshow video",
                        subtitle = "Create a crossfaded MP4 video set to music picked from your own audio files.",
                        isDark = isDark,
                        onClick = { activeTool = StudioTool.SLIDESHOW },
                    )
                }
            }
        }
        StudioTool.COLLAGE -> CollageBuilder(
            availablePhotos = availablePhotos,
            onBack = { activeTool = StudioTool.NONE },
            onExported = { uri ->
                onExported(uri, "Collage saved to Pictures/Gallery")
                activeTool = StudioTool.NONE
            },
            modifier = modifier.padding(top = topContentPadding),
        )
        StudioTool.GIF -> GifBuilder(
            availablePhotos = availablePhotos,
            onBack = { activeTool = StudioTool.NONE },
            onExported = { uri ->
                onExported(uri, "GIF saved to Pictures/Gallery")
                activeTool = StudioTool.NONE
            },
            modifier = modifier.padding(top = topContentPadding),
        )
        StudioTool.SLIDESHOW -> SlideshowBuilder(
            availablePhotos = availablePhotos,
            onBack = { activeTool = StudioTool.NONE },
            onExported = { uri, note ->
                onExported(uri, note ?: "Slideshow saved to Movies/Gallery")
                activeTool = StudioTool.NONE
            },
            modifier = modifier.padding(top = topContentPadding),
        )
    }
    }
}

@Composable
private fun StudioToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val surface = RustGlassSurface.content(dark = isDark)
    val badgeTint = when (title) {
        "Collage" -> GalleryPalette.Orange
        "GIF maker" -> GalleryPalette.Pink
        else -> GalleryPalette.Blue
    }
    RustContentCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(squircle(14.dp))
                    .background(badgeTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = surface.textColor)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = surface.secondaryColor,
                )
            }
        }
    }
}

@Composable
private fun CollageBuilder(
    availablePhotos: List<MediaItem>,
    onBack: () -> Unit,
    onExported: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = rememberIsDarkTheme()
    val selected = remember { mutableStateListOf<MediaItem>() }
    var aspect by remember { mutableStateOf(CollageAspect.SQUARE) }
    var bg by remember { mutableStateOf(CollageBackground.OFF_WHITE) }
    var gap by remember { mutableFloatStateOf(0.01f) }
    var radius by remember { mutableFloatStateOf(10f) }
    var variant by remember { mutableIntStateOf(0) }
    var exporting by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BuilderTopBar(title = "Collage (${selected.size}/9)", onBack = onBack)

        // Live collage preview
        if (selected.size >= 2) {
            val cells = remember(selected.size, variant) { CollageEngine.layoutForCount(selected.size, variant) }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                contentAlignment = Alignment.Center,
            ) {
                val previewH = maxHeight
                val previewW = (previewH * aspect.ratio).coerceAtMost(maxWidth)
                Box(
                    modifier = Modifier
                        .width(previewW)
                        .height((previewW / aspect.ratio).coerceAtMost(previewH))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(bg.argb)),
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        cells.forEachIndexed { idx, cell ->
                            val item = selected[idx]
                            val w = maxWidth * (cell.right - cell.left)
                            val h = maxHeight * (cell.bottom - cell.top)
                            val x = maxWidth * cell.left
                            val y = maxHeight * cell.top
                            AsyncImage(
                                model = item.contentUri,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .offset(x = x, y = y)
                                    .width(w)
                                    .height(h)
                                    .padding((gap * 240f).dp)
                                    .clip(RoundedCornerShape((radius * 0.6f).dp)),
                            )
                        }
                    }
                }
            }
        }

        // Aspect & variant controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollageAspect.entries.forEach { a ->
                FilterChip(
                    selected = aspect == a,
                    onClick = { aspect = a },
                    label = { Text(a.label) },
                )
            }
            CollageBackground.entries.forEach { b ->
                FilterChip(
                    selected = bg == b,
                    onClick = { bg = b },
                    label = { Text(b.label) },
                )
            }
            FilterChip(
                selected = false,
                onClick = { variant++ },
                label = { Text("Swap layout") },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Gap", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            RustGlassSlider(value = gap / 0.03f, onValueChange = { gap = it * 0.03f }, modifier = Modifier.weight(1f))
            Text("Radius", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            RustGlassSlider(value = radius / 24f, onValueChange = { radius = it * 24f }, modifier = Modifier.weight(1f))
        }

        PhotoPickerStrip(
            photos = availablePhotos,
            selected = selected,
            maxSelect = 9,
            isDark = isDark,
            modifier = Modifier.weight(1f),
        )

        if (exporting) RustGlassProgressBar(progress = 0.5f, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                exporting = true
                scope.launch {
                    val uri = CollageEngine.renderAndSave(
                        context = context,
                        items = selected.toList(),
                        aspect = aspect,
                        background = bg,
                        gapFraction = gap,
                        cornerRadiusDp = radius,
                        variant = variant,
                    )
                    exporting = false
                    if (uri != null) onExported(uri)
                }
            },
            enabled = selected.size in 2..9 && !exporting,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 96.dp)
                .height(48.dp),
        ) {
            Text(if (selected.size < 2) "Pick 2–9 photos" else "Export collage")
        }
    }
}

@Composable
private fun GifBuilder(
    availablePhotos: List<MediaItem>,
    onBack: () -> Unit,
    onExported: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = rememberIsDarkTheme()
    val selected = remember { mutableStateListOf<MediaItem>() }
    var delayMs by remember { mutableFloatStateOf(420f) }
    var loop by remember { mutableStateOf(true) }
    var reverse by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var exporting by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BuilderTopBar(title = "GIF maker (${selected.size})", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rustGlass(squircle(20.dp), material = GlassMaterial.REGULAR, isDark = isDark)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Frame speed", style = MaterialTheme.typography.labelLarge)
                Text("${(1000f / delayMs).toInt().coerceAtLeast(1)} fps  (${delayMs.toInt()} ms)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            RustGlassSlider(
                value = ((delayMs - 120f) / 1080f).coerceIn(0f, 1f),
                onValueChange = { delayMs = 120f + it * 1080f },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Loop forever", style = MaterialTheme.typography.bodyMedium)
                RustGlassToggle(checked = loop, onCheckedChange = { loop = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Reverse order", style = MaterialTheme.typography.bodyMedium)
                RustGlassToggle(checked = reverse, onCheckedChange = { reverse = it })
            }
        }

        PhotoPickerStrip(
            photos = availablePhotos,
            selected = selected,
            maxSelect = 24,
            isDark = isDark,
            modifier = Modifier.weight(1f),
        )

        if (exporting) RustGlassProgressBar(progress = progress, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                exporting = true
                progress = 0f
                scope.launch {
                    val uri = GifEncoder.createGifAndSave(
                        context = context,
                        items = selected.toList(),
                        delayMs = delayMs.toInt(),
                        loop = loop,
                        reverse = reverse,
                        onProgress = { progress = it },
                    )
                    exporting = false
                    if (uri != null) onExported(uri)
                }
            },
            enabled = selected.size >= 2 && !exporting,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 96.dp)
                .height(48.dp),
        ) {
            Text(if (selected.size < 2) "Pick 2+ photos" else "Create GIF")
        }
    }
}

@Composable
private fun SlideshowBuilder(
    availablePhotos: List<MediaItem>,
    onBack: () -> Unit,
    onExported: (Uri, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = rememberIsDarkTheme()
    val selected = remember { mutableStateListOf<MediaItem>() }
    var secondsPerSlide by remember { mutableFloatStateOf(2.5f) }
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var exporting by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) audioUri = uri
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BuilderTopBar(title = "Slideshow (${selected.size})", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .rustGlass(squircle(20.dp), material = GlassMaterial.REGULAR, isDark = isDark)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Slide duration", style = MaterialTheme.typography.labelLarge)
                Text("${String.format("%.1f", secondsPerSlide)} s", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            RustGlassSlider(
                value = ((secondsPerSlide - 1.2f) / 4.8f).coerceIn(0f, 1f),
                onValueChange = { secondsPerSlide = 1.2f + it * 4.8f },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { audioPicker.launch(arrayOf("audio/*")) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(GalleryIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = audioUri?.lastPathSegment ?: "Pick music from your files (M4A/AAC recommended)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        PhotoPickerStrip(
            photos = availablePhotos,
            selected = selected,
            maxSelect = 30,
            isDark = isDark,
            modifier = Modifier.weight(1f),
        )

        if (exporting) RustGlassProgressBar(progress = progress, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                exporting = true
                progress = 0f
                scope.launch {
                    val result = SlideshowExporter.exportSlideshow(
                        context = context,
                        items = selected.toList(),
                        secondsPerSlide = secondsPerSlide,
                        audioUri = audioUri,
                        onProgress = { progress = it },
                    )
                    exporting = false
                    result.uri?.let { onExported(it, result.note) }
                }
            },
            enabled = selected.isNotEmpty() && !exporting,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 96.dp)
                .height(48.dp),
        ) {
            Text(if (selected.isEmpty()) "Pick photos for slideshow" else "Export MP4 slideshow")
        }
    }
}

@Composable
private fun BuilderTopBar(title: String, onBack: () -> Unit) {
    val isDark = rememberIsDarkTheme()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .rustGlass(CircleShape, material = GlassMaterial.REGULAR, isDark = isDark)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(GalleryIcons.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun PhotoPickerStrip(
    photos: List<MediaItem>,
    selected: MutableList<MediaItem>,
    maxSelect: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val gapPx = with(density) { 2.dp.toPx() }
    val thumbnailPx = remember(screenWidthPx) {
        ((screenWidthPx - gapPx * 3f) / 4f).toInt().coerceIn(96, 384)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(
            items = photos,
            key = { it.id },
            contentType = { if (it.isVideo) "video" else "image" },
        ) { item ->
            val idx = selected.indexOfFirst { it.id == item.id }
            val isPicked = idx >= 0
            val req = remember(item.id, thumbnailPx) {
                ImageRequest.Builder(context)
                    .data(item.contentUri)
                    .size(Size(thumbnailPx, thumbnailPx))
                    .precision(Precision.INEXACT)
                    .allowHardware(true)
                    .crossfade(false)
                    .memoryCacheKey("thumb_${item.id}_$thumbnailPx")
                    .build()
            }
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clickable {
                        if (isPicked) selected.removeAt(idx)
                        else if (selected.size < maxSelect) selected.add(item)
                    },
            ) {
                AsyncImage(
                    model = req,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isPicked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(2.5.dp, MaterialTheme.colorScheme.primary)
                            .background(Color.Black.copy(alpha = 0.28f)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                            .rustGlass(CircleShape, material = GlassMaterial.THICK, isDark = isDark, tintOverride = MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}
