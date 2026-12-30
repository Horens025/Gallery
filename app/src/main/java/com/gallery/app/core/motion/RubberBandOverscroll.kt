package com.gallery.app.core.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Damped rubber-band overscroll modifier for lists and grids.
 * Uses pure GPU [graphicsLayer] translationY (zero layout passes) and springs back on release.
 */
fun Modifier.dampedRubberBandOverscroll(
    enabled: Boolean = true,
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (!enabled || reducedMotion) return@composed this

    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(offsetY.value) > 0.5f) {
                    val cur = offsetY.value
                    // Pulling back toward rest consumes scroll cleanly before list moves
                    if ((cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f)) {
                        val next = cur + available.y * 0.5f
                        val clamped = if ((cur > 0f && next < 0f) || (cur < 0f && next > 0f)) 0f else next
                        val consumedY = (clamped - cur) / 0.5f
                        scope.launch { offsetY.snapTo(clamped) }
                        return Offset(0f, consumedY)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 0.5f) {
                    val cur = offsetY.value
                    val resistance = 0.34f / (1f + abs(cur) / 180f)
                    val next = (cur + available.y * resistance).coerceIn(-140f, 140f)
                    scope.launch { offsetY.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (abs(offsetY.value) > 0.5f) {
                    offsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = 380f,
                            visibilityThreshold = 0.5f,
                        ),
                    )
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = offsetY.value
        }
}
