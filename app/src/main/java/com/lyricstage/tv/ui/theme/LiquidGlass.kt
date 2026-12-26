package com.lyricstage.tv.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

val LocalAmbientGlassColor = compositionLocalOf { Color(0xFF8FA8C8) }

/**
 * Ultra-low-load TV Glass tiers:
 * Pure flat translucent smoked-glass surfaces with crisp hairline borders — zero shaders,
 * zero offscreen layers, zero per-frame Brush allocations.
 */
enum class GlassTier(
    val restColor: Color,
    val focusColor: Color,
    val borderColor: Color
) {
    NAVIGATION(
        restColor = Color(0xCC181C26),
        focusColor = Color(0xE82A3040),
        borderColor = Color(0x38FFFFFF)
    ),
    DOCK(
        restColor = Color(0xD8161922),
        focusColor = Color(0xE8262B38),
        borderColor = Color(0x30FFFFFF)
    ),
    CONTROL_ORB(
        restColor = Color(0xC81C202B),
        focusColor = Color(0xE82E3446),
        borderColor = Color(0x38FFFFFF)
    ),
    FLOATING_PILL(
        restColor = Color(0xD41A1E28),
        focusColor = Color(0xEB2C3242),
        borderColor = Color(0x36FFFFFF)
    )
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    tier: GlassTier = GlassTier.FLOATING_PILL,
    cornerRadius: Dp = 26.dp,
    useBackdropBlur: Boolean = false,
    isFocused: Boolean = false,
    isPressed: Boolean = false,
    isSelected: Boolean = false,
    ambientOverride: Color? = null,
    focusState: TvLiquidFocusState? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val active = isFocused || isPressed

    Box(
        modifier = modifier
            .zIndex(if (active) 12f else 0f)
            .then(
                if (focusState != null) {
                    Modifier.graphicsLayer { focusState.applyToGraphicsLayer(this) }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(if (active) tier.focusColor else tier.restColor)
            .border(
                width = if (active) TvFocusTokens.RIM_WIDTH else 0.9.dp,
                color = if (active) Color.White.copy(alpha = 0.95f) else tier.borderColor,
                shape = shape
            )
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
    useBackdropBlur: Boolean = false,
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
        useBackdropBlur = false,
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
