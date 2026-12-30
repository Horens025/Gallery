package com.gallery.app.feature.viewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.exifinterface.media.ExifInterface
import coil3.SingletonImageLoader
import coil3.size.Precision
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Size
import com.gallery.app.core.designsystem.CapsuleSquircle
import com.gallery.app.core.designsystem.GalleryPalette
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalRustGlassSettings
import com.gallery.app.core.designsystem.LocalSurface
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.designsystem.squircle
import com.gallery.app.core.icons.GalleryIcons
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.galleryScaleFeedback
import com.gallery.app.core.ui.RustGlassSlider
import com.gallery.app.data.mediastore.MediaDetails
import com.gallery.app.data.mediastore.MediaStoreOps
import com.gallery.app.domain.model.MediaItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    items: List<MediaItem>,
    initialIndex: Int,
    sourceBoundsProvider: (Long) -> Rect?,
    onActiveItemChanged: (MediaItem, Int) -> Unit,
    onDismissFinished: () -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onShare: (MediaItem) -> Unit,
    onDelete: (MediaItem) -> Unit,
    onEdit: (MediaItem) -> Unit,
    thumbnailPxHint: Int = 0,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onDismissFinished() }
        return
    }

    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var chromeVisible by remember { mutableStateOf(true) }
    var showDetails by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<MediaDetails?>(null) }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isDismissing by remember { mutableStateOf(false) }

    // 0f = sitting inside source thumbnail bounds, 1f = full-screen open
    val transitionProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val dragOffsetX = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var backGestureProgress by remember { mutableFloatStateOf(0f) }
    var openAnimationSettled by remember { mutableStateOf(reducedMotion) }

    val currentIndex = pagerState.currentPage.coerceIn(0, items.lastIndex)
    val currentItem = items[currentIndex]
    val latestCurrentItem by rememberUpdatedState(currentItem)
    val latestSourceBoundsProvider by rememberUpdatedState(sourceBoundsProvider)
    val latestContainerSize by rememberUpdatedState(containerSize)

    val activeSourceRect = remember(currentItem.id, containerSize) {
        sourceBoundsProvider(currentItem.id)
    }

    LaunchedEffect(currentIndex, currentItem.id) {
        currentZoom = 1f
        onActiveItemChanged(currentItem, currentIndex)
    }

    // Prefetch adjacent pages at screen-capped 2048px so swiping multi-MB photos is instant
    LaunchedEffect(openAnimationSettled, currentIndex, items) {
        if (!openAnimationSettled) return@LaunchedEffect
        val loader = SingletonImageLoader.get(context)
        listOf(currentIndex - 1, currentIndex + 1).forEach { adjIdx ->
            val adj = items.getOrNull(adjIdx) ?: return@forEach
            if (!adj.isVideo) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(adj.contentUri)
                        .size(Size(2048, 2048))
                        .precision(Precision.INEXACT)
                        .allowHardware(true)
                        .memoryCacheKey("viewer_base_${adj.id}")
                        .build(),
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.94f,
                    stiffness = 680f,
                    visibilityThreshold = 0.005f,
                ),
            )
            openAnimationSettled = true
        }
    }

    LaunchedEffect(showDetails, currentItem.id) {
        if (showDetails) {
            details = MediaStoreOps.readDetails(context, currentItem)
        }
    }

    fun triggerDismiss() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            if (reducedMotion) {
                onDismissFinished()
            } else {
                val closeSpec = androidx.compose.animation.core.spring<Float>(
                    dampingRatio = 1f,
                    stiffness = 850f,
                    visibilityThreshold = 0.005f,
                )
                launch { dragOffsetX.animateTo(0f, closeSpec) }
                launch { dragOffsetY.animateTo(0f, closeSpec) }
                transitionProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = closeSpec,
                )
                onDismissFinished()
            }
        }
    }

    // Predictive Back gesture support synced to finger progress
    PredictiveBackHandler(enabled = !showDetails && !isDismissing) { progress ->
        try {
            progress.collect { backEvent ->
                backGestureProgress = backEvent.progress
            }
            backGestureProgress = 0f
            triggerDismiss()
        } catch (_: CancellationException) {
            backGestureProgress = 0f
        }
    }

    val chromeReady by remember {
        androidx.compose.runtime.derivedStateOf {
            openAnimationSettled && (dragOffsetY.value / 520f) < 0.06f
        }
    }

    // Defer animation-value reads into drawBehind / graphicsLayer so ViewerScreen & HorizontalPager
    // do NOT recompose on every frame during open/close/drag/predictive-back springs!
    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it },
    ) {
        // Scrim backdrop (reads animated progress strictly in draw phase)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dragFraction = (dragOffsetY.value / 520f).coerceIn(0f, 1f)
                    val openFactor = transitionProgress.value.coerceIn(0f, 1f)
                    val alpha = (openFactor * (1f - dragFraction * 0.85f) * (1f - backGestureProgress * 0.7f))
                        .coerceIn(0f, 1f)
                    drawRect(Color.Black.copy(alpha = alpha))
                },
        )

        // Transformable shared-element + swipe-down-to-dismiss content host (GPU layer only)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val openFactor = transitionProgress.value.coerceIn(0f, 1f)
                    val dragFraction = (dragOffsetY.value / 520f).coerceIn(0f, 1f)
                    val curSize = latestContainerSize
                    val screenW = curSize.width.toFloat().coerceAtLeast(1f)
                    val screenH = curSize.height.toFloat().coerceAtLeast(1f)
                    val sourceScale = if (activeSourceRect != null && curSize.width > 0) {
                        maxOf(activeSourceRect.width / screenW, activeSourceRect.height / screenH).coerceIn(0.08f, 1f)
                    } else {
                        0.72f
                    }
                    val sourceCenterOffset = if (activeSourceRect != null && curSize.width > 0) {
                        Offset(
                            x = activeSourceRect.center.x - screenW / 2f,
                            y = activeSourceRect.center.y - screenH / 2f,
                        )
                    } else {
                        Offset.Zero
                    }
                    val morphScale = lerp(sourceScale, 1f, openFactor)
                    val dragScale = lerp(1f, 0.62f, dragFraction)
                    val backScale = lerp(1f, 0.84f, backGestureProgress)
                    val totalScale = morphScale * dragScale * backScale
                    val tx = lerp(sourceCenterOffset.x, 0f, openFactor) + dragOffsetX.value
                    val ty = lerp(sourceCenterOffset.y, 0f, openFactor) + dragOffsetY.value

                    // Animate strictly with GPU scale/translation/alpha — dissolve smoothly into tile on close
                    scaleX = totalScale
                    scaleY = totalScale
                    translationX = tx
                    translationY = ty
                    alpha = (openFactor / 0.35f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin.Center
                }
                .pointerInput(currentZoom, isDismissing) {
                    if (isDismissing) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var isVerticalDismiss = false
                        var totalDy = 0f
                        var totalDx = 0f
                        var lastEventTime = down.uptimeMillis
                        var velocityY = 0f

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                if (isVerticalDismiss) {
                                    if (dragOffsetY.value > 180f || velocityY > 0.9f) {
                                        triggerDismiss()
                                    } else {
                                        scope.launch {
                                            launch { dragOffsetX.animateTo(0f, GallerySprings.dismissSettle()) }
                                            launch { dragOffsetY.animateTo(0f, GallerySprings.dismissSettle()) }
                                        }
                                    }
                                }
                                break
                            }
                            if (pressed.size > 1 || currentZoom > 1.03f) {
                                if (isVerticalDismiss) {
                                    isVerticalDismiss = false
                                    scope.launch {
                                        launch { dragOffsetX.animateTo(0f, GallerySprings.dismissSettle()) }
                                        launch { dragOffsetY.animateTo(0f, GallerySprings.dismissSettle()) }
                                    }
                                }
                                continue
                            }

                            val change = pressed.first()
                            val delta = change.position - change.previousPosition
                            val dt = (change.uptimeMillis - lastEventTime).coerceAtLeast(1L)
                            lastEventTime = change.uptimeMillis

                            if (!isVerticalDismiss) {
                                totalDx += delta.x
                                totalDy += delta.y
                                if (totalDy > 18f && abs(totalDy) > abs(totalDx) * 1.25f) {
                                    isVerticalDismiss = true
                                    chromeVisible = false
                                }
                            }

                            if (isVerticalDismiss) {
                                velocityY = delta.y / dt.toFloat()
                                scope.launch {
                                    dragOffsetX.snapTo(dragOffsetX.value + delta.x * 0.72f)
                                    dragOffsetY.snapTo((dragOffsetY.value + delta.y).coerceAtLeast(-40f))
                                }
                                change.consume()
                            }
                        }
                    }
                },
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = currentZoom <= 1.03f && dragOffsetY.value < 12f,
                key = { idx -> items[idx].id },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageItem = items[page]
                val isSettledActive = pagerState.settledPage == page
                if (pageItem.isVideo) {
                    VideoViewerPage(
                        item = pageItem,
                        isActive = isSettledActive && !isDismissing,
                        controlsVisible = chromeVisible && chromeReady,
                        onToggleChrome = { chromeVisible = !chromeVisible },
                    )
                } else {
                    ZoomablePhotoPage(
                        item = pageItem,
                        isActive = isSettledActive,
                        allowFullResDecode = openAnimationSettled,
                        thumbnailPxHint = thumbnailPxHint,
                        onZoomChanged = { z -> if (page == currentIndex) currentZoom = z },
                        onTap = { chromeVisible = !chromeVisible },
                    )
                }
            }
        }

        // Soft top gradient so status bar icons & header stay readable over bright photos
        AnimatedVisibility(
            visible = chromeVisible && chromeReady && !isDismissing,
            enter = fadeIn(GallerySprings.standard()),
            exit = fadeOut(GallerySprings.standard()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.62f),
                                Color.Black.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

        // Soft bottom gradient behind floating bar
        AnimatedVisibility(
            visible = chromeVisible && chromeReady && !isDismissing,
            enter = fadeIn(GallerySprings.standard()),
            exit = fadeOut(GallerySprings.standard()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.68f),
                            ),
                        ),
                    ),
            )
        }

        // Liquid-glass top chrome bar (Back & Info match 44dp three-dot button size)
        AnimatedVisibility(
            visible = chromeVisible && chromeReady && !isDismissing,
            enter = fadeIn(GallerySprings.standard()),
            exit = fadeOut(GallerySprings.standard()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val viewerGlassSurface = RustGlassSurface.glass(1f)
            CompositionLocalProvider(LocalSurface provides viewerGlassSurface) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .height(44.dp)
                            .rustGlass(CapsuleSquircle, material = GlassMaterial.REGULAR, isDark = true)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ViewerGlassIconButton(
                            icon = GalleryIcons.ArrowBack,
                            contentDescription = "Back",
                            onClick = { triggerDismiss() },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.padding(end = 12.dp)) {
                            Text(
                                text = currentItem.bucketName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = remember(currentItem.effectiveDateMs) {
                                    DateFormat.format("MMM d, yyyy  •  h:mm a", Date(currentItem.effectiveDateMs)).toString()
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .rustGlass(CircleShape, material = GlassMaterial.REGULAR, isDark = true),
                        contentAlignment = Alignment.Center,
                    ) {
                        ViewerGlassIconButton(
                            icon = GalleryIcons.Info,
                            contentDescription = "Details",
                            onClick = { showDetails = true },
                        )
                    }
                }
            }
        }

        // Liquid-glass bottom floating bar matching FloatingDock (62dp, CapsuleSquircle, icons above labels)
        AnimatedVisibility(
            visible = chromeVisible && chromeReady && !isDismissing,
            enter = fadeIn(GallerySprings.standard()),
            exit = fadeOut(GallerySprings.standard()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        ) {
            val viewerGlassSurface = RustGlassSurface.glass(1f)
            val accent = LocalRustGlassSettings.current.accent
            CompositionLocalProvider(LocalSurface provides viewerGlassSurface) {
                Row(
                    modifier = Modifier
                        .width(if (currentItem.isVideo) 220.dp else 264.dp)
                        .height(62.dp)
                        .rustGlass(
                            shape = CapsuleSquircle,
                            material = GlassMaterial.REGULAR,
                            isDark = true,
                            elevationOverride = 16.dp,
                        )
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerActionButton(
                        icon = if (currentItem.isFavorite) GalleryIcons.FavoriteFilled else GalleryIcons.FavoriteBorder,
                        label = "Favourite",
                        tint = if (currentItem.isFavorite) accent else Color.White,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleFavorite(currentItem)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (!currentItem.isVideo) {
                        ViewerActionButton(
                            icon = GalleryIcons.Edit,
                            label = "Edit",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onEdit(currentItem)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ViewerActionButton(
                        icon = GalleryIcons.Share,
                        label = "Share",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShare(currentItem)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ViewerActionButton(
                        icon = GalleryIcons.Delete,
                        label = "Delete",
                        tint = Color(0xFFFF453A),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDelete(currentItem)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showDetails) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDetails = false },
            sheetState = sheetState,
            containerColor = GalleryPalette.DarkOpaqueSheet,
            contentColor = Color.White,
            shape = squircle(30.dp),
        ) {
            DetailsSheetContent(details = details)
        }
    }
}

@Composable
private fun ZoomablePhotoPage(
    item: MediaItem,
    isActive: Boolean,
    allowFullResDecode: Boolean,
    thumbnailPxHint: Int,
    onZoomChanged: (Float) -> Unit,
    onTap: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    var size by remember { mutableStateOf(IntSize.Zero) }

    val scale = remember(item.id) { Animatable(1f) }
    val offsetX = remember(item.id) { Animatable(0f) }
    val offsetY = remember(item.id) { Animatable(0f) }

    LaunchedEffect(isActive) {
        if (!isActive && scale.value != 1f) {
            scale.snapTo(1f)
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
            onZoomChanged(1f)
        }
    }

    LaunchedEffect(scale.value) {
        onZoomChanged(scale.value)
    }

    val placeholderKey = remember(item.id, thumbnailPxHint) {
        if (thumbnailPxHint > 0) "thumb_${item.id}_$thumbnailPxHint" else null
    }
    // Single unified screen-capped 2048px request with instant thumbnail placeholder:
    // eliminates the 2-step "small thumbnail -> snap to full image" jump on open.
    val imageRequest = remember(item.id, item.contentUri, placeholderKey) {
        ImageRequest.Builder(context)
            .data(item.contentUri)
            .apply {
                if (placeholderKey != null) {
                    placeholderMemoryCacheKey(placeholderKey)
                }
            }
            .size(Size(2048, 2048))
            .precision(Precision.INEXACT)
            .memoryCacheKey("viewer_base_${item.id}")
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    var regionTile by remember(item.id) { mutableStateOf<DecodedRegionTile?>(null) }
    LaunchedEffect(item.id, isActive, allowFullResDecode, scale.value, offsetX.value, offsetY.value, size) {
        if (!isActive || !allowFullResDecode || size.width <= 0 || size.height <= 0 || scale.value <= 1.35f) {
            if (scale.value <= 1.1f) regionTile = null
            return@LaunchedEffect
        }
        delay(120L)
        val curScale = scale.value
        val curOx = offsetX.value
        val curOy = offsetY.value
        val decoded = withContext(Dispatchers.IO) {
            decodeVisibleRegionTile(
                context = context,
                contentUri = item.contentUri,
                containerW = size.width.toFloat(),
                containerH = size.height.toFloat(),
                mediaW = item.width,
                mediaH = item.height,
                scale = curScale,
                offsetX = curOx,
                offsetY = curOy,
            )
        }
        regionTile = decoded
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size = it }
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        scope.launch {
                            val target = if (scale.value > 1.2f) 1f else 2.6f
                            if (target == 1f) {
                                launch { scale.animateTo(1f, GallerySprings.resolve(reducedMotion, GallerySprings.sharedBounds())) }
                                launch { offsetX.animateTo(0f, GallerySprings.resolve(reducedMotion, GallerySprings.sharedBounds())) }
                                launch { offsetY.animateTo(0f, GallerySprings.resolve(reducedMotion, GallerySprings.sharedBounds())) }
                            } else {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxTx = (size.width * (target - 1f)) / 2f
                                val maxTy = (size.height * (target - 1f)) / 2f
                                val tx = ((cx - tap.x) * (target - 1f)).coerceIn(-maxTx, maxTx)
                                val ty = ((cy - tap.y) * (target - 1f)).coerceIn(-maxTy, maxTy)
                                launch { scale.animateTo(target, GallerySprings.resolve(reducedMotion, GallerySprings.sharedBounds())) }
                                launch { offsetX.animateTo(tx, GallerySprings.resolve(reducedMotion, GallerySprings.sharedBounds())) }
                                launch { offsetY.animateTo(ty, GallerySprings.resolve(reducedMotion, GallerySprings.sharedBounds())) }
                            }
                        }
                    },
                )
            }
            .pointerInput(item.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount == 0) break

                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val zoomingNow = pressedCount >= 2 && abs(zoomChange - 1f) > 0.004f
                        val panningZoomed = scale.value > 1.03f && panChange != Offset.Zero

                        if (zoomingNow || panningZoomed) {
                            val newScale = (scale.value * zoomChange).coerceIn(1f, 5f)
                            val maxX = (size.width * (newScale - 1f)) / 2f
                            val maxY = (size.height * (newScale - 1f)) / 2f
                            val newX = (offsetX.value + panChange.x).coerceIn(-maxX, maxX)
                            val newY = (offsetY.value + panChange.y).coerceIn(-maxY, maxY)
                            scope.launch {
                                scale.snapTo(newScale)
                                offsetX.snapTo(if (newScale <= 1.01f) 0f else newX)
                                offsetY.snapTo(if (newScale <= 1.01f) 0f else newY)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = item.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationX = offsetX.value
                    translationY = offsetY.value
                },
        )
        regionTile?.let { tile ->
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        translationX = offsetX.value
                        translationY = offsetY.value
                    },
            ) {
                drawImage(
                    image = tile.bitmap,
                    dstOffset = IntOffset(tile.dstLeftPx, tile.dstTopPx),
                    dstSize = IntSize(tile.dstWidthPx, tile.dstHeightPx),
                )
            }
        }
    }
}

@Composable
private fun VideoViewerPage(
    item: MediaItem,
    isActive: Boolean,
    controlsVisible: Boolean,
    onToggleChrome: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    if (!isActive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleChrome,
                ),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = item.contentUri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .rustGlass(CircleShape, material = GlassMaterial.REGULAR, isDark = true, tintOverride = LocalRustGlassSettings.current.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = GalleryIcons.PlayFilled,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        return
    }

    val player = remember(item.contentUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(item.contentUri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }

    var isPlaying by remember(player) { mutableStateOf(true) }
    var isMuted by remember(player) { mutableStateOf(false) }
    var positionMs by remember(player) { mutableLongStateOf(0L) }
    var durationMs by remember(player) { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var isScrubbing by remember(player) { mutableStateOf(false) }

    DisposableEffect(player, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (player.duration > 0L) durationMs = player.duration
            }
        }
        player.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player, isPlaying, isScrubbing) {
        while (isPlaying && !isScrubbing) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0L) durationMs = player.duration
            delay(200L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleChrome,
            ),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = player
                }
            },
            update = { view -> view.player = player },
            modifier = Modifier.fillMaxSize(),
        )

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(GallerySprings.standard()),
            exit = fadeOut(GallerySprings.standard()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, bottom = 92.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .rustGlass(CapsuleSquircle, material = GlassMaterial.REGULAR, isDark = true)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ViewerGlassIconButton(
                    icon = if (isPlaying) GalleryIcons.PauseFilled else GalleryIcons.PlayFilled,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    onClick = {
                        if (player.isPlaying) player.pause() else player.play()
                    },
                )
                Text(
                    text = formatTimeMs(positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.width(38.dp),
                )
                androidx.compose.runtime.CompositionLocalProvider(
                    com.gallery.app.core.designsystem.LocalSurface provides com.gallery.app.core.designsystem.RustGlassSurface.glass(1f),
                ) {
                    RustGlassSlider(
                        value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            isScrubbing = true
                            positionMs = (frac * durationMs).toLong()
                        },
                        onValueChangeFinished = {
                            player.seekTo(positionMs)
                            isScrubbing = false
                        },
                        tint = GalleryPalette.Blue,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = formatTimeMs(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.width(38.dp),
                )
                ViewerGlassIconButton(
                    icon = if (isMuted) GalleryIcons.VolumeOff else GalleryIcons.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    onClick = {
                        isMuted = !isMuted
                        player.volume = if (isMuted) 0f else 1f
                    },
                )
            }
        }
    }
}

@Composable
private fun ViewerGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 0.94f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ViewerActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(CapsuleSquircle)
            .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 0.94f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailsSheetContent(details: MediaDetails?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
            .padding(bottom = 26.dp),
    ) {
        Text(
            text = details?.displayName ?: "Loading details…",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (details != null) {
            Text(
                text = details.dateTakenFormatted,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(14.dp))

            DetailRow(
                label = "Dimensions",
                value = listOfNotNull(details.resolution, details.megapixels, details.durationFormatted).joinToString("  •  "),
            )
            DetailRow(label = "Size", value = "${details.formattedSize}  •  ${details.mimeType}")
            DetailRow(label = "Folder", value = details.relativePath)
            details.camera?.let { DetailRow(label = "Camera", value = it) }
            details.exposureSummary?.let { DetailRow(label = "Exposure", value = it) }
            details.location?.let { DetailRow(label = "Location", value = it) }
        } else {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.56f),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
        )
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun lerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

private data class DecodedRegionTile(
    val bitmap: ImageBitmap,
    val dstLeftPx: Int,
    val dstTopPx: Int,
    val dstWidthPx: Int,
    val dstHeightPx: Int,
)

private fun decodeVisibleRegionTile(
    context: android.content.Context,
    contentUri: String,
    containerW: Float,
    containerH: Float,
    mediaW: Int,
    mediaH: Int,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
): DecodedRegionTile? {
    return try {
        val uri = Uri.parse(contentUri)
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val decoder = context.contentResolver.openInputStream(uri)?.use { stream ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(stream)
            } else {
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(stream, false)
            }
        } ?: return null

        try {
            val rawW = decoder.width
            val rawH = decoder.height
            if (rawW <= 0 || rawH <= 0) return null

            val rotated90 = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE
            val dispW = if (mediaW > 0 && mediaH > 0) mediaW.toFloat() else (if (rotated90) rawH else rawW).toFloat()
            val dispH = if (mediaW > 0 && mediaH > 0) mediaH.toFloat() else (if (rotated90) rawW else rawH).toFloat()

            // Base fitted rect inside container at scale=1
            val fitScale = minOf(containerW / dispW, containerH / dispH)
            val baseW = dispW * fitScale
            val baseH = dispH * fitScale
            val baseLeft = (containerW - baseW) * 0.5f
            val baseTop = (containerH - baseH) * 0.5f

            // Map screen [0..containerW, 0..containerH] back into pre-transform coordinates
            val cx = containerW * 0.5f
            val cy = containerH * 0.5f
            val visLeft = ((0f - cx - offsetX) / scale + cx).coerceIn(baseLeft, baseLeft + baseW)
            val visTop = ((0f - cy - offsetY) / scale + cy).coerceIn(baseTop, baseTop + baseH)
            val visRight = ((containerW - cx - offsetX) / scale + cx).coerceIn(baseLeft, baseLeft + baseW)
            val visBottom = ((containerH - cy - offsetY) / scale + cy).coerceIn(baseTop, baseTop + baseH)

            if (visRight - visLeft < 4f || visBottom - visTop < 4f) return null

            // Normalized [0..1] in displayed orientation
            val nL = ((visLeft - baseLeft) / baseW).coerceIn(0f, 1f)
            val nT = ((visTop - baseTop) / baseH).coerceIn(0f, 1f)
            val nR = ((visRight - baseLeft) / baseW).coerceIn(0f, 1f)
            val nB = ((visBottom - baseTop) / baseH).coerceIn(0f, 1f)

            // Map normalized display rect to raw decoder rect
            val rawRect = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> android.graphics.Rect(
                    (nT * rawW).toInt(),
                    ((1f - nR) * rawH).toInt(),
                    (nB * rawW).toInt(),
                    ((1f - nL) * rawH).toInt(),
                )
                ExifInterface.ORIENTATION_ROTATE_180 -> android.graphics.Rect(
                    ((1f - nR) * rawW).toInt(),
                    ((1f - nB) * rawH).toInt(),
                    ((1f - nL) * rawW).toInt(),
                    ((1f - nT) * rawH).toInt(),
                )
                ExifInterface.ORIENTATION_ROTATE_270 -> android.graphics.Rect(
                    ((1f - nB) * rawW).toInt(),
                    (nL * rawH).toInt(),
                    ((1f - nT) * rawW).toInt(),
                    (nR * rawH).toInt(),
                )
                else -> android.graphics.Rect(
                    (nL * rawW).toInt(),
                    (nT * rawH).toInt(),
                    (nR * rawW).toInt(),
                    (nB * rawH).toInt(),
                )
            }
            rawRect.left = rawRect.left.coerceIn(0, rawW - 1)
            rawRect.top = rawRect.top.coerceIn(0, rawH - 1)
            rawRect.right = rawRect.right.coerceIn(rawRect.left + 1, rawW)
            rawRect.bottom = rawRect.bottom.coerceIn(rawRect.top + 1, rawH)

            val maxRegionDim = maxOf(rawRect.width(), rawRect.height())
            var sampleSize = 1
            while (maxRegionDim / sampleSize > 2048) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBmp = decoder.decodeRegion(rawRect, opts) ?: return null
            val finalBmp = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(rawBmp, 90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(rawBmp, 180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(rawBmp, 270f)
                else -> rawBmp
            }
            DecodedRegionTile(
                bitmap = finalBmp.asImageBitmap(),
                dstLeftPx = visLeft.roundToInt(),
                dstTopPx = visTop.roundToInt(),
                dstWidthPx = (visRight - visLeft).roundToInt().coerceAtLeast(1),
                dstHeightPx = (visBottom - visTop).roundToInt().coerceAtLeast(1),
            )
        } finally {
            decoder.recycle()
        }
    } catch (_: Throwable) {
        null
    }
}

private fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
    val m = Matrix().apply { postRotate(degrees) }
    val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    if (out !== src) src.recycle()
    return out
}
