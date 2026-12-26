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
    /** Tier 1: Top Navigation Bar — crisp floating optical capsule with natural refraction. */
    NAVIGATION(
        blurRadius = 11.dp,
        refractionHeight = 14.dp,
        refractionAmount = 22.dp,
        surfaceVeilAlpha = 0.055f,
        ambientBleedAlpha = 0.045f,
        specularAlpha = 0.075f,
        highlightWidth = 0.75.dp,
        highlightAlpha = 0.44f,
        shadowAlpha = 0.09f,
        chromaticAberration = true
    ),

    /** Tier 2: Bottom Playback Control Dock — Round 1 optical tuning. */
    DOCK(
        blurRadius = 8.5.dp,
        refractionHeight = 20.5.dp,
        refractionAmount = 34.5.dp,
        surfaceVeilAlpha = 0.02f,
        ambientBleedAlpha = 0.035f,
        specularAlpha = 0.06f,
        highlightWidth = 0.55.dp,
        highlightAlpha = 0.36f,
        shadowAlpha = 0.08f,
        chromaticAberration = true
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
        blurRadius = 12.dp,
        refractionHeight = 13.dp,
        refractionAmount = 20.dp,
        surfaceVeilAlpha = 0.05f,
        ambientBleedAlpha = 0.045f,
        specularAlpha = 0.075f,
        highlightWidth = 0.75.dp,
        highlightAlpha = 0.42f,
        shadowAlpha = 0.08f,
        chromaticAberration = true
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

    val animatedFocusFactor by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.12f
            isFocused -> 1.0f
            isSelected -> 0.45f
            else -> 0.0f
        },
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
        label = "glassFocusFactor"
    )

    val liveFocusProgress = focusState?.focusProgress ?: animatedFocusFactor.coerceIn(0f, 1f)
    val livePressProgress = focusState?.pressProgress ?: if (isPressed) 1f else 0f
    val baseShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val glassModifier = if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .zIndex(if (liveFocusProgress > 0.05f) 12f * liveFocusProgress else 0f)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { focusState?.morphedShape(cornerRadius) ?: baseShape },
                layerBlock = if (focusState != null) {
                    { focusState.applyToGraphicsLayer(this) }
                } else {
                    null
                },
                effects = {
                    val energy = focusState?.deformationEnergy ?: 0f
                    val focusBoost = liveFocusProgress * 0.12f
                    vibrancy()
                    blur(tier.blurRadius.toPx())
                    lens(
                        refractionHeight = tier.refractionHeight.toPx() * (1f + focusBoost + energy * 0.18f),
                        refractionAmount = tier.refractionAmount.toPx() * (1f + focusBoost + energy * 0.22f),
                        depthEffect = true,
                        chromaticAberration = tier.chromaticAberration
                    )
                },
                highlight = {
                    val energy = focusState?.deformationEnergy ?: 0f
                    Highlight(
                        width = tier.highlightWidth + (0.85.dp * liveFocusProgress) + (0.30.dp * energy),
                        blurRadius = 1.0.dp,
                        alpha = (tier.highlightAlpha + liveFocusProgress * 0.42f + energy * 0.14f).coerceAtMost(0.94f),
                        style = HighlightStyle.Ambient
                    )
                },
                shadow = {
                    val energy = focusState?.deformationEnergy ?: 0f
                    val lift = 1f - livePressProgress * 0.45f
                    Shadow(
                        radius = 16.dp + (12.dp * liveFocusProgress * lift),
                        color = Color.Black.copy(
                            alpha = (tier.shadowAlpha + liveFocusProgress * 0.22f * lift + energy * 0.03f).coerceAtMost(0.36f)
                        )
                    )
                },
                onDrawSurface = {
                    val energy = focusState?.deformationEnergy ?: 0f
                    // Elevated glass luminance on focus while keeping full AGSL transparency
                    drawRect(
                        Color.White.copy(
                            alpha = tier.surfaceVeilAlpha + liveFocusProgress * 0.11f + livePressProgress * 0.05f + energy * 0.025f
                        )
                    )

                    // Specular highlight tracks directional pull across the curved glass surface
                    val centerFrac = focusState?.highlightCenterFraction() ?: Offset(0.24f, -0.14f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(
                                    alpha = (tier.specularAlpha + liveFocusProgress * 0.12f + energy * 0.06f).coerceAtMost(0.32f)
                                ),
                                ambientColor.copy(alpha = tier.ambientBleedAlpha + liveFocusProgress * 0.03f),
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
                    } else if (liveFocusProgress > 0.02f) {
                        val rimWidthPx = TvFocusTokens.RIM_WIDTH.toPx()
                        val rawR = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                        val inset = rimWidthPx * 0.5f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f * liveFocusProgress),
                                    Color.White.copy(alpha = 0.62f * liveFocusProgress)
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
        val activeShape = focusState?.morphedShape(cornerRadius) ?: baseShape
        Modifier
            .zIndex(if (liveFocusProgress > 0.05f) 12f * liveFocusProgress else 0f)
            .then(
                if (focusState != null) {
                    Modifier.graphicsLayer { focusState.applyToGraphicsLayer(this) }
                } else {
                    Modifier
                }
            )
            .drawBehind {
                drawTvFocusBackdropHalo(
                    cornerRadius = cornerRadius,
                    focusProgress = liveFocusProgress,
                    pressProgress = livePressProgress,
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
            .clip(activeShape)
            .drawBehind {
                val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                val cr = CornerRadius(r, r)
                val energy = focusState?.deformationEnergy ?: 0f
                val centerFrac = focusState?.highlightCenterFraction() ?: Offset(0.24f, -0.14f)
                drawRoundRect(
                    color = Color(0xFF1A1E28).copy(alpha = 0.36f + liveFocusProgress * 0.12f),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.11f + liveFocusProgress * 0.13f + livePressProgress * 0.05f + energy * 0.05f),
                            ambientColor.copy(alpha = 0.06f + liveFocusProgress * 0.03f),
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
