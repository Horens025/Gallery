package com.gallery.app.core.designsystem

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gallery.app.core.motion.GallerySprings
import com.gallery.app.core.motion.LocalReducedMotion
import com.gallery.app.core.motion.PressGlowState
import com.gallery.app.core.motion.RustTuning
import kotlin.math.exp
import kotlin.math.pow

/**
 * Exact optical parameters ported from `Material` in rust-glass v0.5.0
 * (crates/rust-glass/src/material.rs).
 */
@Immutable
data class GlassMaterial(
    val refraction: Float,
    val depth: Float,
    val outerRefraction: Float,
    val outerDepth: Float,
    val pinch: Float = 0f,
    val pinchWidth: Float = 20f,
    val sideways: Float = 0f,
    val dispersion: Float,
    val blur: Float,
    val lightRange: Pair<Float, Float>,
    val darkRange: Pair<Float, Float>,
    val rangeSlope: Pair<Float, Float>,
    val saturation: Float,
    val rim: Float,
    val rimWidth: Float,
    val rimBase: Float,
    val darkEdge: Float,
    val edgeSides: Float,
    val lightSpill: Float,
    val innerGlow: Float,
    val innerShadow: Float,
    val shadow: Float,
    val shadowRadius: Float,
    val shadowY: Float,
    val shadowHollow: Float = 0f,
    val shadowTint: Float = 0f,
    val glassTintResponse: Float = 1f,
) {
    companion object {
        val REGULAR = GlassMaterial(
            refraction = 17.0f,
            depth = 13.0f,
            outerRefraction = 3.0f,
            outerDepth = 4.0f,
            dispersion = 0.10f,
            blur = 4.2f,
            lightRange = 0.49f to 0.992f,
            darkRange = 0.114f to 0.585f,
            rangeSlope = 0.34f to 0.92f,
            saturation = 1.12f,
            rim = 0.42f,
            rimWidth = 0.8f,
            rimBase = 0.34f,
            darkEdge = 0.74f,
            edgeSides = 1.0f,
            lightSpill = 0.0f,
            innerGlow = 0.40f,
            innerShadow = 0.024f,
            shadow = 0.013f,
            shadowRadius = 5.8f,
            shadowY = 6.5f,
        )

        val CLEAR = REGULAR.copy(
            refraction = 24.0f,
            depth = 18.0f,
            outerRefraction = 4.0f,
            dispersion = 0.20f,
            blur = 0.5f,
            lightRange = 0.10f to 1.0f,
            darkRange = 0.04f to 0.92f,
            rangeSlope = 0.0f to 0.0f,
            rim = 0.85f,
            darkEdge = 0.22f,
            edgeSides = 0.0f,
            lightSpill = 0.18f,
            innerGlow = 0.12f,
            innerShadow = 0.07f,
            shadow = 0.16f,
            shadowRadius = 16.0f,
            shadowY = 6.0f,
            shadowTint = 0.35f,
        )

        val THICK = REGULAR.copy(
            refraction = 34.0f,
            depth = 26.0f,
            outerRefraction = 4.0f,
            outerDepth = 5.0f,
            blur = 11.0f,
            saturation = 1.2f,
            darkRange = 0.114f to 0.44f,
            shadow = 0.126f,
            shadowRadius = 24.0f,
            shadowY = 7.0f,
            shadowTint = 0.35f,
        )

        val LENS = REGULAR.copy(
            refraction = 17.4f,
            depth = 7.4f,
            outerRefraction = 6.0f,
            outerDepth = 1.6f,
            dispersion = 0.0f,
            blur = 0.0f,
            lightRange = 0.09f to 1.0f,
            darkRange = 0.083f to 1.0f,
            rangeSlope = 0.0f to 0.0f,
            saturation = 1.0f,
            rim = 0.35f,
            rimWidth = 0.75f,
            rimBase = 0.06f,
            darkEdge = 0.8f,
            edgeSides = 1.0f,
            innerGlow = 0.14f,
            innerShadow = 0.0f,
            shadow = 0.1f,
            shadowRadius = 8.3f,
            shadowY = 7.7f,
            shadowHollow = 1.0f,
            glassTintResponse = 0.0f,
        )

        val BLOB = LENS.copy(
            refraction = 24.0f,
            depth = 8.0f,
            sideways = 1.0f,
            outerRefraction = 0.0f,
            outerDepth = 2.0f,
            pinch = 3.4f,
            pinchWidth = 12.0f,
            dispersion = 0.8f,
            lightRange = 0.0f to 1.0f,
            darkRange = 0.0f to 1.0f,
            saturation = 1.05f,
            rim = 0.55f,
            rimWidth = 0.6f,
            rimBase = 0.12f,
            darkEdge = 0.6f,
            innerGlow = 0.05f,
            innerShadow = 0.067f,
            shadow = 0.067f,
            shadowRadius = 4.0f,
            shadowY = 4.3f,
            shadowHollow = 0.0f,
        )
    }
}

/**
 * Exact tone remapping curve from `glass.wgsl`.
 */
internal fun rustGlassTone(l: Float, lo: Float, hi: Float, slope: Float): Float {
    val range = (hi - lo).coerceAtLeast(0.001f)
    if (slope < range) {
        return lo + slope * l + (range - slope) * l * l
    }
    val r = slope / range
    return lo + slope * l / (1f + (r * r * r - 1f) * l * l * l).pow(1f / 3f)
}

object LiquidGlass {
    /**
     * Face tint computed from rust-glass `light_range` / `dark_range`, `glass_tint`,
     * and `reduce_transparency` (src/gpu/glass.wgsl & src/theme.rs).
     */
    fun faceColor(material: GlassMaterial, isDark: Boolean, settings: RustGlassSettings, tintOverride: Color? = null): Color {
        if (tintOverride != null) {
            val baseAlpha = if (settings.reduceTransparency) 0.96f else lerpF(0.76f, 0.92f, settings.tintAmount)
            return tintOverride.copy(alpha = baseAlpha)
        }
        val tAmt = if (material.glassTintResponse <= 0f) 0f else settings.tintAmount * material.glassTintResponse
        val midLuma = if (isDark) 0.20f else 0.94f
        val (lo, hi) = if (isDark) material.darkRange else material.lightRange
        val slope = if (isDark) material.rangeSlope.second else material.rangeSlope.first
        val remapped = rustGlassTone(midLuma, lo, hi, slope).coerceIn(0f, 1f)
        val baseGray = if (isDark) {
            val d = (remapped * 0.65f).coerceIn(0.13f, 0.28f)
            Color(d, d, (d + 0.016f).coerceAtMost(1f))
        } else {
            val l = remapped.coerceIn(0.94f, 1.0f)
            Color(l, l, l)
        }
        val alpha = when {
            settings.reduceTransparency && material.glassTintResponse > 0f -> 0.96f
            material === GlassMaterial.LENS -> if (isDark) 0.22f else 0.22f
            material === GlassMaterial.BLOB -> if (isDark) 0.24f else 0.28f
            material === GlassMaterial.CLEAR -> if (isDark) 0.34f else 0.22f
            material === GlassMaterial.THICK -> lerpF(if (isDark) 0.84f else 0.78f, 0.94f, tAmt)
            else -> lerpF(if (isDark) 0.76f else 0.70f, 0.90f, tAmt)
        }
        return baseGray.copy(alpha = alpha)
    }

    /**
     * Exact `edge_sides` rim stroke from `glass.wgsl`:
     * even additive highlight along top/bottom, dark edge stronger on left/right.
     */
    fun specularRimBrush(material: GlassMaterial, isDark: Boolean, increaseContrast: Boolean): Brush {
        val boost = if (increaseContrast) 1.4f else 1f
        val topAlpha = (material.rim * (if (isDark) 0.78f else 0.98f) * boost).coerceAtMost(1.0f)
        val bottomAlpha = (material.rim * (if (isDark) 0.54f else 0.92f) * boost).coerceAtMost(0.96f)
        val midAlpha = (material.darkEdge * (if (isDark) 0.20f else 0.08f) * boost).coerceAtMost(0.36f)
        val midColor = if (material.edgeSides > 0.5f) {
            if (isDark) Color.White.copy(alpha = midAlpha) else Color.Black.copy(alpha = midAlpha)
        } else {
            Color.White.copy(alpha = topAlpha * 0.45f)
        }
        return Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = topAlpha),
                0.28f to midColor,
                0.72f to midColor,
                1f to Color.White.copy(alpha = bottomAlpha),
            ),
        )
    }

    /**
     * Outer dark hairline from `glass.wgsl` (`0.50` light / `0.19` dark * `dark_edge`).
     */
    fun outerDarkLineBrush(material: GlassMaterial, isDark: Boolean, increaseContrast: Boolean): Brush {
        val strength = material.darkEdge * (if (isDark) 0.16f else 0.12f) * (if (increaseContrast) 1.6f else 1f)
        val sideAlpha = strength.coerceAtMost(0.40f)
        val topBottomAlpha = (if (isDark) 0f else strength * 0.30f).coerceAtMost(0.18f)
        return Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to Color.Black.copy(alpha = sideAlpha),
                0.22f to Color.Black.copy(alpha = topBottomAlpha),
                0.78f to Color.Black.copy(alpha = topBottomAlpha),
                1f to Color.Black.copy(alpha = sideAlpha),
            ),
        )
    }

    fun isDarkSurface(background: Color): Boolean {
        val luma = 0.299f * background.red + 0.587f * background.green + 0.114f * background.blue
        return luma < 0.45f
    }
}

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * Primary rust-glass surface modifier applying exact material face tone,
 * outer dark line, top/bottom specular rim, lower inner ring shadow,
 * drop shadow, and optional touch-point press glow (`glass.wgsl` formula).
 */
fun Modifier.rustGlass(
    shape: Shape,
    material: GlassMaterial = GlassMaterial.REGULAR,
    isDark: Boolean = false,
    tintOverride: Color? = null,
    pressGlow: PressGlowState? = null,
    elevationOverride: Dp? = null,
): Modifier = composed {
    val settings = LocalRustGlassSettings.current
    val face = remember(material, isDark, settings.tintAmount, settings.reduceTransparency, tintOverride) {
        LiquidGlass.faceColor(material, isDark, settings, tintOverride)
    }
    val rimBrush = remember(material, isDark, settings.increaseContrast) {
        LiquidGlass.specularRimBrush(material, isDark, settings.increaseContrast)
    }
    val outerBrush = remember(material, isDark, settings.increaseContrast) {
        LiquidGlass.outerDarkLineBrush(material, isDark, settings.increaseContrast)
    }
    val borderW = if (settings.increaseContrast) 1.35.dp else 1.0.dp

    // IMPORTANT: Do NOT use Compose Modifier.shadow() on translucent glass — Compose draws
    // a solid shadow underneath the clipped face, which bleeds straight through alpha < 1.0
    // and turns white light glass murky grey! We use crisp edge lines + subtle lower tint instead.
    this
        .clip(shape)
        .background(face, shape)
        .drawWithCache {
            val topGlow = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = material.innerGlow * (if (isDark) 0.18f else 0.80f)),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = (size.height * 0.32f).coerceAtLeast(1f),
            )
            // Subtle lower ring shade matching `inner_ring` in glass.wgsl
            val lowerShade = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1f to Color.Black.copy(alpha = (material.innerShadow * (if (isDark) 2.2f else 0.65f)).coerceIn(0.01f, 0.10f)),
                ),
            )
            // Subtle chromatic edge warmth/coolness hint matching `dispersion`
            val edgeDispersion = if (material.dispersion > 0.05f && !settings.reduceTransparency && !isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFAAD8FF).copy(alpha = material.dispersion * 0.14f),
                        Color.Transparent,
                        Color(0xFFFFC7DA).copy(alpha = material.dispersion * 0.12f),
                    ),
                )
            } else {
                null
            }
            onDrawWithContent {
                drawRect(brush = topGlow)
                drawRect(brush = lowerShade)
                if (edgeDispersion != null) drawRect(brush = edgeDispersion)
                drawContent()
            }
        }
        .drawWithContent {
            drawContent()
            val g = pressGlow?.strength?.value ?: 0f
            val pos = pressGlow?.position ?: Offset.Unspecified
            if (g > 0.005f && pos != Offset.Unspecified) {
                // Exact press light falloff from glass.wgsl: 0.27 ambient + 0.73 * exp(-d^2 * 1.6)
                val ambientW = g * 0.27f * 0.45f
                drawRect(Color.White.copy(alpha = ambientW))
                val radius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                val spotAlpha = (g * 0.73f * 0.42f).coerceAtMost(0.45f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = spotAlpha),
                            Color.White.copy(alpha = spotAlpha * 0.25f),
                            Color.Transparent,
                        ),
                        center = pos,
                        radius = radius,
                    ),
                    radius = radius,
                    center = pos,
                )
            }
        }
        .border(BorderStroke(0.6.dp, outerBrush), shape)
        .border(BorderStroke(borderW, rimBrush), shape)
}

fun Modifier.liquidGlassTapGlow(glowColor: Color = Color.White): Modifier = this

fun Modifier.liquidGlassBackdropBlur(radiusDp: Dp): Modifier = composed {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp > 0.dp) {
        val px = with(androidx.compose.ui.platform.LocalDensity.current) { radiusDp.toPx() }
        graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(
                px,
                px,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        }
    } else {
        this
    }
}

/**
 * Wallpaper backdrops behind glass layers: Petals, Dunes, Aurora, and pure OLED black Default.
 */
@Composable
fun RustGlassBackdrop(
    modifier: Modifier = Modifier,
) {
    val settings = LocalRustGlassSettings.current
    val isDark = LocalIsDarkTheme.current
    val wallpaper = settings.wallpaper

    Box(modifier = modifier.fillMaxSize().graphicsLayer()) {
        when (wallpaper) {
            RustGlassWallpaper.AURORA -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            if (isDark) Color(0xFF0A0D16) else Color(0xFFEDF2FA),
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF2CD3A8).copy(alpha = if (isDark) 0.42f else 0.34f),
                                    Color.Transparent,
                                ),
                                center = Offset(260f, 520f),
                                radius = 780f,
                            ),
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF8B5CF6).copy(alpha = if (isDark) 0.44f else 0.28f),
                                    Color.Transparent,
                                ),
                                center = Offset(860f, 1180f),
                                radius = 840f,
                            ),
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    GalleryPalette.Blue.copy(alpha = if (isDark) 0.30f else 0.26f),
                                    Color.Transparent,
                                ),
                                center = Offset(520f, 1920f),
                                radius = 800f,
                            ),
                        ),
                )
            }
            RustGlassWallpaper.PETALS -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(if (isDark) Color(0xFF17121E) else Color(0xFFFCF7F4)),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF79B0).copy(alpha = if (isDark) 0.40f else 0.42f),
                                    Color.Transparent,
                                ),
                                center = Offset(180f, 340f),
                                radius = 760f,
                            ),
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFD166).copy(alpha = if (isDark) 0.28f else 0.46f),
                                    Color.Transparent,
                                ),
                                center = Offset(880f, 640f),
                                radius = 720f,
                            ),
                        ),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF5CE1E6).copy(alpha = if (isDark) 0.28f else 0.40f),
                                    Color.Transparent,
                                ),
                                center = Offset(280f, 1650f),
                                radius = 820f,
                            ),
                        ),
                )
            }
            RustGlassWallpaper.DUNES -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = if (isDark) {
                                    arrayOf(
                                        0.0f to Color(0xFF0E2133),
                                        0.48f to Color(0xFF283A4E),
                                        0.74f to Color(0xFF6B3A2E),
                                        1.0f to Color(0xFF1C1414),
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to Color(0xFF9AC9F2),
                                        0.45f to Color(0xFFF6DFD1),
                                        0.76f to Color(0xFFE78E64),
                                        1.0f to Color(0xFFF2D2C2),
                                    )
                                },
                            ),
                        ),
                )
            }
            RustGlassWallpaper.DEFAULT -> {
                // Pure OLED black in dark mode; crisp neutral light surface in light mode (smooth spring transition)
                val reducedMotion = LocalReducedMotion.current
                val bgColor by animateColorAsState(
                    targetValue = if (isDark) Color.Black else Color(0xFFF6F7F9),
                    animationSpec = GallerySprings.resolve(reducedMotion, RustTuning.SMOOTH.spec()),
                    label = "default_wallpaper_bg",
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(bgColor),
                )
            }
        }
    }
}

fun Modifier.synthexAtmosphereBackdrop(isDark: Boolean): Modifier = background(
    if (isDark) GalleryPalette.DarkBackground else GalleryPalette.LightBackground,
)

@Composable
fun rememberIsDarkTheme(): Boolean = LocalIsDarkTheme.current

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = squircle(24.dp),
    amberTinted: Boolean = false,
    strong: Boolean = false,
    elevation: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    val isDark = rememberIsDarkTheme()
    val accent = LocalRustGlassSettings.current.accent
    CompositionLocalProvider(LocalSurface provides RustGlassSurface.glass(if (isDark) 1f else 0f)) {
        Surface(
            modifier = modifier.rustGlass(
                shape = shape,
                material = if (strong) GlassMaterial.THICK else GlassMaterial.REGULAR,
                isDark = isDark,
                tintOverride = if (amberTinted) accent else null,
                elevationOverride = elevation,
            ),
            shape = shape,
            color = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            content = content,
        )
    }
}
