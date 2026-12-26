package com.lyricstage.tv.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

enum class TvMoveDirection {
    NONE, LEFT, RIGHT, UP, DOWN
}

enum class TvFocusVisualState {
    DEFAULT,
    FOCUSED,
    PRESSED
}

enum class TvFocusSurfaceStyle {
    GLASS,
    DARK_CARD,
    ARTWORK,
    LIGHT_PRIMARY
}

object TvFocusTokens {
    const val SCALE_STANDARD = 1.05f
    const val SCALE_COMPACT = 1.06f
    const val SCALE_CARD = 1.05f
    const val SCALE_ROW = 1.035f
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

object TvFocusDirectionBus {
    @Volatile
    var lastDirection: TvMoveDirection = TvMoveDirection.NONE
        private set

    fun record(direction: TvMoveDirection) {
        lastDirection = direction
    }
}

/**
 * Ultra-lightweight TV focus state:
 * Single GPU-only scale animation (0 coroutines launched per key press, 0 BlendMode layers,
 * 0 per-frame Brush allocations) for locked 60fps on low-power Xiaomi TV / Android TV hardware.
 */
@Stable
class TvLiquidFocusState(
    private val scaleState: State<Float>,
    val isFocused: Boolean,
    val isPressed: Boolean
) {
    val currentScale: Float get() = scaleState.value
    val focusProgress: Float get() = if (isFocused || isPressed) 1f else 0f
    val pressProgress: Float get() = if (isPressed) 1f else 0f
    val deformationEnergy: Float get() = 0f

    fun applyToGraphicsLayer(scope: GraphicsLayerScope) {
        val s = currentScale
        scope.scaleX = s
        scope.scaleY = s
    }

    fun morphedShape(baseCornerRadius: Dp): RoundedCornerShape = RoundedCornerShape(baseCornerRadius)

    fun highlightCenterFraction(): Offset = Offset(0.25f, 0.15f)
}

@Composable
fun rememberTvLiquidFocusState(
    isFocused: Boolean,
    isPressed: Boolean = false,
    focusScale: Float = TvFocusTokens.SCALE_STANDARD,
    horizontalStretchRatio: Float = 0f,
    verticalStretchRatio: Float = 0f,
    maxShiftDp: Dp = 0.dp
): TvLiquidFocusState {
    val targetScale = when {
        isPressed -> TvFocusTokens.SCALE_PRESSED
        isFocused -> focusScale
        else -> 1.0f
    }
    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "tvFocusScale"
    )
    return remember(scaleState, isFocused, isPressed) {
        TvLiquidFocusState(scaleState = scaleState, isFocused = isFocused, isPressed = isPressed)
    }
}

/**
 * Minimal-overdraw focus backdrop: 1 shadow rect + (for white buttons) 1 dark collar & 1 white outer ring.
 */
internal fun DrawScope.drawTvFocusBackdropHalo(
    cornerRadius: Dp,
    focusProgress: Float,
    pressProgress: Float,
    energy: Float,
    style: TvFocusSurfaceStyle
) {
    if (focusProgress <= 0.01f) return
    val rawR = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)

    if (style == TvFocusSurfaceStyle.LIGHT_PRIMARY) {
        val gapPx = TvFocusTokens.OUTER_RING_GAP.toPx()
        val ringPx = TvFocusTokens.OUTER_RING_WIDTH.toPx()

        drawRoundRect(
            color = Color(0xE0101218),
            topLeft = Offset(-gapPx, -gapPx),
            size = Size(size.width + gapPx * 2f, size.height + gapPx * 2f),
            cornerRadius = CornerRadius(rawR + gapPx, rawR + gapPx),
            style = Stroke(width = gapPx * 1.4f)
        )

        val ringExpand = gapPx + ringPx * 0.55f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(-ringExpand, -ringExpand),
            size = Size(size.width + ringExpand * 2f, size.height + ringExpand * 2f),
            cornerRadius = CornerRadius(rawR + ringExpand, rawR + ringExpand),
            style = Stroke(width = ringPx)
        )
    } else {
        val spread = 4.dp.toPx()
        val yOff = 4.dp.toPx()
        val shadowR = rawR + spread * 0.5f
        drawRoundRect(
            color = Color(0x55000000),
            topLeft = Offset(-spread, yOff),
            size = Size(size.width + spread * 2f, size.height + spread),
            cornerRadius = CornerRadius(shadowR, shadowR)
        )
    }
}

/**
 * Minimal-overdraw crisp focus rim: zero BlendMode.Screen, zero per-frame Brush allocations.
 */
internal fun DrawScope.drawTvFocusRimAndSheen(
    cornerRadius: Dp,
    state: TvLiquidFocusState,
    style: TvFocusSurfaceStyle,
    sheenAlpha: Float = 0.08f,
    drawSheen: Boolean = true
) {
    if (!state.isFocused && !state.isPressed) return

    val rawR = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val cr = CornerRadius(rawR, rawR)

    if (style == TvFocusSurfaceStyle.LIGHT_PRIMARY) {
        if (state.isPressed) {
            drawRoundRect(color = Color(0x1A000000), cornerRadius = cr)
        }
        return
    }

    if (drawSheen) {
        drawRoundRect(
            color = Color.White.copy(alpha = if (state.isPressed) 0.14f else sheenAlpha * 0.65f),
            cornerRadius = cr
        )
    }

    val rimWidthPx = TvFocusTokens.RIM_WIDTH.toPx()
    if (style == TvFocusSurfaceStyle.ARTWORK) {
        val outOffset = rimWidthPx * 0.55f
        drawRoundRect(
            color = Color(0x99000000),
            topLeft = Offset(-outOffset, -outOffset),
            size = Size(size.width + outOffset * 2f, size.height + outOffset * 2f),
            cornerRadius = CornerRadius(rawR + outOffset, rawR + outOffset),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    val inset = rimWidthPx * 0.5f
    drawRoundRect(
        color = Color.White.copy(alpha = if (state.isPressed) 1.0f else 0.92f),
        topLeft = Offset(inset, inset),
        size = Size((size.width - rimWidthPx).coerceAtLeast(1f), (size.height - rimWidthPx).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((rawR - inset).coerceAtLeast(2f), (rawR - inset).coerceAtLeast(2f)),
        style = Stroke(width = rimWidthPx)
    )
}

fun Modifier.tvFocusVisual(
    state: TvLiquidFocusState,
    cornerRadius: Dp = 16.dp,
    style: TvFocusSurfaceStyle = TvFocusSurfaceStyle.DARK_CARD,
    sheenAlpha: Float = 0.08f,
    drawRimOverlay: Boolean = true,
    isFocused: Boolean = state.isFocused || state.isPressed
): Modifier = this
    .zIndex(if (isFocused) 12f else 0f)
    .graphicsLayer {
        state.applyToGraphicsLayer(this)
    }
    .drawBehind {
        if (state.isFocused || state.isPressed) {
            drawTvFocusBackdropHalo(
                cornerRadius = cornerRadius,
                focusProgress = 1f,
                pressProgress = state.pressProgress,
                energy = 0f,
                style = style
            )
        }
    }
    .drawWithContent {
        drawContent()
        if (drawRimOverlay && (state.isFocused || state.isPressed)) {
            drawTvFocusRimAndSheen(
                cornerRadius = cornerRadius,
                state = state,
                style = style,
                sheenAlpha = sheenAlpha
            )
        }
    }

fun Modifier.tvLiquidFocusDeform(
    state: TvLiquidFocusState,
    isFocused: Boolean,
    cornerRadius: Dp = 16.dp,
    style: TvFocusSurfaceStyle = TvFocusSurfaceStyle.DARK_CARD,
    sheenAlpha: Float = 0.08f
): Modifier = this.tvFocusVisual(
    state = state,
    cornerRadius = cornerRadius,
    style = style,
    sheenAlpha = sheenAlpha,
    isFocused = isFocused
)
