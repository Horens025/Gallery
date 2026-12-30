package com.gallery.app.feature.timeline

import android.view.TextureView
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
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
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.RustTuning
import com.gallery.app.core.motion.dampedRubberBandOverscroll
import com.gallery.app.core.motion.galleryPressScale
import com.gallery.app.core.ui.FastScrollbar
import com.gallery.app.core.ui.RustButtonKind
import com.gallery.app.core.ui.RustButtonSize
import com.gallery.app.core.ui.RustGlassButton
import com.gallery.app.domain.model.MediaAccessState
import com.gallery.app.domain.model.MediaItem
import com.gallery.app.domain.model.TimelineColumns
import com.gallery.app.domain.model.TimelineEntry
import com.gallery.app.domain.model.TimelineLayoutMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TimelineScreen(
    uiState: TimelineUiState,
    onRequestPermissions: () -> Unit,
    onSetColumns: (Int) -> Unit,
    onItemClick: (MediaItem, Int) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onRangeSelection: (anchorIndex: Int, currentIndex: Int, baseSelection: Set<Long>, select: Boolean) -> Unit,
    onToggleGroupSelection: (List<Long>) -> Unit = {},
    onTileCoordsUpdated: (mediaId: Long, coords: LayoutCoordinates) -> Unit = { _, _ -> },
    onDragSelectActiveChange: (Boolean) -> Unit = {},
    videoAutoplayEnabled: Boolean = true,
    gridState: LazyGridState = rememberLazyGridState(),
    listState: LazyListState = rememberLazyListState(),
    topContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    when (uiState.accessState) {
        MediaAccessState.CHECKING -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        MediaAccessState.DENIED -> {
            PermissionOnboardingView(
                onRequestPermissions = onRequestPermissions,
                modifier = modifier,
            )
        }
        MediaAccessState.GRANTED_PARTIAL,
        MediaAccessState.GRANTED_FULL,
        -> {
            Column(modifier = modifier.fillMaxSize()) {
                if (uiState.accessState == MediaAccessState.GRANTED_PARTIAL) {
                    PartialAccessBanner(
                        onManageAccess = onRequestPermissions,
                        modifier = Modifier.padding(top = topContentPadding),
                    )
                }

                when {
                    uiState.isLoading && uiState.entries.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    uiState.errorMessage != null && uiState.entries.isEmpty() -> {
                        EmptyTimelineView(
                            title = "Could not load library",
                            body = uiState.errorMessage,
                            actionLabel = "Retry",
                            onAction = onRequestPermissions,
                        )
                    }
                    uiState.entries.isEmpty() -> {
                        EmptyTimelineView(
                            title = "No photos or videos yet",
                            body = "Media saved on this device will appear here automatically, grouped by date.",
                        )
                    }
                    else -> {
                        TimelineMediaSurface(
                            uiState = uiState,
                            onSetColumns = onSetColumns,
                            onItemClick = onItemClick,
                            onToggleSelection = onToggleSelection,
                            onRangeSelection = onRangeSelection,
                            onToggleGroupSelection = onToggleGroupSelection,
                            onTileCoordsUpdated = onTileCoordsUpdated,
                            onDragSelectActiveChange = onDragSelectActiveChange,
                            videoAutoplayEnabled = videoAutoplayEnabled,
                            gridState = gridState,
                            listState = listState,
                            topContentPadding = if (uiState.accessState == MediaAccessState.GRANTED_PARTIAL) 0.dp else topContentPadding,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineMediaSurface(
    uiState: TimelineUiState,
    onSetColumns: (Int) -> Unit,
    onItemClick: (MediaItem, Int) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onRangeSelection: (anchorIndex: Int, currentIndex: Int, baseSelection: Set<Long>, select: Boolean) -> Unit,
    onToggleGroupSelection: (List<Long>) -> Unit = {},
    onTileCoordsUpdated: (mediaId: Long, coords: LayoutCoordinates) -> Unit,
    onDragSelectActiveChange: (Boolean) -> Unit = {},
    videoAutoplayEnabled: Boolean,
    gridState: LazyGridState,
    listState: LazyListState,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 128.dp,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    // Pooled muted looping previews (at most 2 concurrent ExoPlayer instances)
    val videoPreviewPool = remember(context) { VideoPreviewPool(context) }
    var isAppForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, videoPreviewPool) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    videoPreviewPool.pauseAndReleaseAll()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            videoPreviewPool.pauseAndReleaseAll()
        }
    }

    // Live pinch zoom visual feedback before snapping to next column tier (3 / 4 / 6)
    var pinchVisualScale by remember { mutableFloatStateOf(1f) }
    val animatedPinchScale by animateFloatAsState(
        targetValue = pinchVisualScale,
        animationSpec = GallerySprings.resolve(reducedMotion, GallerySprings.pinchReflow()),
        label = "pinch_reflow_scale",
    )

    val latestColumnCount by rememberUpdatedState(uiState.columnCount)
    val latestOnSetColumns by rememberUpdatedState(onSetColumns)

    // Non-snapshot LayoutCoordinates map: zero boundsInRoot() allocations during scrolling!
    val tileCoords = remember { HashMap<Int, LayoutCoordinates>(128) }
    var dragSelectActive by remember { mutableStateOf(false) }
    var dragAnchorIndex by remember { mutableStateOf(-1) }
    var dragBaseSelection by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var dragSelectMode by remember { mutableStateOf(true) }
    var dragPointerRootY by remember { mutableFloatStateOf(0f) }
    var containerBounds by remember { mutableStateOf(Rect.Zero) }

    val latestEntries by rememberUpdatedState(uiState.entries)
    val latestSelectedIds by rememberUpdatedState(uiState.selectedIds)
    val latestOnRangeSelection by rememberUpdatedState(onRangeSelection)
    val latestOnDragSelectActiveChange by rememberUpdatedState(onDragSelectActiveChange)

    // Edge auto-scroll while dragging near top or bottom of viewport
    LaunchedEffect(dragSelectActive) {
        if (!dragSelectActive) return@LaunchedEffect
        val edgeThresholdPx = with(density) { 64.dp.toPx() }
        val maxStepPx = with(density) { 18.dp.toPx() }
        while (dragSelectActive) {
            val top = containerBounds.top
            val bottom = containerBounds.bottom
            val delta = when {
                dragPointerRootY < top + edgeThresholdPx && top < bottom -> {
                    val ratio = ((top + edgeThresholdPx - dragPointerRootY) / edgeThresholdPx).coerceIn(0f, 1f)
                    -maxStepPx * ratio
                }
                dragPointerRootY > bottom - edgeThresholdPx && top < bottom -> {
                    val ratio = ((dragPointerRootY - (bottom - edgeThresholdPx)) / edgeThresholdPx).coerceIn(0f, 1f)
                    maxStepPx * ratio
                }
                else -> 0f
            }
            if (delta != 0f) {
                if (uiState.layoutMode == TimelineLayoutMode.GRID) {
                    gridState.scrollBy(delta)
                } else {
                    listState.scrollBy(delta)
                }
            }
            delay(16L)
        }
    }

    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val gapPx = with(density) { 2.dp.toPx() }
    val thumbnailPx = remember(uiState.columnCount, screenWidthPx) {
        ((screenWidthPx - gapPx * (uiState.columnCount - 1)) / uiState.columnCount)
            .toInt()
            .coerceIn(96, 512)
    }

    val baseMosaicRowHeightDp = remember(uiState.columnCount, configuration.screenWidthDp) {
        val targetSum = when {
            uiState.columnCount <= 3 -> 3.05f
            uiState.columnCount == 4 -> 4.15f
            else -> 5.8f
        }
        (configuration.screenWidthDp.toFloat() / targetSum).dp
    }

    val isScrollingState = remember(uiState.layoutMode) {
        derivedStateOf {
            if (uiState.layoutMode == TimelineLayoutMode.GRID) {
                gridState.isScrollInProgress
            } else {
                listState.isScrollInProgress
            }
        }
    }

    val isCurrentlyScrolling = isScrollingState.value

    // Start at most 2 muted looping video previews only after scrolling stops
    LaunchedEffect(
        isCurrentlyScrolling,
        isAppForeground,
        reducedMotion,
        videoAutoplayEnabled,
        uiState.isSelectionMode,
        uiState.layoutMode,
        uiState.entries,
    ) {
        if (isCurrentlyScrolling || !isAppForeground || reducedMotion || !videoAutoplayEnabled || uiState.isSelectionMode) {
            videoPreviewPool.pauseAndReleaseAll()
            return@LaunchedEffect
        }
        delay(350L)
        val candidates = if (uiState.layoutMode == TimelineLayoutMode.GRID) {
            val layoutInfo = gridState.layoutInfo
            val vpTop = layoutInfo.viewportStartOffset
            val vpBottom = layoutInfo.viewportEndOffset
            val vpCenter = (vpTop + vpBottom) * 0.5f
            layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val entry = uiState.entries.getOrNull(info.index) as? TimelineEntry.GridMedia ?: return@mapNotNull null
                if (!entry.item.isVideo) return@mapNotNull null
                val top = info.offset.y
                val bottom = top + info.size.height
                VisibleVideoCandidate(
                    mediaId = entry.item.id,
                    contentUri = entry.item.contentUri,
                    visibleFraction = computeVisibleFraction(top, bottom, vpTop, vpBottom),
                    distanceFromCenterPx = distanceToViewportCenter(top, bottom, vpCenter),
                    mimeType = entry.item.mimeType,
                    width = entry.item.width,
                    height = entry.item.height,
                )
            }
        } else {
            val layoutInfo = listState.layoutInfo
            val vpTop = layoutInfo.viewportStartOffset
            val vpBottom = layoutInfo.viewportEndOffset
            val vpCenter = (vpTop + vpBottom) * 0.5f
            buildList {
                layoutInfo.visibleItemsInfo.forEach { info ->
                    val entry = uiState.entries.getOrNull(info.index) as? TimelineEntry.MosaicRow ?: return@forEach
                    val top = info.offset
                    val bottom = top + info.size
                    val fraction = computeVisibleFraction(top, bottom, vpTop, vpBottom)
                    val dist = distanceToViewportCenter(top, bottom, vpCenter)
                    entry.tiles.forEach { tile ->
                        if (tile.item.isVideo) {
                            add(
                                VisibleVideoCandidate(
                                    mediaId = tile.item.id,
                                    contentUri = tile.item.contentUri,
                                    visibleFraction = fraction,
                                    distanceFromCenterPx = dist,
                                    mimeType = tile.item.mimeType,
                                    width = tile.item.width,
                                    height = tile.item.height,
                                ),
                            )
                        }
                    }
                }
            }
        }
        videoPreviewPool.syncActiveVideos(
            VideoPreviewSelector.selectActiveVideos(
                candidates = candidates,
                maxConcurrent = videoPreviewPool.maxConcurrent,
                excludedIds = videoPreviewPool.failedIds,
            ),
        )
    }

    // Gate animateItem placement tracking strictly to item count shrinks (deletes),
    // eliminating LazyLayoutItemAnimation bookkeeping on every recycled tile during fast flings!
    var lastEntryCount by remember { mutableStateOf(uiState.entries.size) }
    var animatePlacement by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.entries.size) {
        if (uiState.entries.size < lastEntryCount && !isCurrentlyScrolling) {
            animatePlacement = true
            delay(520L)
            animatePlacement = false
        }
        lastEntryCount = uiState.entries.size
    }

    val scrollFractionState = remember(uiState.layoutMode, uiState.entries.size) {
        derivedStateOf {
            val total = uiState.entries.size
            if (total <= 1) return@derivedStateOf 0f
            val first = if (uiState.layoutMode == TimelineLayoutMode.GRID) {
                gridState.firstVisibleItemIndex
            } else {
                listState.firstVisibleItemIndex
            }
            val visibleCount = if (uiState.layoutMode == TimelineLayoutMode.GRID) {
                gridState.layoutInfo.visibleItemsInfo.size
            } else {
                listState.layoutInfo.visibleItemsInfo.size
            }
            val maxFirst = (total - visibleCount).coerceAtLeast(1)
            (first.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> containerBounds = coords.boundsInRoot() }
            // Pinch-to-reflow detector using Initial pass only when 2+ pointers are down
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var cumulativeZoom = 1f
                    var committed = false
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        var pressedCount = 0
                        val changes = event.changes
                        for (i in changes.indices) {
                            if (changes[i].pressed) pressedCount++
                        }
                        if (pressedCount == 0) {
                            if (pinchVisualScale != 1f) pinchVisualScale = 1f
                            break
                        }
                        if (pressedCount >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom != 1f && !committed) {
                                cumulativeZoom *= zoom
                                pinchVisualScale = cumulativeZoom.coerceIn(0.84f, 1.18f)
                                val nextTier = TimelineColumns.nextDensity(latestColumnCount, cumulativeZoom)
                                if (nextTier != latestColumnCount) {
                                    committed = true
                                    pinchVisualScale = 1f
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSetColumns(nextTier)
                                }
                                for (i in changes.indices) changes[i].consume()
                            }
                        } else if (pinchVisualScale != 1f) {
                            pinchVisualScale = 1f
                        }
                    }
                }
            }
            // Drag-to-range-select gesture once active via long-press
            .pointerInput(dragSelectActive) {
                if (!dragSelectActive) return@pointerInput
                try {
                    awaitEachGesture {
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            if (event.changes.none { it.pressed }) {
                                for (i in event.changes.indices) event.changes[i].consume()
                                dragSelectActive = false
                                latestOnDragSelectActiveChange(false)
                                break
                            }
                            val change = event.changes.firstOrNull { it.pressed } ?: break
                            val rootPos = Offset(
                                x = containerBounds.left + change.position.x,
                                y = containerBounds.top + change.position.y,
                            )
                            dragPointerRootY = rootPos.y
                            val hitIndex = findTileIndexAt(tileCoords, rootPos)
                            if (hitIndex != null && dragAnchorIndex >= 0) {
                                latestOnRangeSelection(dragAnchorIndex, hitIndex, dragBaseSelection, dragSelectMode)
                            }
                            change.consume()
                        }
                    }
                } finally {
                    if (dragSelectActive) {
                        dragSelectActive = false
                        latestOnDragSelectActiveChange(false)
                    }
                }
            },
    ) {
        val bottomDockClearance = bottomContentPadding
        val contentModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = animatedPinchScale
                scaleY = animatedPinchScale
            }

        val latestIsSelectionMode by rememberUpdatedState(uiState.isSelectionMode)
        val latestOnItemClick by rememberUpdatedState(onItemClick)
        val latestOnToggleSelection by rememberUpdatedState(onToggleSelection)
        val latestOnTileCoordsUpdated by rememberUpdatedState(onTileCoordsUpdated)

        val startDragSelection = remember {
            { item: MediaItem, flatIndex: Int ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val alreadySelected = item.id in latestSelectedIds
                dragSelectMode = !alreadySelected
                dragBaseSelection = latestSelectedIds
                dragAnchorIndex = flatIndex
                dragSelectActive = true
                latestOnDragSelectActiveChange(true)
                latestOnRangeSelection(flatIndex, flatIndex, latestSelectedIds, dragSelectMode)
            }
        }

        val handleTileClick = remember {
            { item: MediaItem, flatIndex: Int ->
                if (latestIsSelectionMode) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestOnToggleSelection(item.id)
                } else {
                    latestOnItemClick(item, flatIndex)
                }
            }
        }

        if (uiState.layoutMode == TimelineLayoutMode.GRID) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(uiState.columnCount),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(top = topContentPadding, bottom = bottomDockClearance),
                modifier = contentModifier.dampedRubberBandOverscroll(),
            ) {
                items(
                    count = uiState.entries.size,
                    key = { index -> uiState.entries[index].stableKey },
                    contentType = { index ->
                        when (val entry = uiState.entries[index]) {
                            is TimelineEntry.Header -> "header"
                            is TimelineEntry.GridMedia -> if (entry.item.isVideo) "video" else "image"
                            is TimelineEntry.MosaicRow -> "mosaic"
                        }
                    },
                    span = { index ->
                        when (uiState.entries[index]) {
                            is TimelineEntry.Header -> GridItemSpan(maxLineSpan)
                            else -> GridItemSpan(1)
                        }
                    },
                ) { index ->
                    when (val entry = uiState.entries[index]) {
                        is TimelineEntry.Header -> {
                            DateSectionHeader(
                                label = entry.header.label,
                                count = entry.header.itemCount,
                                itemIds = entry.header.itemIds,
                                selectedIds = uiState.selectedIds,
                                showSelectAll = uiState.isSelectionMode,
                                onToggleSelectGroup = { onToggleGroupSelection(entry.header.itemIds) },
                            )
                        }
                        is TimelineEntry.GridMedia -> {
                            val selected = entry.item.id in uiState.selectedIds
                            val previewSlot = if (entry.item.isVideo) videoPreviewPool.activeSlots[entry.item.id] else null
                            MediaGridTile(
                                item = entry.item,
                                thumbnailPx = thumbnailPx,
                                selected = selected,
                                showCheckBadge = uiState.isSelectionMode,
                                showDurationLabel = uiState.columnCount <= 4,
                                deferVideoDecode = entry.item.isVideo && isCurrentlyScrolling,
                                previewSlot = previewSlot,
                                onCoordsChanged = { coords ->
                                    if (tileCoords.size > 120) {
                                        tileCoords.entries.removeAll { !it.value.isAttached }
                                    }
                                    tileCoords[entry.flatIndex] = coords
                                    latestOnTileCoordsUpdated(entry.item.id, coords)
                                },
                                onClick = { handleTileClick(entry.item, entry.flatIndex) },
                                onLongClick = { startDragSelection(entry.item, entry.flatIndex) },
                                modifier = if (animatePlacement) {
                                    Modifier
                                        .aspectRatio(1f)
                                        .animateItem(
                                            fadeInSpec = null,
                                            placementSpec = GallerySprings.resolve(reducedMotion, RustTuning.SMOOTH.spec()),
                                            fadeOutSpec = GallerySprings.resolve(reducedMotion, RustTuning.SNAP.spec()),
                                        )
                                } else {
                                    Modifier.aspectRatio(1f)
                                },
                            )
                        }
                        is TimelineEntry.MosaicRow -> Unit
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(top = topContentPadding, bottom = bottomDockClearance),
                modifier = contentModifier.dampedRubberBandOverscroll(),
            ) {
                items(
                    count = uiState.entries.size,
                    key = { index -> uiState.entries[index].stableKey },
                    contentType = { index ->
                        when (uiState.entries[index]) {
                            is TimelineEntry.Header -> "header"
                            is TimelineEntry.MosaicRow -> "mosaic_row"
                            is TimelineEntry.GridMedia -> "grid_media"
                        }
                    },
                ) { index ->
                    when (val entry = uiState.entries[index]) {
                        is TimelineEntry.Header -> {
                            DateSectionHeader(
                                label = entry.header.label,
                                count = entry.header.itemCount,
                                itemIds = entry.header.itemIds,
                                selectedIds = uiState.selectedIds,
                                showSelectAll = uiState.isSelectionMode,
                                onToggleSelectGroup = { onToggleGroupSelection(entry.header.itemIds) },
                            )
                        }
                        is TimelineEntry.MosaicRow -> {
                            val rowHeight = baseMosaicRowHeightDp * entry.heightFactor
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeight),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                entry.tiles.forEach { tile ->
                                    val selected = tile.item.id in uiState.selectedIds
                                    val previewSlot = if (tile.item.isVideo) videoPreviewPool.activeSlots[tile.item.id] else null
                                    MediaGridTile(
                                        item = tile.item,
                                        thumbnailPx = thumbnailPx,
                                        selected = selected,
                                        showCheckBadge = uiState.isSelectionMode,
                                        showDurationLabel = uiState.columnCount <= 4,
                                        deferVideoDecode = tile.item.isVideo && isCurrentlyScrolling,
                                        previewSlot = previewSlot,
                                        onCoordsChanged = { coords ->
                                            if (tileCoords.size > 120) {
                                                tileCoords.entries.removeAll { !it.value.isAttached }
                                            }
                                            tileCoords[tile.flatIndex] = coords
                                            latestOnTileCoordsUpdated(tile.item.id, coords)
                                        },
                                        onClick = { handleTileClick(tile.item, tile.flatIndex) },
                                        onLongClick = { startDragSelection(tile.item, tile.flatIndex) },
                                        modifier = Modifier
                                            .weight(tile.weight)
                                            .fillMaxHeight(),
                                    )
                                }
                            }
                        }
                        is TimelineEntry.GridMedia -> Unit
                    }
                }
            }
        }

        // Fast scrollbar with date pill (deferred state reads so grid does not recompose on scroll)
        FastScrollbar(
            scrollFractionProvider = { scrollFractionState.value },
            isScrollingProvider = { isScrollingState.value },
            totalItems = uiState.entries.size,
            pillLabelProvider = { fraction ->
                val list = latestEntries
                if (list.isEmpty()) "" else list[(fraction * (list.lastIndex)).toInt().coerceIn(0, list.lastIndex)].pillLabel
            },
            onScrubToFraction = { fraction ->
                val targetIndex = (fraction * (latestEntries.lastIndex).coerceAtLeast(0))
                    .toInt()
                    .coerceIn(0, latestEntries.lastIndex.coerceAtLeast(0))
                scope.launch {
                    if (uiState.layoutMode == TimelineLayoutMode.GRID) {
                        gridState.scrollToItem(targetIndex)
                    } else {
                        listState.scrollToItem(targetIndex)
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(bottom = 86.dp),
        )
    }
}

private fun findTileIndexAt(coordsMap: Map<Int, LayoutCoordinates>, point: Offset): Int? {
    for ((index, coords) in coordsMap) {
        if (coords.isAttached && coords.boundsInRoot().contains(point)) return index
    }
    return null
}

@Composable
private fun DateSectionHeader(
    label: String,
    count: Int,
    itemIds: List<Long> = emptyList(),
    selectedIds: Set<Long> = emptySet(),
    showSelectAll: Boolean = false,
    onToggleSelectGroup: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val allSelected = showSelectAll && selectedIds.isNotEmpty() && itemIds.isNotEmpty() && itemIds.all { it in selectedIds }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(1f)
            .heightIn(min = 48.dp)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.0f))
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showSelectAll && itemIds.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (allSelected) "Deselect" else "Select",
                style = MaterialTheme.typography.labelLarge,
                color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onToggleSelectGroup)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGridTile(
    item: MediaItem,
    thumbnailPx: Int,
    selected: Boolean,
    showCheckBadge: Boolean,
    showDurationLabel: Boolean,
    deferVideoDecode: Boolean = false,
    previewSlot: VideoPreviewSlot? = null,
    onCoordsChanged: (LayoutCoordinates) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val context = LocalContext.current

    // Zero coroutine collectors / Animatables on idle tiles during high-speed scrolling!
    val imageScale = if (showCheckBadge) {
        animateFloatAsState(
            targetValue = if (selected) 0.87f else 1f,
            animationSpec = GallerySprings.resolve(reducedMotion, GallerySprings.selectionScale()),
            label = "tile_select_scale",
        ).value
    } else {
        1f
    }
    val checkScale = if (showCheckBadge) {
        animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = GallerySprings.resolve(reducedMotion, GallerySprings.checkmarkPop()),
            label = "tile_check_scale",
        ).value
    } else {
        0f
    }
    val cornerDp = if (selected) 10.dp else 0.dp

    val cacheKey = remember(item.id, thumbnailPx) { "thumb_${item.id}_$thumbnailPx" }

    // During active fast fling, skip expensive MediaMetadataRetriever video frame extraction
    // for uncached videos so image decoder threads are NEVER starved (no blank photo tiles!).
    // Cached video frames still render instantaneously via MemoryCache.
    val imageRequest = remember(item.id, thumbnailPx, deferVideoDecode) {
        val builder = ImageRequest.Builder(context)
            .data(item.contentUri)
            .size(Size(thumbnailPx, thumbnailPx))
            .precision(Precision.INEXACT)
            .allowHardware(true)
            .crossfade(false)
            .memoryCacheKey(cacheKey)
        if (deferVideoDecode) {
            val isCached = SingletonImageLoader.get(context)
                .memoryCache
                ?.get(MemoryCache.Key(cacheKey)) != null
            if (!isCached) {
                builder.memoryCachePolicy(CachePolicy.READ_ONLY)
                    .diskCachePolicy(CachePolicy.DISABLED)
            }
        }
        builder.build()
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { coords -> onCoordsChanged(coords) }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = imageScale
                    scaleY = imageScale
                    if (cornerDp > 0.dp) {
                        shape = RoundedCornerShape(cornerDp)
                        clip = true
                    }
                },
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Keep Coil still frame underneath until ExoPlayer renders its first video frame
            if (previewSlot != null) {
                val frameReady = previewSlot.firstFrameReady.value
                val videoAlpha by animateFloatAsState(
                    targetValue = if (frameReady) 1f else 0f,
                    animationSpec = GallerySprings.resolve(reducedMotion, GallerySprings.standard()),
                    label = "video_preview_alpha",
                )
                AndroidView(
                    factory = { ctx ->
                        val textureView = TextureView(ctx).apply {
                            isClickable = false
                            isFocusable = false
                            clipToOutline = true
                            outlineProvider = ViewOutlineProvider.BOUNDS
                            previewSlot.attachTextureView(this)
                            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                                previewSlot.applyCenterCrop()
                            }
                        }
                        FrameLayout(ctx).apply {
                            isClickable = false
                            isFocusable = false
                            clipChildren = true
                            clipToPadding = true
                            clipToOutline = true
                            outlineProvider = ViewOutlineProvider.BOUNDS
                            addView(
                                textureView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                    update = { container ->
                        val textureView = container.getChildAt(0) as? TextureView
                        if (textureView != null) {
                            previewSlot.attachTextureView(textureView)
                        }
                    },
                    onRelease = { container ->
                        val textureView = container.getChildAt(0) as? TextureView
                        if (textureView != null) {
                            previewSlot.detachTextureView(textureView)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .graphicsLayer { alpha = videoAlpha },
                )
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GalleryPalette.SelectionScrim)
                        .padding(0.5.dp)
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(cornerDp)),
                )
            }
        }

        // Video duration badge
        if (item.isVideo && showDurationLabel) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp),
                shape = RoundedCornerShape(8.dp),
                color = GalleryPalette.BadgeScrim,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = GalleryIcons.PlayFilled,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = item.formattedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        } else if (item.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(GalleryPalette.BadgeScrim),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = GalleryIcons.PlayFilled,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(9.dp),
                )
            }
        }

        // Selection ring / checkmark pop-in with soft dark shadow + faint dark fill so it reads on white photos
        if (showCheckBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .border(1.dp, Color.Black.copy(alpha = 0.34f), CircleShape)
                    .padding(1.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.30f))
                    .border(1.8.dp, Color.White.copy(alpha = 0.96f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (checkScale > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = GalleryIcons.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartialAccessBanner(
    onManageAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val glassSurface = RustGlassSurface.glass(if (isDark) 1f else 0f)
    androidx.compose.runtime.CompositionLocalProvider(LocalSurface provides glassSurface) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .rustGlass(CapsuleSquircle, GlassMaterial.REGULAR, isDark = isDark)
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Showing selected photos & videos",
                style = MaterialTheme.typography.labelMedium,
                color = glassSurface.textColor,
                modifier = Modifier.weight(1f),
            )
            RustGlassButton(
                label = "Manage",
                kind = RustButtonKind.Plain,
                size = RustButtonSize.Small,
                onClick = onManageAccess,
            )
        }
    }
}

@Composable
private fun PermissionOnboardingView(
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val glassSurface = RustGlassSurface.glass(if (isDark) 1f else 0f)
    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        // rust-glass `Panel` (corner = 28dp, THICK material)
        androidx.compose.runtime.CompositionLocalProvider(LocalSurface provides glassSurface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .rustGlass(squircle(28.dp), GlassMaterial.THICK, isDark = isDark, elevationOverride = 18.dp)
                    .padding(horizontal = 26.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(squircle(18.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = GalleryIcons.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Your library, on device",
                    style = MaterialTheme.typography.headlineMedium,
                    color = glassSurface.textColor,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Gallery reads your photos and videos locally with zero uploads or tracking. Allow access to build your timeline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glassSurface.secondaryColor,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(24.dp))
                RustGlassButton(
                    label = "Allow access",
                    kind = RustButtonKind.Prominent,
                    size = RustButtonSize.Large,
                    onClick = onRequestPermissions,
                )
            }
        }
    }
}

@Composable
private fun EmptyTimelineView(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}
