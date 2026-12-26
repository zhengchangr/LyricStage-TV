package com.lyricstage.tv.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class TvMoveDirection {
    NONE, LEFT, RIGHT, UP, DOWN
}

/**
 * Lock-free, zero-blocking tracker of the most recent physical D-Pad direction
 * captured in MainActivity.dispatchKeyEvent.
 */
object TvFocusDirectionBus {
    @Volatile
    var lastDirection: TvMoveDirection = TvMoveDirection.NONE
        private set

    @Volatile
    var lastTimestampMs: Long = 0L
        private set

    fun record(direction: TvMoveDirection) {
        lastDirection = direction
        lastTimestampMs = android.os.SystemClock.uptimeMillis()
    }

    fun recentDirection(windowMs: Long = 220L): TvMoveDirection {
        val age = android.os.SystemClock.uptimeMillis() - lastTimestampMs
        return if (age in 0..windowMs) lastDirection else TvMoveDirection.NONE
    }
}

/**
 * Holds live anisotropic liquid deformation channels for a focusable TV element:
 * - baseScale: steady focus magnification (1.0 -> 1.045)
 * - stretchX / stretchY: signed directional impulse (-1..+1) driving asymmetric stretch,
 *   volume-preserving perpendicular squash, inertial shift, dynamic corner morphing,
 *   and AGSL specular/refraction tracking.
 */
@Stable
class TvLiquidFocusState(
    val focusScale: Float = 1.045f,
    val horizontalStretchRatio: Float = 0.034f, // ~3.4% stretch along X
    val verticalStretchRatio: Float = 0.028f,   // ~2.8% stretch along Y (distinct vertical feel)
    val maxShiftPx: Float = 10f
) {
    val scaleAnim = Animatable(1f)
    val impulseXAnim = Animatable(0f) // -1 = pulled left, +1 = pulled right
    val impulseYAnim = Animatable(0f) // -1 = pulled up,   +1 = pulled down

    var lastActiveDirection by mutableStateOf(TvMoveDirection.NONE)
        internal set

    val currentScale: Float get() = scaleAnim.value
    val impulseX: Float get() = impulseXAnim.value
    val impulseY: Float get() = impulseYAnim.value

    /** Magnitude of active elastic deformation (0..1+) used to modulate AGSL lens refraction. */
    val deformationEnergy: Float
        get() = (abs(impulseX) + abs(impulseY)).coerceIn(0f, 1.25f)

    /**
     * Applies true non-uniform liquid stretch, perpendicular volume-conserving squash,
     * asymmetric pivot, and inertial translation inside any GraphicsLayerScope
     * (including AndroidLiquidGlass `drawBackdrop(layerBlock = ...)` for exact inverse sampling!).
     */
    fun applyToGraphicsLayer(scope: GraphicsLayerScope) {
        val ix = impulseX
        val iy = impulseY
        val absX = abs(ix)
        val absY = abs(iy)

        // Volume-conserving anisotropic deformation (distinct X vs Y response)
        val sx = currentScale * (1f + absX * horizontalStretchRatio - absY * (verticalStretchRatio * 0.42f))
        val sy = currentScale * (1f + absY * verticalStretchRatio - absX * (horizontalStretchRatio * 0.44f))

        // Asymmetric pivot opposite to pull direction so the leading edge stretches further
        val pivotX = (0.5f - ix * 0.24f).coerceIn(0.22f, 0.78f)
        val pivotY = (0.5f - iy * 0.24f).coerceIn(0.22f, 0.78f)

        scope.transformOrigin = TransformOrigin(pivotX, pivotY)
        scope.scaleX = sx
        scope.scaleY = sy
        scope.translationX = ix * maxShiftPx
        scope.translationY = iy * (maxShiftPx * 0.80f)
    }

    /**
     * Dynamically morphs corner radii along the pull direction so the AGSL glass silhouette
     * visibly stretches on the leading side and rounds slightly on the trailing side.
     */
    fun morphedShape(baseCornerRadius: Dp): RoundedCornerShape {
        val ix = impulseX
        val iy = impulseY
        if (abs(ix) < 0.01f && abs(iy) < 0.01f) {
            return RoundedCornerShape(baseCornerRadius)
        }
        // Keep pill shapes smoothly morphed without exceeding sensible bounds
        val base = baseCornerRadius.value.coerceAtMost(32f)
        val delta = base * 0.14f

        val tl = (base + (-ix * delta) + (-iy * delta)).coerceAtLeast(4f).dp
        val tr = (base + (ix * delta) + (-iy * delta)).coerceAtLeast(4f).dp
        val br = (base + (ix * delta) + (iy * delta)).coerceAtLeast(4f).dp
        val bl = (base + (-ix * delta) + (iy * delta)).coerceAtLeast(4f).dp
        return RoundedCornerShape(topStart = tl, topEnd = tr, bottomEnd = br, bottomStart = bl)
    }

    /**
     * Normalized highlight focal point shifted dynamically with the directional pull.
     */
    fun highlightCenterFraction(): Offset {
        val cx = (0.24f + impulseX * 0.32f).coerceIn(0.06f, 0.94f)
        val cy = (0.12f + impulseY * 0.34f).coerceIn(-0.18f, 0.88f)
        return Offset(cx, cy)
    }
}

/**
 * Remembers and drives the 2-phase Apple TV liquid focus animation:
 * - Phase 1 (~115ms): directional stretch impulse along real D-pad movement axis
 * - Phase 2 (~280ms): damped spring rebound settling smoothly into steady focus elevation
 * - Fast repeated key presses cleanly cancel & retarget from live values with zero stutter.
 */
@Composable
fun rememberTvLiquidFocusState(
    isFocused: Boolean,
    isPressed: Boolean = false,
    focusScale: Float = 1.045f,
    horizontalStretchRatio: Float = 0.034f,
    verticalStretchRatio: Float = 0.028f,
    maxShiftDp: Dp = 5.dp
): TvLiquidFocusState {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxShiftPx = with(density) { maxShiftDp.toPx() }
    val state = remember(focusScale, horizontalStretchRatio, verticalStretchRatio, maxShiftPx) {
        TvLiquidFocusState(
            focusScale = focusScale,
            horizontalStretchRatio = horizontalStretchRatio,
            verticalStretchRatio = verticalStretchRatio,
            maxShiftPx = maxShiftPx
        )
    }

    // Track press & steady focus scale smoothly
    LaunchedEffect(isFocused, isPressed) {
        val targetScale = when {
            isPressed -> 0.97f
            isFocused -> focusScale
            else -> 1.0f
        }
        if (isFocused && !isPressed) {
            val dir = TvFocusDirectionBus.recentDirection()
            state.lastActiveDirection = dir

            coroutineScope {
                // Smooth focus elevation
                launch {
                    state.scaleAnim.animateTo(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }

                // 2-phase directional liquid pull -> damped rebound
                when (dir) {
                    TvMoveDirection.LEFT, TvMoveDirection.RIGHT -> {
                        val sign = if (dir == TvMoveDirection.RIGHT) 1f else -1f
                        launch {
                            state.impulseYAnim.animateTo(0f, tween(90))
                        }
                        launch {
                            // Phase 1: 115ms directional pull
                            state.impulseXAnim.animateTo(
                                targetValue = sign,
                                animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing)
                            )
                            // Phase 2: ~290ms damped elastic rebound
                            state.impulseXAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.66f,
                                    stiffness = 260f
                                )
                            )
                        }
                    }

                    TvMoveDirection.UP, TvMoveDirection.DOWN -> {
                        val sign = if (dir == TvMoveDirection.DOWN) 1f else -1f
                        launch {
                            state.impulseXAnim.animateTo(0f, tween(90))
                        }
                        launch {
                            // Phase 1: 120ms vertical pull (distinct cadence from horizontal)
                            state.impulseYAnim.animateTo(
                                targetValue = sign,
                                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                            )
                            // Phase 2: ~310ms softer damped vertical rebound
                            state.impulseYAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.72f,
                                    stiffness = 230f
                                )
                            )
                        }
                    }

                    TvMoveDirection.NONE -> {
                        launch { state.impulseXAnim.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 320f)) }
                        launch { state.impulseYAnim.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 320f)) }
                    }
                }
            }
        } else {
            // Focus lost or pressed: smoothly return to rest without blocking next focus target
            coroutineScope {
                launch {
                    state.scaleAnim.animateTo(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                launch {
                    state.impulseXAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f)
                    )
                }
                launch {
                    state.impulseYAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f)
                    )
                }
            }
        }
    }

    return state
}

/**
 * Convenience modifier for non-backdrop cards/rows so they share the exact same
 * Apple TV anisotropic liquid focus physics + moving specular sheen.
 */
fun Modifier.tvLiquidFocusDeform(
    state: TvLiquidFocusState,
    isFocused: Boolean,
    sheenAlpha: Float = 0.11f
): Modifier = this
    .graphicsLayer {
        state.applyToGraphicsLayer(this)
    }
    .drawWithContent {
        drawContent()
        if (isFocused || state.deformationEnergy > 0.02f) {
            val centerFrac = state.highlightCenterFraction()
            val alpha = (if (isFocused) sheenAlpha else 0f) + state.deformationEnergy * 0.06f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = alpha.coerceAtMost(0.20f)),
                        Color.Transparent
                    ),
                    center = Offset(size.width * centerFrac.x, size.height * centerFrac.y),
                    radius = maxOf(size.width, size.height) * 0.75f
                ),
                blendMode = BlendMode.Screen
            )
        }
    }
