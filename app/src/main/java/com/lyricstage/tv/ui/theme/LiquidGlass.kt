package com.lyricstage.tv.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow

/**
 * Shared real-time LayerBackdrop recorded from the underlying scrollable scene.
 */
val LocalLiquidBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * Ambient color sampled from current artwork / scene for subtle optical color warmth.
 */
val LocalAmbientGlassColor = compositionLocalOf { Color(0xFF8FA8C8) }

/**
 * Distinct physical glass tiers powered by Kyant0/AndroidLiquidGlass AGSL shaders:
 * - Real-time GraphicsLayer background sampling
 * - Vibrant color percolation (`vibrancy()`)
 * - Restrained Gaussian blur so underlying album art & colors remain recognizable
 * - True AGSL edge lens refraction + chromatic dispersion (`lens()`)
 * - Asymmetric ambient highlight (`HighlightStyle.Ambient`) + unified TV D-pad focus rim
 */
enum class GlassTier(
    val blurRadius: Dp,
    val refractionHeight: Dp,
    val refractionAmount: Dp,
    val surfaceVeilAlpha: Float,
    val ambientBleedAlpha: Float,
    val specularAlpha: Float,
    val highlightWidth: Dp,
    val highlightAlpha: Float,
    val shadowAlpha: Float,
    val chromaticAberration: Boolean
) {
    /** Tier 1: Top Navigation Bar — crisp floating optical capsule tuned for 60fps TV GPUs. */
    NAVIGATION(
        blurRadius = 8.dp,
        refractionHeight = 13.dp,
        refractionAmount = 20.dp,
        surfaceVeilAlpha = 0.055f,
        ambientBleedAlpha = 0.045f,
        specularAlpha = 0.075f,
        highlightWidth = 0.75.dp,
        highlightAlpha = 0.44f,
        shadowAlpha = 0.09f,
        chromaticAberration = false
    ),

    /** Tier 2: Bottom Playback Control Dock — smooth real-time AGSL glass for TV hardware. */
    DOCK(
        blurRadius = 7.dp,
        refractionHeight = 18.dp,
        refractionAmount = 28.dp,
        surfaceVeilAlpha = 0.025f,
        ambientBleedAlpha = 0.035f,
        specularAlpha = 0.06f,
        highlightWidth = 0.55.dp,
        highlightAlpha = 0.36f,
        shadowAlpha = 0.08f,
        chromaticAberration = false
    ),

    /** Tier 2b: Individual optical controls inside the dock or floating overlays. */
    CONTROL_ORB(
        blurRadius = 6.dp,
        refractionHeight = 10.dp,
        refractionAmount = 16.dp,
        surfaceVeilAlpha = 0.06f,
        ambientBleedAlpha = 0.04f,
        specularAlpha = 0.075f,
        highlightWidth = 0.75.dp,
        highlightAlpha = 0.52f,
        shadowAlpha = 0.06f,
        chromaticAberration = false
    ),

    /** Floating lightweight pills, search bar, stage switcher, and modal sheets. */
    FLOATING_PILL(
        blurRadius = 8.dp,
        refractionHeight = 12.dp,
        refractionAmount = 18.dp,
        surfaceVeilAlpha = 0.05f,
        ambientBleedAlpha = 0.045f,
        specularAlpha = 0.075f,
        highlightWidth = 0.75.dp,
        highlightAlpha = 0.42f,
        shadowAlpha = 0.08f,
        chromaticAberration = false
    )
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    tier: GlassTier = GlassTier.FLOATING_PILL,
    cornerRadius: Dp = 26.dp,
    useBackdropBlur: Boolean = true,
    isFocused: Boolean = false,
    isPressed: Boolean = false,
    isSelected: Boolean = false,
    ambientOverride: Color? = null,
    focusState: TvLiquidFocusState? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val backdrop = if (useBackdropBlur) LocalLiquidBackdrop.current else null
    val rawAmbient = ambientOverride ?: LocalAmbientGlassColor.current
    val ambientColor by animateColorAsState(
        targetValue = rawAmbient,
        animationSpec = tween(durationMillis = 850),
        label = "glassAmbientColor"
    )

    val staticFocusFactor by animateFloatAsState(
        targetValue = when {
            focusState != null -> 0f // driven in draw phase by focusState without recomposition
            isPressed -> 1.0f
            isFocused -> 1.0f
            isSelected -> 0.45f
            else -> 0.0f
        },
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
        label = "glassFocusFactor"
    )

    val baseShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val glassModifier = if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .zIndex(if (isFocused || isPressed) 12f else 0f)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { baseShape },
                layerBlock = if (focusState != null) {
                    { focusState.applyToGraphicsLayer(this) }
                } else {
                    null
                },
                effects = {
                    // Constant per-tier AGSL RenderEffect so the GPU shader is cached at 60fps
                    vibrancy()
                    blur(tier.blurRadius.toPx())
                    lens(
                        refractionHeight = tier.refractionHeight.toPx(),
                        refractionAmount = tier.refractionAmount.toPx(),
                        depthEffect = true,
                        chromaticAberration = tier.chromaticAberration
                    )
                },
                highlight = {
                    val fp = focusState?.focusProgress ?: staticFocusFactor
                    Highlight(
                        width = tier.highlightWidth + (0.75.dp * fp),
                        blurRadius = 0.9.dp,
                        alpha = (tier.highlightAlpha + fp * 0.40f).coerceAtMost(0.92f),
                        style = HighlightStyle.Ambient
                    )
                },
                shadow = {
                    val fp = focusState?.focusProgress ?: staticFocusFactor
                    val pp = focusState?.pressProgress ?: if (isPressed) 1f else 0f
                    val lift = 1f - pp * 0.45f
                    Shadow(
                        radius = 14.dp + (10.dp * fp * lift),
                        color = Color.Black.copy(
                            alpha = (tier.shadowAlpha + fp * 0.20f * lift).coerceAtMost(0.32f)
                        )
                    )
                },
                onDrawSurface = {
                    val fp = focusState?.focusProgress ?: staticFocusFactor
                    val pp = focusState?.pressProgress ?: if (isPressed) 1f else 0f
                    val energy = focusState?.deformationEnergy ?: 0f
                    // Elevated glass luminance on focus while keeping full AGSL transparency
                    drawRect(
                        Color.White.copy(
                            alpha = tier.surfaceVeilAlpha + fp * 0.11f + pp * 0.05f + energy * 0.025f
                        )
                    )

                    // Specular highlight tracks directional pull across the curved glass surface
                    val centerFrac = focusState?.highlightCenterFraction() ?: Offset(0.24f, -0.14f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(
                                    alpha = (tier.specularAlpha + fp * 0.12f + energy * 0.06f).coerceAtMost(0.32f)
                                ),
                                ambientColor.copy(alpha = tier.ambientBleedAlpha + fp * 0.03f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * centerFrac.x, size.height * centerFrac.y),
                            radius = maxOf(size.width * 0.72f, size.height * 1.15f)
                        ),
                        blendMode = BlendMode.Screen
                    )

                    // Unified 10ft crisp directional focus rim synced with AGSL glass surface
                    if (focusState != null) {
                        drawTvFocusRimAndSheen(
                            cornerRadius = cornerRadius,
                            state = focusState,
                            style = TvFocusSurfaceStyle.GLASS,
                            drawSheen = false
                        )
                    } else if (fp > 0.02f) {
                        val rimWidthPx = TvFocusTokens.RIM_WIDTH.toPx()
                        val rawR = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                        val inset = rimWidthPx * 0.5f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f * fp),
                                    Color.White.copy(alpha = 0.62f * fp)
                                )
                            ),
                            topLeft = Offset(inset, inset),
                            size = androidx.compose.ui.geometry.Size(
                                (size.width - rimWidthPx).coerceAtLeast(1f),
                                (size.height - rimWidthPx).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius((rawR - inset).coerceAtLeast(2f), (rawR - inset).coerceAtLeast(2f)),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = rimWidthPx)
                        )
                    }
                }
            )
    } else {
        // Graceful fallback for local non-sampled elements (e.g., Hero inner pills) or Android < 12
        Modifier
            .zIndex(if (isFocused || isPressed) 12f else 0f)
            .then(
                if (focusState != null) {
                    Modifier.graphicsLayer { focusState.applyToGraphicsLayer(this) }
                } else {
                    Modifier
                }
            )
            .drawBehind {
                val fp = focusState?.focusProgress ?: staticFocusFactor
                val pp = focusState?.pressProgress ?: if (isPressed) 1f else 0f
                drawTvFocusBackdropHalo(
                    cornerRadius = cornerRadius,
                    focusProgress = fp,
                    pressProgress = pp,
                    energy = focusState?.deformationEnergy ?: 0f,
                    style = TvFocusSurfaceStyle.GLASS
                )
            }
            .drawWithContent {
                drawContent()
                if (focusState != null) {
                    drawTvFocusRimAndSheen(
                        cornerRadius = cornerRadius,
                        state = focusState,
                        style = TvFocusSurfaceStyle.GLASS,
                        sheenAlpha = 0.14f
                    )
                }
            }
            .clip(baseShape)
            .drawBehind {
                val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                val cr = CornerRadius(r, r)
                val fp = focusState?.focusProgress ?: staticFocusFactor
                val pp = focusState?.pressProgress ?: if (isPressed) 1f else 0f
                val energy = focusState?.deformationEnergy ?: 0f
                val centerFrac = focusState?.highlightCenterFraction() ?: Offset(0.24f, -0.14f)
                drawRoundRect(
                    color = Color(0xFF1A1E28).copy(alpha = 0.36f + fp * 0.12f),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.11f + fp * 0.13f + pp * 0.05f + energy * 0.05f),
                            ambientColor.copy(alpha = 0.06f + fp * 0.03f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * centerFrac.x, size.height * centerFrac.y),
                        radius = maxOf(size.width * 0.74f, size.height * 1.15f)
                    ),
                    cornerRadius = cr
                )
            }
    }

    Box(
        modifier = modifier
            .then(glassModifier)
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tier: GlassTier = GlassTier.FLOATING_PILL,
    cornerRadius: Dp = 999.dp,
    useBackdropBlur: Boolean = true,
    isSelected: Boolean = false,
    ambientOverride: Color? = null,
    focusScale: Float = TvFocusTokens.SCALE_STANDARD,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = focusScale
    )

    LiquidGlassSurface(
        modifier = modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        ),
        tier = tier,
        cornerRadius = cornerRadius,
        useBackdropBlur = useBackdropBlur,
        isFocused = isFocused,
        isPressed = isPressed,
        isSelected = isSelected,
        ambientOverride = ambientOverride,
        focusState = focusState,
        contentPadding = contentPadding,
        contentAlignment = Alignment.Center
    ) {
        content(isFocused)
    }
}
