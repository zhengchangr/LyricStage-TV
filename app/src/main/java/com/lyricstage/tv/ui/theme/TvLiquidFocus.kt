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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class TvMoveDirection {
    NONE, LEFT, RIGHT, UP, DOWN
}

/**
 * Explicit 3-state interaction model for every focusable Android TV component.
 */
enum class TvFocusVisualState {
    DEFAULT,
    FOCUSED,
    PRESSED
}

/**
 * Surface contrast profiles so focus rings remain unmistakably legible from 10ft
 * on dark backgrounds, translucent Liquid Glass, light album covers, AND white buttons.
 */
enum class TvFocusSurfaceStyle {
    /** Translucent Liquid Glass pills/bars/orbs */
    GLASS,
    /** Dark cards, rows, and chips */
    DARK_CARD,
    /** Album artwork cards (may contain pure-white or very bright photography) */
    ARTWORK,
    /** Light/white primary buttons & active white chips (needs outer dark gap + bright ring) */
    LIGHT_PRIMARY
}

/**
 * Unified Android TV D-pad Focus Visual System tokens.
 */
object TvFocusTokens {
    const val SCALE_STANDARD = 1.05f
    const val SCALE_COMPACT = 1.06f
    const val SCALE_CARD = 1.05f
    const val SCALE_ROW = 1.04f
    const val SCALE_PRESSED = 0.965f

    val RIM_WIDTH: Dp = 2.4.dp
    val OUTER_RING_GAP: Dp = 2.2.dp
    val OUTER_RING_WIDTH: Dp = 2.4.dp

    fun primaryContentColor(
        isFocused: Boolean,
        isActive: Boolean = false,
        defaultAlpha: Float = 0.72f
    ): Color = when {
        isFocused -> Color.White
        isActive -> Color.White.copy(alpha = 0.95f)
        else -> Color.White.copy(alpha = defaultAlpha)
    }

    fun secondaryContentColor(
        isFocused: Boolean,
        defaultAlpha: Float = 0.52f
    ): Color = Color.White.copy(alpha = if (isFocused) 0.84f else defaultAlpha)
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
 * Holds live anisotropic liquid deformation & focus luminance channels for a focusable TV element:
 * - scaleAnim: steady focus magnification (1.0 -> 1.04..1.06, pressed -> 0.965)
 * - focusProgressAnim: 0..1 smooth focus visual intensity (rim, shadow, luminance)
 * - pressProgressAnim: 0..1 crisp OK-button press feedback
 * - impulseX / impulseY: signed directional impulse (-1..+1) driving asymmetric stretch,
 *   volume-preserving perpendicular squash, inertial shift, dynamic corner morphing,
 *   and AGSL specular/refraction tracking.
 */
@Stable
class TvLiquidFocusState(
    val focusScale: Float = TvFocusTokens.SCALE_STANDARD,
    val horizontalStretchRatio: Float = 0.034f,
    val verticalStretchRatio: Float = 0.028f,
    val maxShiftPx: Float = 10f
) {
    val scaleAnim = Animatable(1f)
    val focusProgressAnim = Animatable(0f)
    val pressProgressAnim = Animatable(0f)
    val impulseXAnim = Animatable(0f) // -1 = pulled left, +1 = pulled right
    val impulseYAnim = Animatable(0f) // -1 = pulled up,   +1 = pulled down

    var lastActiveDirection by mutableStateOf(TvMoveDirection.NONE)
        internal set

    var visualState by mutableStateOf(TvFocusVisualState.DEFAULT)
        internal set

    val currentScale: Float get() = scaleAnim.value
    val focusProgress: Float get() = focusProgressAnim.value.coerceIn(0f, 1f)
    val pressProgress: Float get() = pressProgressAnim.value.coerceIn(0f, 1f)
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

        // Subtle floating lift when focused (recedes gently on press)
        val floatLiftPx = -2.5f * focusProgress * (1f - pressProgress * 0.8f)

        scope.transformOrigin = TransformOrigin(pivotX, pivotY)
        scope.scaleX = sx
        scope.scaleY = sy
        scope.translationX = ix * maxShiftPx
        scope.translationY = iy * (maxShiftPx * 0.80f) + floatLiftPx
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
        val cx = (0.26f + impulseX * 0.34f).coerceIn(0.06f, 0.94f)
        val cy = (0.14f + impulseY * 0.34f).coerceIn(-0.14f, 0.88f)
        return Offset(cx, cy)
    }
}

/**
 * Remembers and drives the unified Android TV 3-state (Default / Focused / Pressed)
 * liquid focus physics:
 * - Phase 1 (~115ms): directional stretch impulse along real D-pad movement axis
 * - Phase 2 (~280ms): damped spring rebound settling smoothly into steady 1.04-1.06x focus float
 * - Pressed (OK key): crisp tactile 0.965x compression + subtle inner flash
 * - Fast repeated key presses cleanly cancel & retarget from live values with zero stutter.
 */
@Composable
fun rememberTvLiquidFocusState(
    isFocused: Boolean,
    isPressed: Boolean = false,
    focusScale: Float = TvFocusTokens.SCALE_STANDARD,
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

    LaunchedEffect(isFocused, isPressed) {
        state.visualState = when {
            isPressed -> TvFocusVisualState.PRESSED
            isFocused -> TvFocusVisualState.FOCUSED
            else -> TvFocusVisualState.DEFAULT
        }

        val targetScale = when {
            isPressed -> TvFocusTokens.SCALE_PRESSED
            isFocused -> focusScale
            else -> 1.0f
        }
        val targetFocusProgress = if (isFocused || isPressed) 1.0f else 0.0f
        val targetPressProgress = if (isPressed) 1.0f else 0.0f

        if (isFocused && !isPressed) {
            val dir = TvFocusDirectionBus.recentDirection()
            state.lastActiveDirection = dir

            coroutineScope {
                launch {
                    state.focusProgressAnim.animateTo(
                        targetValue = targetFocusProgress,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    state.pressProgressAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 110)
                    )
                }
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
                        launch { state.impulseYAnim.animateTo(0f, tween(90)) }
                        launch {
                            state.impulseXAnim.animateTo(
                                targetValue = sign,
                                animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing)
                            )
                            state.impulseXAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.66f, stiffness = 260f)
                            )
                        }
                    }

                    TvMoveDirection.UP, TvMoveDirection.DOWN -> {
                        val sign = if (dir == TvMoveDirection.DOWN) 1f else -1f
                        launch { state.impulseXAnim.animateTo(0f, tween(90)) }
                        launch {
                            state.impulseYAnim.animateTo(
                                targetValue = sign,
                                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                            )
                            state.impulseYAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 230f)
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
            coroutineScope {
                launch {
                    state.focusProgressAnim.animateTo(
                        targetValue = targetFocusProgress,
                        animationSpec = tween(durationMillis = if (isPressed) 80 else 170)
                    )
                }
                launch {
                    state.pressProgressAnim.animateTo(
                        targetValue = targetPressProgress,
                        animationSpec = tween(durationMillis = 70)
                    )
                }
                launch {
                    state.scaleAnim.animateTo(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = if (isPressed) Spring.StiffnessHigh else Spring.StiffnessMedium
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
 * Draws the shared soft floating shadow & outer contrast halo behind any focused element.
 */
internal fun DrawScope.drawTvFocusBackdropHalo(
    cornerRadius: Dp,
    focusProgress: Float,
    pressProgress: Float,
    energy: Float,
    style: TvFocusSurfaceStyle
) {
    if (focusProgress <= 0.01f) return
    val p = focusProgress
    val liftFactor = 1f - pressProgress * 0.55f
    val rawR = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)

    // 1. Soft 2-layer floating elevation shadow underneath (lean fill-rate for TV GPUs)
    val shadowLayers = 2
    for (i in 1..shadowLayers) {
        val spread = (4.5.dp.toPx() * i) * p * liftFactor
        val yOffset = (3.5.dp.toPx() * i) * p * liftFactor
        val alpha = (0.24f / i) * p * liftFactor
        val r = (rawR + spread * 0.65f)
        drawRoundRect(
            color = Color.Black.copy(alpha = alpha),
            topLeft = Offset(-spread, -spread * 0.45f + yOffset),
            size = Size(size.width + spread * 2f, size.height + spread * 2f),
            cornerRadius = CornerRadius(r, r)
        )
    }

    // 2. Subtle outer luminous bloom so focus pops on dark TV scenes
    val bloomSpread = (4.5.dp.toPx() + 1.5.dp.toPx() * energy) * p
    val bloomR = rawR + bloomSpread * 0.7f
    drawRoundRect(
        color = Color.White.copy(alpha = (0.11f + energy * 0.05f) * p),
        topLeft = Offset(-bloomSpread, -bloomSpread),
        size = Size(size.width + bloomSpread * 2f, size.height + bloomSpread * 2f),
        cornerRadius = CornerRadius(bloomR, bloomR)
    )

    // 3. For LIGHT_PRIMARY (white buttons / active white chips):
    //    Classic tvOS double-contrast outer ring (dark gap + crisp pure white outer ring)
    if (style == TvFocusSurfaceStyle.LIGHT_PRIMARY) {
        val gapPx = TvFocusTokens.OUTER_RING_GAP.toPx()
        val ringPx = TvFocusTokens.OUTER_RING_WIDTH.toPx()

        // Dark separation collar directly outside the white surface
        val darkExpand = gapPx
        drawRoundRect(
            color = Color(0xFF101218).copy(alpha = 0.88f * p),
            topLeft = Offset(-darkExpand, -darkExpand),
            size = Size(size.width + darkExpand * 2f, size.height + darkExpand * 2f),
            cornerRadius = CornerRadius(rawR + darkExpand, rawR + darkExpand),
            style = Stroke(width = gapPx * 1.4f)
        )

        // Crisp luminous white outer focus ring
        val ringExpand = gapPx + ringPx * 0.55f
        drawRoundRect(
            color = Color.White.copy(alpha = (0.95f * p).coerceAtMost(1f)),
            topLeft = Offset(-ringExpand, -ringExpand),
            size = Size(size.width + ringExpand * 2f, size.height + ringExpand * 2f),
            cornerRadius = CornerRadius(rawR + ringExpand, rawR + ringExpand),
            style = Stroke(width = ringPx)
        )
    }
}

/**
 * Draws the synchronized directional specular glass sheen + dual-contrast crisp luminous rim
 * over any focused element (used by both AGSL LiquidGlassSurface and non-backdrop cards/rows).
 */
internal fun DrawScope.drawTvFocusRimAndSheen(
    cornerRadius: Dp,
    state: TvLiquidFocusState,
    style: TvFocusSurfaceStyle,
    sheenAlpha: Float = 0.13f,
    drawSheen: Boolean = true
) {
    val p = state.focusProgress
    val press = state.pressProgress
    val energy = state.deformationEnergy
    if (p <= 0.01f && energy <= 0.02f) return

    val rawR = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val cr = CornerRadius(rawR, rawR)
    val centerFrac = state.highlightCenterFraction()

    // 1. Directional luminous specular wash (keeps Liquid Glass translucent, never solid fill)
    if (drawSheen && style != TvFocusSurfaceStyle.LIGHT_PRIMARY) {
        val alpha = (sheenAlpha * p + energy * 0.06f + press * 0.07f).coerceAtMost(0.26f)
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = alpha),
                    Color.White.copy(alpha = alpha * 0.35f),
                    Color.Transparent
                ),
                center = Offset(size.width * centerFrac.x, size.height * centerFrac.y),
                radius = maxOf(size.width, size.height) * 0.82f
            ),
            cornerRadius = cr,
            blendMode = BlendMode.Screen
        )
    } else if (style == TvFocusSurfaceStyle.LIGHT_PRIMARY && press > 0.02f) {
        // Subtle tactile dim on white primary button press
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.10f * press),
            cornerRadius = cr
        )
    }

    if (p <= 0.01f || style == TvFocusSurfaceStyle.LIGHT_PRIMARY) return

    // 2. Dual-contrast outer dark hairline for ARTWORK / GLASS so bright album covers still show a sharp edge
    val rimWidthPx = TvFocusTokens.RIM_WIDTH.toPx() + (0.35.dp.toPx() * energy)
    if (style == TvFocusSurfaceStyle.ARTWORK || style == TvFocusSurfaceStyle.GLASS) {
        val outerContourWidth = 1.6.dp.toPx()
        val outOffset = rimWidthPx * 0.55f
        drawRoundRect(
            color = Color.Black.copy(alpha = (if (style == TvFocusSurfaceStyle.ARTWORK) 0.58f else 0.38f) * p),
            topLeft = Offset(-outOffset, -outOffset),
            size = Size(size.width + outOffset * 2f, size.height + outOffset * 2f),
            cornerRadius = CornerRadius(rawR + outOffset, rawR + outOffset),
            style = Stroke(width = outerContourWidth)
        )
    }

    // 3. Crisp, restrained directional luminous edge highlight (clearly visible from 10ft!)
    val leadAlpha = ((0.94f + energy * 0.06f) * p).coerceAtMost(1.0f)
    val midAlpha = (0.72f * p).coerceAtMost(0.86f)
    val trailAlpha = (0.52f * p).coerceAtMost(0.72f)

    val startOffset = Offset(size.width * centerFrac.x, size.height * centerFrac.y)
    val endOffset = Offset(size.width * (1f - centerFrac.x), size.height * (1f - centerFrac.y))

    val inset = rimWidthPx * 0.5f
    drawRoundRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = leadAlpha),
                0.45f to Color.White.copy(alpha = midAlpha),
                1.0f to Color.White.copy(alpha = trailAlpha)
            ),
            start = startOffset,
            end = endOffset
        ),
        topLeft = Offset(inset, inset),
        size = Size((size.width - rimWidthPx).coerceAtLeast(1f), (size.height - rimWidthPx).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((rawR - inset).coerceAtLeast(2f), (rawR - inset).coerceAtLeast(2f)),
        style = Stroke(width = rimWidthPx)
    )
}

/**
 * Unified Android TV D-pad Focus Visual modifier for all non-AGSL-backdrop interactive components
 * (cards, rows, chips, artwork, dock orbs, primary white pills).
 * Combines:
 * - Z-index elevation so focused items float cleanly above siblings
 * - Anisotropic elastic stretch & 1.04-1.06x magnification (`TvLiquidFocusState`)
 * - Soft floating shadow + outer contrast halo
 * - Directional luminous specular sheen + dual-contrast crisp focus rim
 */
fun Modifier.tvFocusVisual(
    state: TvLiquidFocusState,
    cornerRadius: Dp = 16.dp,
    style: TvFocusSurfaceStyle = TvFocusSurfaceStyle.DARK_CARD,
    sheenAlpha: Float = 0.13f,
    drawRimOverlay: Boolean = true,
    isFocused: Boolean = state.visualState != TvFocusVisualState.DEFAULT
): Modifier = this
    .zIndex(if (isFocused) 12f else 0f)
    .graphicsLayer {
        state.applyToGraphicsLayer(this)
    }
    .drawBehind {
        drawTvFocusBackdropHalo(
            cornerRadius = cornerRadius,
            focusProgress = state.focusProgress,
            pressProgress = state.pressProgress,
            energy = state.deformationEnergy,
            style = style
        )
    }
    .drawWithContent {
        drawContent()
        if (drawRimOverlay) {
            drawTvFocusRimAndSheen(
                cornerRadius = cornerRadius,
                state = state,
                style = style,
                sheenAlpha = sheenAlpha
            )
        }
    }

/**
 * Backwards-compatible alias forwarding to the unified `tvFocusVisual` system.
 */
fun Modifier.tvLiquidFocusDeform(
    state: TvLiquidFocusState,
    isFocused: Boolean,
    cornerRadius: Dp = 16.dp,
    style: TvFocusSurfaceStyle = TvFocusSurfaceStyle.DARK_CARD,
    sheenAlpha: Float = 0.13f
): Modifier = this.tvFocusVisual(
    state = state,
    cornerRadius = cornerRadius,
    style = style,
    sheenAlpha = sheenAlpha
)
