package com.gallery.app.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gallery.app.core.designsystem.CapsuleSquircle
import com.gallery.app.core.designsystem.GalleryPalette
import com.gallery.app.core.designsystem.GlassMaterial
import com.gallery.app.core.designsystem.LocalIsDarkTheme
import com.gallery.app.core.designsystem.LocalRustGlassSettings
import com.gallery.app.core.designsystem.LocalSurface
import com.gallery.app.core.designsystem.RustGlassSurface
import com.gallery.app.core.designsystem.rustGlass
import com.gallery.app.core.designsystem.squircle
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.RustTuning
import com.gallery.app.core.motion.galleryScaleFeedback
import com.gallery.app.core.motion.rememberPressGlowState
import com.gallery.app.core.motion.rubberBand
import com.gallery.app.core.motion.trackPressGlow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Exact Button surfaces matching `ButtonKind` in rust-glass `widgets/button.rs`.
 * Glass-on-glass rule: when placed inside a glass panel (`LocalSurface.current.isGlass`),
 * automatically renders as a flat fill instead of stacking glass on glass.
 */
enum class RustButtonKind { Glass, Prominent, Clear, Plain }
enum class RustButtonSize(val heightDp: Dp, val fontSp: Float, val iconDp: Dp, val padDp: Dp) {
    Small(28.8.dp, 12f, 14.dp, 11.dp),
    Regular(36.dp, 14f, 17.dp, 15.dp),
    Large(49.dp, 16f, 21.dp, 22.dp),
}

@Composable
fun RustGlassButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    kind: RustButtonKind = RustButtonKind.Glass,
    size: RustButtonSize = RustButtonSize.Regular,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val isDark = LocalIsDarkTheme.current
    val settings = LocalRustGlassSettings.current
    val surface = LocalSurface.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val glowState = rememberPressGlowState()

    val fillTint = when {
        tint != null -> tint
        kind == RustButtonKind.Prominent -> settings.accent
        else -> null
    }
    val contentColor = when {
        !enabled -> surface.tertiaryColor
        kind == RustButtonKind.Plain -> settings.accent
        fillTint != null -> Color.White
        kind == RustButtonKind.Clear -> Color.White
        else -> surface.textColor
    }

    val shape = CapsuleSquircle
    val surfaceModifier = when {
        kind == RustButtonKind.Plain -> Modifier.clip(shape)
        surface.isGlass -> Modifier
            .clip(shape)
            .background(fillTint ?: surface.fillColor)
        else -> Modifier.rustGlass(
            shape = shape,
            material = if (kind == RustButtonKind.Clear) GlassMaterial.CLEAR else GlassMaterial.REGULAR,
            isDark = isDark || kind == RustButtonKind.Clear,
            tintOverride = fillTint,
            pressGlow = glowState,
        )
    }

    Box(
        modifier = modifier
            .height(size.heightDp)
            .then(if (label.isEmpty()) Modifier.width(size.heightDp) else Modifier)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .galleryScaleFeedback(interactionSource = interactionSource, pressedScale = 1.045f)
            .then(if (enabled && !surface.isGlass && kind != RustButtonKind.Plain) Modifier.trackPressGlow(glowState) else Modifier)
            .then(surfaceModifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .semantics { role = Role.Button }
            .padding(horizontal = if (label.isEmpty()) 0.dp else size.padDp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label.ifEmpty { null },
                    tint = contentColor,
                    modifier = Modifier.size(size.iconDp),
                )
            }
            if (icon != null && label.isNotEmpty()) Spacer(modifier = Modifier.width(7.dp))
            if (label.isNotEmpty()) {
                Text(
                    text = label,
                    fontSize = size.fontSp.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Exact rust-glass `Slider` (widgets/slider.rs):
 * - track height 6dp
 * - rest thumb 37x24dp opaque white
 * - lifted thumb 57.8x37dp clear `LENS` glass with velocity stretch
 * - travels 7dp past track ends
 */
@Composable
fun RustGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    tint: Color? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val surface = LocalSurface.current
    val settings = LocalRustGlassSettings.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current

    val accent = tint ?: settings.accent
    var isHeld by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }

    val frac = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f))
        .coerceIn(0f, 1f)

    val thumbW by animateDpAsState(
        targetValue = (if (isHeld) 57.8f else 37f).dp + (abs(dragVelocity) * 0.012f).coerceAtMost(9f).dp,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.TRAVEL.spec()),
        label = "slider_thumb_w",
    )
    val thumbH by animateDpAsState(
        targetValue = (if (isHeld) 37f else 24f).dp - (abs(dragVelocity) * 0.006f).coerceAtMost(4f).dp,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.TRAVEL.spec()),
        label = "slider_thumb_h",
    )
    val liftAmount by animateFloatAsState(
        targetValue = if (isHeld) 1f else 0f,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.PRESS.spec()),
        label = "slider_lift",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(valueRange) {
                detectTapGestures(
                    onPress = { offset ->
                        isHeld = true
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val pad = with(density) { 18.5.dp.toPx() }
                        val newFrac = ((offset.x - pad) / (w - 2f * pad).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + newFrac * (valueRange.endInclusive - valueRange.start))
                        tryAwaitRelease()
                        isHeld = false
                        dragVelocity = 0f
                        onValueChangeFinished?.invoke()
                    },
                )
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { isHeld = true },
                    onDragEnd = {
                        isHeld = false
                        dragVelocity = 0f
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isHeld = false
                        dragVelocity = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragVelocity = dragAmount * 18f
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val pad = with(density) { 18.5.dp.toPx() }
                        val newFrac = ((change.position.x - pad) / (w - 2f * pad).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + newFrac * (valueRange.endInclusive - valueRange.start))
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val totalW = maxWidth
        val travelStart = 18.5.dp
        val travelSpan = (totalW - 37.dp).coerceAtLeast(1.dp)
        val thumbCenterX = travelStart + travelSpan * frac
        val trackInset = 7.dp

        // Empty track (6dp flat capsule)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = trackInset)
                .height(6.dp)
                .clip(CircleShape)
                .background(surface.trackColor),
        )
        // Filled track ending cleanly under thumb center
        Box(
            modifier = Modifier
                .padding(start = trackInset)
                .width((thumbCenterX - trackInset).coerceAtLeast(6.dp))
                .height(6.dp)
                .clip(CircleShape)
                .background(accent),
        )

        // Thumb: opaque white pill at rest -> clear optical `LENS` when held
        val thumbModifier = if (liftAmount > 0.35f) {
            Modifier.rustGlass(
                shape = CapsuleSquircle,
                material = GlassMaterial.LENS,
                isDark = isDark,
                elevationOverride = 6.dp,
            )
        } else {
            Modifier
                .shadow(4.dp, CapsuleSquircle, ambientColor = Color.Black.copy(alpha = 0.22f))
                .clip(CapsuleSquircle)
                .background(surface.thumbColor)
        }
        Box(
            modifier = Modifier
                .offset(x = thumbCenterX - thumbW / 2)
                .width(thumbW)
                .height(thumbH)
                .then(thumbModifier),
        )
    }
}

/**
 * Exact rust-glass `Toggle` (widgets/toggle.rs):
 * track 60x27dp, rest thumb 36x23dp, lifted lens 50.8x33.8dp, green by default.
 */
@Composable
fun RustGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = GalleryPalette.Green,
) {
    val isDark = LocalIsDarkTheme.current
    val surface = LocalSurface.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    var isHeld by remember { mutableStateOf(false) }

    val trackColor by animateColorAsState(
        targetValue = if (checked) tint else surface.strongFillColor,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.SNAP.spec()),
        label = "toggle_track",
    )
    val thumbW by animateDpAsState(
        targetValue = if (isHeld) 46.dp else 36.dp,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.PRESS.spec()),
        label = "toggle_w",
    )
    val thumbH by animateDpAsState(
        targetValue = if (isHeld) 31.dp else 23.dp,
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.PRESS.spec()),
        label = "toggle_h",
    )
    // Velocity-driven stretch (1.33x-1.87x) landing with a bounce
    val thumbCenterX = remember { androidx.compose.runtime.mutableStateOf(Animatable(if (checked) 40f else 20f)) }.value
    androidx.compose.runtime.LaunchedEffect(checked, reducedMotion) {
        val target = if (checked) 40f else 20f
        if (reducedMotion) {
            thumbCenterX.snapTo(target)
        } else {
            thumbCenterX.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 340f),
            )
        }
    }
    val velStretch = if (reducedMotion) {
        1f
    } else {
        val v = kotlin.math.abs(thumbCenterX.velocity)
        if (v > 8f) (1.33f + (v / 320f).coerceIn(0f, 0.54f)).coerceIn(1.33f, 1.87f) else 1f
    }

    Box(
        modifier = modifier
            .width(60.dp)
            .height(34.dp)
            .pointerInput(checked) {
                detectTapGestures(
                    onPress = {
                        isHeld = true
                        tryAwaitRelease()
                        isHeld = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckedChange(!checked)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(27.dp)
                .clip(CapsuleSquircle)
                .background(trackColor),
        )
        Box(
            modifier = Modifier
                .offset(x = thumbCenterX.value.dp - thumbW / 2)
                .width(thumbW)
                .height(thumbH)
                .graphicsLayer {
                    scaleX = velStretch
                    scaleY = if (velStretch > 1f) (1f / kotlin.math.sqrt(velStretch)).coerceAtLeast(0.75f) else 1f
                }
                .then(
                    if (isHeld) {
                        Modifier.rustGlass(CapsuleSquircle, GlassMaterial.LENS, isDark = isDark)
                    } else {
                        Modifier
                            .shadow(3.dp, CapsuleSquircle, ambientColor = Color.Black.copy(alpha = 0.2f))
                            .clip(CapsuleSquircle)
                            .background(surface.thumbColor)
                    },
                ),
        )
    }
}

/**
 * Exact rust-glass `Segmented` control (widgets/segmented.rs):
 * height 34dp, draggable thumb lifting into lens, exact `segment_colors()`.
 */
@Composable
fun RustGlassSegmented(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (labels.isEmpty()) return
    val isDark = LocalIsDarkTheme.current
    val surface = LocalSurface.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    var isHeld by remember { mutableStateOf(false) }

    val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(CapsuleSquircle)
            .background(surface.segmentTrackColor)
            .padding(2.dp),
    ) {
        val segW = maxWidth / labels.size
        var prevIndex by remember { mutableStateOf(safeIndex) }
        val movingRight = safeIndex >= prevIndex
        androidx.compose.runtime.LaunchedEffect(safeIndex) { prevIndex = safeIndex }

        val leftEdge by animateDpAsState(
            targetValue = segW * safeIndex,
            animationSpec = GallerySprings.resolve(
                reducedMotion,
                spring(dampingRatio = 0.82f, stiffness = if (!movingRight) 430f else 280f),
            ),
            label = "seg_left",
        )
        val rightEdge by animateDpAsState(
            targetValue = segW * (safeIndex + 1),
            animationSpec = GallerySprings.resolve(
                reducedMotion,
                spring(dampingRatio = 0.82f, stiffness = if (movingRight) 430f else 280f),
            ),
            label = "seg_right",
        )
        val liftScale by animateFloatAsState(
            targetValue = if (isHeld) 1.06f else 1f,
            animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.PRESS.spec()),
            label = "seg_lift",
        )

        Box(
            modifier = Modifier
                .offset(x = minOf(leftEdge, rightEdge))
                .width((maxOf(leftEdge, rightEdge) - minOf(leftEdge, rightEdge)).coerceAtLeast(segW * 0.6f))
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = liftScale
                    scaleY = liftScale
                }
                .then(
                    if (isHeld) {
                        Modifier.rustGlass(CapsuleSquircle, GlassMaterial.LENS, isDark = isDark)
                    } else {
                        Modifier
                            .shadow(if (isDark) 0.dp else 2.dp, CapsuleSquircle, ambientColor = Color.Black.copy(alpha = 0.14f))
                            .clip(CapsuleSquircle)
                            .background(surface.segmentThumbColor)
                    },
                ),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { idx, label ->
                val isSelected = idx == safeIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CapsuleSquircle)
                        .pointerInput(idx) {
                            detectTapGestures(
                                onPress = {
                                    isHeld = true
                                    tryAwaitRelease()
                                    isHeld = false
                                    if (idx != safeIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(idx)
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontSize = 12.8.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) surface.textColor else surface.secondaryColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Exact rust-glass `ProgressBar` (widgets/progress.rs):
 * flat 6dp capsule on `track_color()`, explicitly NOT glass.
 */
@Composable
fun RustGlassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val surface = LocalSurface.current
    val settings = LocalRustGlassSettings.current
    val reducedMotion = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = GallerySprings.resolve(reducedMotion, RustTuning(0.5f, 1.0f).spec()),
        label = "progress_bar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CapsuleSquircle)
            .background(surface.trackColor),
    ) {
        if (animatedProgress > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .clip(CapsuleSquircle)
                    .background(tint ?: settings.accent),
            )
        }
    }
}

/**
 * Clean non-glass content card (`ui.card` in rust-glass) using exact white/dark card tones
 * and `24dp` continuous squircle corners.
 */
@Composable
fun RustContentCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val settings = LocalRustGlassSettings.current
    val isOledDefault = settings.wallpaper == com.gallery.app.core.designsystem.RustGlassWallpaper.DEFAULT
    val bg = when {
        isDark && isOledDefault -> Color(0xFF111216)
        isDark -> Color(0xFF16171B).copy(alpha = 0.88f)
        isOledDefault -> Color.White
        else -> Color.White.copy(alpha = 0.92f)
    }
    val border = if (settings.increaseContrast) {
        BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.20f))
    } else {
        BorderStroke(0.8.dp, if (isDark) Color.White.copy(alpha = if (isOledDefault) 0.11f else 0.09f) else Color.Black.copy(alpha = if (isOledDefault) 0.08f else 0.06f))
    }
    Box(
        modifier = modifier
            .clip(squircle(24.dp))
            .background(bg)
            .border(border, squircle(24.dp)),
    ) {
        CompositionLocalProvider(LocalSurface provides RustGlassSurface.content(dark = isDark)) {
            content()
        }
    }
}

/**
 * Exact rust-glass `SettingsRow` matching `preview/settings.jpg`.
 */
@Composable
fun RustSettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = GalleryPalette.Blue,
    trailing: @Composable () -> Unit,
) {
    val surface = LocalSurface.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(squircle(8.dp))
                    .background(iconTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = surface.textColor,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        trailing()
    }
}

/**
 * Glass capsule toast matching `ctx.toast` (`THICK` glass).
 */
@Composable
fun RustGlassToast(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val settings = LocalRustGlassSettings.current
    Row(
        modifier = modifier
            .rustGlass(CapsuleSquircle, GlassMaterial.THICK, isDark = isDark, elevationOverride = 12.dp)
            .padding(start = 18.dp, end = if (actionLabel != null) 12.dp else 18.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelLarge,
            color = RustGlassSurface.glass(if (isDark) 1f else 0f).textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = settings.accent,
                modifier = Modifier
                    .clip(CapsuleSquircle)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
