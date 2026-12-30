package com.gallery.app.core.designsystem

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared live backdrop [GraphicsLayer] and fast-scroll throttle flag provided by [MainActivity]
 * so any [RefractiveGlassSurface] (starting with the bottom bar) refracts live scrolling content.
 */
data class RefractiveBackdropState(
    val layer: GraphicsLayer? = null,
    val isFastScrolling: Boolean = false,
)

val LocalRefractiveBackdrop = compositionLocalOf { RefractiveBackdropState() }

/**
 * Android 13+ (API 33+) AGSL refractive liquid-glass shader:
 * - Signed-distance rounded-rect / capsule lens profile strongest at the rounded rim
 * - Chromatic dispersion (subtle R/G/B offset along the edge normal)
 * - Press-bulge boost via [uPressBoost]
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uRefractionPx;
uniform float uDispersionPx;
uniform float uPressBoost;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, r);

    // Inside shape: d <= 0. Distance from rounded edge inward:
    float edgeDist = max(0.0, -d);
    float bezel = max(r * 0.85, 18.0);
    float t = clamp(1.0 - edgeDist / bezel, 0.0, 1.0);
    // Smooth cubic curve strongest near the curved rim
    float lensCurve = t * t * (3.0 - 2.0 * t);

    // Outward normal approximation on rounded box
    float2 q = abs(p) - halfSize + r;
    float2 n = normalize(sign(p) * max(q, 0.0001));
    if (max(q.x, q.y) <= 0.0) {
        n = normalize(p + float2(0.0001, 0.0001));
    }

    float strength = uRefractionPx * (1.0 + 0.45 * uPressBoost) * lensCurve;
    float2 refracted = fragCoord - n * strength;
    float disp = uDispersionPx * (0.4 + 0.6 * lensCurve);

    half4 cR = content.eval(refracted + n * disp);
    half4 cG = content.eval(refracted);
    half4 cB = content.eval(refracted - n * disp);
    return half4(cR.r, cG.g, cB.b, cG.a);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createRefractionBlurEffect(
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    refractionPx: Float,
    dispersionPx: Float,
    blurPx: Float,
    pressBoost: Float,
): androidx.compose.ui.graphics.RenderEffect {
    val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
        setFloatUniform("uSize", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
        setFloatUniform("uCornerRadius", cornerRadiusPx.coerceAtLeast(1f))
        setFloatUniform("uRefractionPx", refractionPx)
        setFloatUniform("uDispersionPx", dispersionPx)
        setFloatUniform("uPressBoost", pressBoost.coerceIn(0f, 1f))
    }
    val refractEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    val finalEffect = if (blurPx > 0.5f) {
        val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        RenderEffect.createChainEffect(refractEffect, blurEffect)
    } else {
        refractEffect
    }
    return finalEffect.asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurOnlyEffect(blurPx: Float): androidx.compose.ui.graphics.RenderEffect? {
    if (blurPx <= 0.5f) return null
    return RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        .asComposeRenderEffect()
}

/**
 * Reusable refractive liquid-glass container:
 * - Android 13+ (API 33+): live AGSL edge refraction + chromatic dispersion + light blur
 * - Android 12 (API 31–32): live GPU blur + specular rim
 * - Android < 12 or Reduce Transparency: solid/tinted high-contrast glass surface
 * - Connects to `tintAmount` ("clear to tinted" slider), `reduceTransparency`, `reduceMotion`,
 *   and throttles blur/refraction cleanly during fast scrolling to preserve refresh rate.
 */
@Composable
fun RefractiveGlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 31.dp,
    pressBoost: Float = 0f,
    isDark: Boolean = LocalIsDarkTheme.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val settings = LocalRustGlassSettings.current
    val backdrop = LocalRefractiveBackdrop.current
    val density = LocalDensity.current

    var rootPos by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(Pair(0f, 0f)) }

    val reduceTrans = settings.reduceTransparency
    val canSampleBackdrop = !reduceTrans && backdrop.layer != null && sizePx.first > 1f && sizePx.second > 1f
    val throttleFactor = if (backdrop.isFastScrolling) 0.35f else 1f

    // Connect "clear to tinted" slider: stronger dark tint & blur so background text never competes with labels
    val tintAlpha = if (reduceTrans) {
        0.96f
    } else {
        val minA = if (isDark) 0.58f else 0.52f
        val maxA = if (isDark) 0.90f else 0.90f
        minA + (maxA - minA) * settings.tintAmount
    }
    val tintColor = if (isDark) {
        Color(0xFF101218).copy(alpha = tintAlpha)
    } else {
        Color(0xFFF9FAFC).copy(alpha = tintAlpha)
    }

    val blurPx = with(density) { (12.dp * throttleFactor * (0.75f + 0.45f * settings.tintAmount)).toPx() }
    val refractPx = with(density) { (16.dp * throttleFactor * (1.15f - 0.55f * settings.tintAmount)).toPx() }
    val dispersionPx = with(density) { (2.2.dp * throttleFactor).toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }

    val renderEffect = remember(
        canSampleBackdrop,
        sizePx,
        cornerPx,
        refractPx,
        dispersionPx,
        blurPx,
        pressBoost,
    ) {
        if (!canSampleBackdrop) {
            null
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createRefractionBlurEffect(
                widthPx = sizePx.first,
                heightPx = sizePx.second,
                cornerRadiusPx = cornerPx,
                refractionPx = refractPx,
                dispersionPx = dispersionPx,
                blurPx = blurPx,
                pressBoost = pressBoost,
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            createBlurOnlyEffect(blurPx)
        } else {
            null
        }
    }

    val rimBrush = remember(isDark, settings.increaseContrast) {
        val boost = if (settings.increaseContrast) 1.35f else 1f
        Brush.verticalGradient(
            colorStops = if (isDark) {
                arrayOf(
                    0.00f to Color.White.copy(alpha = (0.46f * boost).coerceAtMost(0.9f)),
                    0.42f to Color.White.copy(alpha = (0.10f * boost).coerceAtMost(0.3f)),
                    1.00f to Color.White.copy(alpha = (0.28f * boost).coerceAtMost(0.6f)),
                )
            } else {
                arrayOf(
                    0.00f to Color.White.copy(alpha = 0.94f),
                    0.42f to Color.Black.copy(alpha = (0.09f * boost).coerceAtMost(0.25f)),
                    1.00f to Color.White.copy(alpha = 0.65f),
                )
            },
        )
    }

    val borderW = if (settings.increaseContrast) 1.25.dp else 0.85.dp

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                rootPos = coords.positionInRoot()
                sizePx = coords.size.width.toFloat() to coords.size.height.toFloat()
            }
            .clip(shape),
    ) {
        // Layer 1: Live refracted & blurred backdrop pixels behind this glass pill
        if (canSampleBackdrop && renderEffect != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.renderEffect = renderEffect
                    }
                    .drawWithContent {
                        val layer = backdrop.layer ?: return@drawWithContent
                        translate(left = -rootPos.x, top = -rootPos.y) {
                            drawLayer(layer)
                        }
                    },
            )
        }

        // Layer 2: Clear-to-tinted surface overlay + subtle top sheen + crisp rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tintColor)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.08f else 0.34f),
                            Color.Transparent,
                        ),
                    ),
                )
                .border(BorderStroke(borderW, rimBrush), shape),
            content = content,
        )
    }
}
