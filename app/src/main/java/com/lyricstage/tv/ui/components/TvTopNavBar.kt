package com.lyricstage.tv.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.R
import com.lyricstage.tv.model.TvNavTab
import com.lyricstage.tv.model.UserProfile
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassButton
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.TvFocusSurfaceStyle
import com.lyricstage.tv.ui.theme.TvFocusTokens
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import com.lyricstage.tv.ui.theme.tvFocusVisual

/**
 * Tier 1 Navigation Bar: authentic real-time blurred Liquid Glass with unified TV D-pad focus.
 * No nested glass-on-glass inside the center tab capsule.
 */
@Composable
fun TvTopNavBar(
    activeTab: TvNavTab,
    user: UserProfile?,
    hasUpdate: Boolean,
    homeTabFocusRequester: FocusRequester = FocusRequester.Default,
    downFocusRequester: FocusRequester = FocusRequester.Default,
    onSelectTab: (TvNavTab) -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val downProps = Modifier.focusProperties {
        if (downFocusRequester != FocusRequester.Default) {
            down = downFocusRequester
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 42.dp, vertical = 18.dp)
    ) {
        // Left: Brand Lockup Pill
        LiquidGlassButton(
            onClick = { onSelectTab(TvNavTab.HOME) },
            tier = GlassTier.NAVIGATION,
            focusScale = TvFocusTokens.SCALE_STANDARD,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .then(downProps)
        ) { isFocused ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.brand_logo),
                    contentDescription = "LyricStage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .border(
                            width = 0.6.dp,
                            color = Color.White.copy(alpha = if (isFocused) 0.28f else 0.14f),
                            shape = RoundedCornerShape(7.dp)
                        )
                )
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = "LyricStage",
                    color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.92f),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
            }
        }

        // Center: Single-layer Liquid Glass 2-Tab Capsule (首页 / 搜索)
        LiquidGlassSurface(
            tier = GlassTier.NAVIGATION,
            cornerRadius = 999.dp,
            contentPadding = PaddingValues(4.dp),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderTabItem(
                    title = "首页",
                    icon = Icons.Rounded.Home,
                    isActive = activeTab == TvNavTab.HOME || activeTab == TvNavTab.DAILY,
                    onClick = { onSelectTab(TvNavTab.HOME) },
                    modifier = Modifier
                        .then(if (homeTabFocusRequester != FocusRequester.Default) Modifier.focusRequester(homeTabFocusRequester) else Modifier)
                        .then(downProps)
                )
                HeaderTabItem(
                    title = "搜索",
                    icon = Icons.Rounded.Search,
                    isActive = activeTab == TvNavTab.SEARCH,
                    onClick = { onSelectTab(TvNavTab.SEARCH) },
                    modifier = downProps
                )
            }
        }

        // Right: Update Check Orb + Account / Login Pill
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassButton(
                onClick = onOpenUpdate,
                tier = GlassTier.NAVIGATION,
                focusScale = TvFocusTokens.SCALE_COMPACT,
                contentPadding = PaddingValues(9.dp),
                modifier = downProps
            ) { isFocused ->
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "检查更新",
                        tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.86f),
                        modifier = Modifier.size(18.dp)
                    )
                    if (hasUpdate) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFA2D48))
                        )
                    }
                }
            }

            LiquidGlassButton(
                onClick = { if (user == null) onOpenLogin() else onLogout() },
                tier = GlassTier.NAVIGATION,
                focusScale = TvFocusTokens.SCALE_STANDARD,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = downProps
            ) { isFocused ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (user != null) {
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = user.nickname,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(23.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        )
                        Text(
                            text = user.nickname,
                            color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.90f),
                            fontSize = 13.5.sp,
                            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "退出登录",
                            tint = TvFocusTokens.secondaryContentColor(isFocused, defaultAlpha = 0.62f),
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.86f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "登录网易云",
                            color = TvFocusTokens.primaryContentColor(isFocused, defaultAlpha = 0.90f),
                            fontSize = 13.5.sp,
                            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderTabItem(
    title: String,
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = TvFocusTokens.SCALE_STANDARD,
        maxShiftDp = 4.dp
    )

    Row(
        modifier = modifier
            .tvFocusVisual(
                state = focusState,
                cornerRadius = 999.dp,
                style = TvFocusSurfaceStyle.GLASS,
                sheenAlpha = 0.16f
            )
            .clip(CircleShape)
            .drawBehind {
                val p = focusState.focusProgress
                if (isActive || p > 0.01f || focusState.deformationEnergy > 0.02f) {
                    val peak = (if (isActive) 0.14f else 0f) + p * 0.16f + focusState.deformationEnergy * 0.06f
                    val center = focusState.highlightCenterFraction()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = peak.coerceAtMost(0.36f)),
                                Color.White.copy(alpha = peak * 0.48f),
                                Color.White.copy(alpha = peak * 0.18f)
                            ),
                            center = Offset(size.width * center.x, size.height * center.y),
                            radius = size.width * 0.85f
                        ),
                        radius = size.width
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = TvFocusTokens.primaryContentColor(isFocused, isActive = isActive, defaultAlpha = 0.64f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            color = TvFocusTokens.primaryContentColor(isFocused, isActive = isActive, defaultAlpha = 0.68f),
            fontSize = 13.5.sp,
            fontWeight = if (isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
