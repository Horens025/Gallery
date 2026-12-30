package com.gallery.app.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.gallery.app.core.designsystem.CapsuleSquircle
import com.gallery.app.core.designsystem.GalleryPalette
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalIsDarkTheme
import com.gallery.app.core.designsystem.LocalRustGlassSettings
import com.gallery.app.core.designsystem.RefractiveGlassSurface
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.designsystem.squircle
import com.gallery.app.core.icons.GalleryIcons
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.RustTuning
import com.gallery.app.core.motion.galleryScaleFeedback
import com.gallery.app.core.motion.rememberPressGlowState
import com.gallery.app.core.motion.trackPressGlow
import com.gallery.app.domain.model.GalleryDestination
import kotlin.math.abs

/**
 * Exact rust-glass `TabBar` (widgets/tab_bar.rs & preview/segments.jpg):
 * - Floating `REGULAR` glass capsule (`62dp` tall)
 * - Draggable selection lifts into a clear `BLOB` lens with velocity stretch
 * - Resting selection pill uses exact `PILL = (0.083, 0.50)` shade
 * - Detached `62dp` circular Search button (`CIRCLE_GAP = 14dp`)
 * - Minimizes cleanly into a `48dp` round button with the active tab icon on scroll down
 */
@Composable
fun FloatingDock(
    selected: GalleryDestination,
    visible: Boolean,
    onSelect: (GalleryDestination) -> Unit,
    onSearchClick: (() -> Unit)? = null,
    pagerPositionProvider: (() -> Float)? = null,
    selectionMode: Boolean = false,
    allSelected: Boolean = false,
    onClearSelection: (() -> Unit)? = null,
    onShareSelected: (() -> Unit)? = null,
    onFavoriteSelected: (() -> Unit)? = null,
    onDeleteSelected: (() -> Unit)? = null,
    onSelectAllOrClear: (() -> Unit)? = null,
    onMoveSelected: (() -> Unit)? = null,
    onCopySelected: (() -> Unit)? = null,
    onDetailsSelected: (() -> Unit)? = null,
    canTriggerDelete: () -> Boolean = { true },
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val settings = LocalRustGlassSettings.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val surface = RustGlassSurface.glass(if (isDark) 1f else 0f)
    val effectiveVisible = visible || selectionMode
    var moreExpanded by remember { mutableStateOf(false) }

    val destinations = remember {
        listOf(
            DockTab(GalleryDestination.TIMELINE, GalleryIcons.Timeline),
            DockTab(GalleryDestination.COLLECTIONS, GalleryIcons.Collections),
            DockTab(GalleryDestination.STUDIO, GalleryIcons.Studio),
        )
    }

    val selectedIndex = destinations.indexOfFirst { it.destination == selected }.coerceAtLeast(0)
    val barHeight by animateDpAsState(
        targetValue = if (effectiveVisible) 62.dp else 48.dp,
        animationSpec = GallerySprings.resolve(reducedMotion, if (effectiveVisible) RustTuning.TAB_GROW.spec() else RustTuning.TAB_SHRINK.spec()),
        label = "tab_bar_h",
    )
    val barWidth by animateDpAsState(
        targetValue = if (effectiveVisible) 264.dp else 48.dp,
        animationSpec = GallerySprings.resolve(reducedMotion, if (effectiveVisible) RustTuning.TAB_GROW.spec() else RustTuning.TAB_SHRINK.spec()),
        label = "tab_bar_w",
    )
    val labelsAlpha by animateFloatAsState(
        targetValue = if (effectiveVisible) 1f else 0f,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.SNAP.spec()),
        label = "tab_labels_alpha",
    )

    // Draggable blob state
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    val glowState = rememberPressGlowState()
    val searchGlow = rememberPressGlowState()

    val targetFraction = if (isDragging) dragFraction else selectedIndex.toFloat()
    var prevFraction by remember { mutableFloatStateOf(targetFraction) }
    val movingRight = targetFraction >= prevFraction
    androidx.compose.runtime.LaunchedEffect(targetFraction) { prevFraction = targetFraction }

    val leadingFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = GallerySprings.resolve(
            reducedMotion,
            if (isDragging) RustTuning.FOLLOW.spec() else spring(dampingRatio = 0.82f, stiffness = 430f),
        ),
        label = "tab_blob_lead",
    )
    val trailingFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = GallerySprings.resolve(
            reducedMotion,
            if (isDragging) RustTuning.FOLLOW.spec() else spring(dampingRatio = 0.82f, stiffness = 280f),
        ),
        label = "tab_blob_trail",
    )
    val leftFrac = if (movingRight) trailingFraction else leadingFraction
    val rightFrac = if (movingRight) leadingFraction else trailingFraction
    val animatedFraction = (leftFrac + rightFrac) * 0.5f
    val stretchDelta = abs(rightFrac - leftFrac).coerceIn(0f, 0.85f)
    val blobLift by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.PRESS.spec()),
        label = "tab_blob_lift",
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (effectiveVisible) 14.dp else 10.dp),
    ) {
        // Main TabBar capsule morphing smoothly between Nav tabs and Selection actions
        val barPressBulge = if (reducedMotion) 0f else glowState.strength.value.coerceIn(0f, 1f)
        RefractiveGlassSurface(
            shape = CapsuleSquircle,
            cornerRadius = 31.dp,
            pressBoost = barPressBulge,
            isDark = isDark,
            modifier = Modifier
                .width(barWidth)
                .height(barHeight)
                .graphicsLayer {
                    val b = 1f + 0.025f * barPressBulge
                    scaleX = b
                    scaleY = b
                }
                .trackPressGlow(glowState)
                .then(
                    if (!effectiveVisible) {
                        Modifier.clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(selected)
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (!effectiveVisible && labelsAlpha < 0.1f) {
                Icon(
                    imageVector = destinations[selectedIndex].icon,
                    contentDescription = selected.label,
                    tint = settings.accent,
                    modifier = Modifier.size(23.dp),
                )
            } else {
                AnimatedContent(
                    targetState = selectionMode,
                    transitionSpec = {
                        if (reducedMotion) {
                            androidx.compose.animation.EnterTransition.None togetherWith
                                androidx.compose.animation.ExitTransition.None
                        } else {
                            fadeIn(androidx.compose.animation.core.tween(durationMillis = 120, delayMillis = 85)) togetherWith
                                fadeOut(androidx.compose.animation.core.tween(durationMillis = 80))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = labelsAlpha },
                    label = "dock_nav_or_selection",
                ) { inSelection ->
                    if (inSelection) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val actionTint = if (isDark) Color.White else surface.textColor
                            val deleteTint = if (isDark) Color(0xFFFF453A) else GalleryPalette.Red
                            DockActionItem(
                                icon = GalleryIcons.Share,
                                label = "Share",
                                tint = actionTint,
                                onClick = { onShareSelected?.invoke() },
                                modifier = Modifier.weight(1f),
                            )
                            DockActionItem(
                                icon = GalleryIcons.FavoriteBorder,
                                label = "Favourite",
                                tint = actionTint,
                                onClick = { onFavoriteSelected?.invoke() },
                                modifier = Modifier.weight(1f),
                            )
                            DockActionItem(
                                icon = GalleryIcons.Delete,
                                label = "Delete",
                                tint = deleteTint,
                                onClick = {
                                    if (canTriggerDelete()) {
                                        onDeleteSelected?.invoke()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                DockActionItem(
                                    icon = GalleryIcons.MoreVert,
                                    label = "More",
                                    tint = actionTint,
                                    onClick = { moreExpanded = !moreExpanded },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                val moreScale by animateFloatAsState(
                                    targetValue = if (moreExpanded) 1f else 0.72f,
                                    animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.BOUNCY.spec()),
                                    label = "dock_more_scale",
                                )
                                val moreAlpha by animateFloatAsState(
                                    targetValue = if (moreExpanded) 1f else 0f,
                                    animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.SNAP.spec()),
                                    label = "dock_more_alpha",
                                )
                                if (moreExpanded || moreAlpha > 0.02f) {
                                    val density = LocalDensity.current
                                    val yOffsetPx = with(density) { -74.dp.roundToPx() }
                                    val menuShape = squircle(20.dp)
                                    Popup(
                                        alignment = Alignment.BottomEnd,
                                        offset = IntOffset(0, yOffsetPx),
                                        onDismissRequest = { moreExpanded = false },
                                        properties = PopupProperties(focusable = true),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .width(220.dp)
                                                .graphicsLayer {
                                                    scaleX = moreScale
                                                    scaleY = moreScale
                                                    alpha = moreAlpha
                                                    transformOrigin = TransformOrigin(0.85f, 1f)
                                                }
                                                .shadow(
                                                    elevation = 16.dp,
                                                    shape = menuShape,
                                                    ambientColor = Color.Black.copy(alpha = 0.45f),
                                                    spotColor = Color.Black.copy(alpha = 0.45f),
                                                )
                                                .clip(menuShape)
                                                .background(if (isDark) Color(0xF214161B) else Color(0xF7FFFFFF))
                                                .border(
                                                    BorderStroke(
                                                        0.8.dp,
                                                        if (isDark) Color.White.copy(alpha = 0.16f)
                                                        else Color.Black.copy(alpha = 0.09f),
                                                    ),
                                                    menuShape,
                                                )
                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                        ) {
                                            DockMenuRow(
                                                label = "Move to folder…",
                                                icon = GalleryIcons.Collections,
                                                textColor = surface.textColor,
                                                onClick = {
                                                    moreExpanded = false
                                                    onMoveSelected?.invoke()
                                                },
                                            )
                                            DockMenuRow(
                                                label = "Copy to folder…",
                                                icon = GalleryIcons.Timeline,
                                                textColor = surface.textColor,
                                                onClick = {
                                                    moreExpanded = false
                                                    onCopySelected?.invoke()
                                                },
                                            )
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                color = surface.separatorColor,
                                            )
                                            DockMenuRow(
                                                label = "Details",
                                                icon = GalleryIcons.Info,
                                                textColor = surface.textColor,
                                                onClick = {
                                                    moreExpanded = false
                                                    onDetailsSelected?.invoke()
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .pointerInput(destinations.size) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    val slotPx = (size.width / destinations.size.toFloat()).coerceAtLeast(1f)
                                    dragFraction = ((offset.x / slotPx) - 0.5f).coerceIn(0f, destinations.lastIndex.toFloat())
                                },
                                onDragEnd = {
                                    val chosen = dragFraction.toInt().coerceIn(0, destinations.lastIndex)
                                    val rounded = kotlin.math.round(dragFraction).toInt().coerceIn(0, destinations.lastIndex)
                                    isDragging = false
                                    dragVelocity = 0f
                                    if (rounded != selectedIndex || chosen != selectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(destinations[rounded].destination)
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    dragVelocity = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragVelocity = dragAmount * 14f
                                    val slotPx = (size.width / destinations.size.toFloat()).coerceAtLeast(1f)
                                    dragFraction = ((change.position.x / slotPx) - 0.5f)
                                        .coerceIn(-0.1f, destinations.lastIndex + 0.1f)
                                },
                            )
                        },
                ) {
                    val slotW = maxWidth / destinations.size
                    val stretchX = (1f + blobLift * 0.12f + stretchDelta * 0.42f + (abs(dragVelocity) * 0.0012f)).coerceAtMost(1.42f)
                    val stretchY = (1f + blobLift * 0.18f - stretchDelta * 0.08f - (abs(dragVelocity) * 0.0006f)).coerceAtLeast(0.88f)

                    // Resting pill shade (`PILL = (0.083, 0.50)`) or lifted clear `BLOB` lens
                    val pillColor = if (isDark) {
                        Color.White.copy(alpha = 0.13f)
                    } else {
                        Color.Black.copy(alpha = 0.065f)
                    }

                    Box(
                        modifier = Modifier
                            .offset {
                                val slotPx = (constraints.maxWidth - 0) / destinations.size.toFloat()
                                val livePos = if (!isDragging && pagerPositionProvider != null) {
                                    pagerPositionProvider().coerceIn(0f, destinations.lastIndex.toFloat())
                                } else {
                                    animatedFraction.coerceIn(0f, destinations.lastIndex.toFloat())
                                }
                                androidx.compose.ui.unit.IntOffset(
                                    x = (slotPx * livePos).toInt(),
                                    y = 0,
                                )
                            }
                            .width(slotW)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = stretchX
                                scaleY = stretchY
                            }
                            .then(
                                if (blobLift > 0.2f) {
                                    Modifier.rustGlass(
                                        shape = CapsuleSquircle,
                                        material = GlassMaterial.BLOB,
                                        isDark = isDark,
                                        elevationOverride = 8.dp,
                                    )
                                } else {
                                    val lensRim = Brush.verticalGradient(
                                        colorStops = if (isDark) {
                                            arrayOf(
                                                0.00f to Color.White.copy(alpha = 0.42f),
                                                0.45f to Color.White.copy(alpha = 0.08f),
                                                1.00f to Color.White.copy(alpha = 0.24f),
                                            )
                                        } else {
                                            arrayOf(
                                                0.00f to Color.White.copy(alpha = 0.90f),
                                                0.45f to Color.Black.copy(alpha = 0.08f),
                                                1.00f to Color.White.copy(alpha = 0.60f),
                                            )
                                        },
                                    )
                                    val lensSheen = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isDark) 0.09f else 0.35f),
                                            Color.Transparent,
                                        ),
                                    )
                                    Modifier
                                        .clip(CapsuleSquircle)
                                        .background(pillColor)
                                        .background(lensSheen)
                                        .border(BorderStroke(0.8.dp, lensRim), CapsuleSquircle)
                                }
                            ),
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        destinations.forEachIndexed { idx, tab ->
                            val isSelected = idx == selectedIndex
                            val activeTint = if (isDark && settings.accent == GalleryPalette.Blue) {
                                Color(0xFF3399FF)
                            } else {
                                settings.accent
                            }
                            val tint by animateColorAsState(
                                targetValue = if (isSelected) activeTint else surface.textColor.copy(alpha = if (isDark) 0.92f else 0.86f),
                                animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.SNAP.spec()),
                                label = "tab_tint",
                            )
                            val interactionSource = remember { MutableInteractionSource() }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CapsuleSquircle)
                                    .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 1.04f)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelect(tab.destination)
                                        },
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.destination.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.destination.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                        }
                    }
                    }
                }
                }
            }
            }
        }

        // Detached circular button morphing smoothly between Search and Close (X)
        if (onSearchClick != null || selectionMode) {
            val circleSize by animateDpAsState(
                targetValue = if (effectiveVisible) 62.dp else 48.dp,
                animationSpec = GallerySprings.resolve(reducedMotion, if (effectiveVisible) RustTuning.TAB_GROW.spec() else RustTuning.TAB_SHRINK.spec()),
                label = "search_circle_size",
            )
            val circleInteraction = remember { MutableInteractionSource() }
            val circleBulge = if (reducedMotion) 0f else searchGlow.strength.value.coerceIn(0f, 1f)
            RefractiveGlassSurface(
                shape = CircleShape,
                cornerRadius = 31.dp,
                pressBoost = circleBulge,
                isDark = isDark,
                modifier = Modifier
                    .size(circleSize)
                    .galleryScaleFeedback(interactionSource = circleInteraction, pressedScale = 1.09f)
                    .trackPressGlow(searchGlow)
                    .clickable(
                        interactionSource = circleInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (selectionMode) {
                                onClearSelection?.invoke()
                            } else {
                                onSearchClick?.invoke()
                            }
                        },
                    ),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = selectionMode,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(GallerySprings.resolve(true, RustTuning.SNAP.spec())) togetherWith
                                fadeOut(GallerySprings.resolve(true, RustTuning.SNAP.spec()))
                        } else {
                            (fadeIn(RustTuning.SNAP.spec()) + scaleIn(initialScale = 0.72f, animationSpec = RustTuning.SMOOTH.spec())) togetherWith
                                (fadeOut(RustTuning.SNAP.spec()) + scaleOut(targetScale = 0.72f, animationSpec = RustTuning.SNAP.spec()))
                        }
                    },
                    label = "dock_circle_icon",
                ) { inSelection ->
                    Icon(
                        imageVector = if (inSelection) GalleryIcons.Close else GalleryIcons.Search,
                        contentDescription = if (inSelection) "Close selection" else "Search",
                        tint = surface.textColor,
                        modifier = Modifier.size(if (effectiveVisible) 24.dp else 20.dp),
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CapsuleSquircle)
            .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 1.04f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun DockMenuRow(
    label: String,
    icon: ImageVector,
    textColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(squircle(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor.copy(alpha = 0.85f),
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class DockTab(
    val destination: GalleryDestination,
    val icon: ImageVector,
)
