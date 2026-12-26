package com.lyricstage.tv.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lyricstage.tv.model.TvNavTab
import com.lyricstage.tv.model.UserProfile
import com.lyricstage.tv.ui.theme.GlassTier
import com.lyricstage.tv.ui.theme.LiquidGlassButton
import com.lyricstage.tv.ui.theme.LiquidGlassSurface
import com.lyricstage.tv.ui.theme.rememberTvLiquidFocusState
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Tier 1 Navigation Bar: authentic real-time blurred Liquid Glass with soft optical refraction.
 * No nested glass-on-glass inside the center tab capsule.
 */
@Composable
fun TvTopNavBar(
    activeTab: TvNavTab,
    user: UserProfile?,
    hasUpdate: Boolean,
    onSelectTab: (TvNavTab) -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 42.dp, vertical = 18.dp)
    ) {
        // Left: Brand Lockup Pill
        LiquidGlassButton(
            onClick = { onSelectTab(TvNavTab.HOME) },
            tier = GlassTier.NAVIGATION,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFFE53852)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = "LyricStage",
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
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
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderTabItem(
                    title = "首页",
                    icon = Icons.Rounded.Home,
                    isActive = activeTab == TvNavTab.HOME || activeTab == TvNavTab.DAILY,
                    onClick = { onSelectTab(TvNavTab.HOME) }
                )
                HeaderTabItem(
                    title = "搜索",
                    icon = Icons.Rounded.Search,
                    isActive = activeTab == TvNavTab.SEARCH,
                    onClick = { onSelectTab(TvNavTab.SEARCH) }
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
                contentPadding = PaddingValues(9.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "检查更新",
                        tint = Color.White.copy(alpha = 0.92f),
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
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
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "退出登录",
                            tint = Color.White.copy(alpha = 0.62f),
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "登录网易云",
                            color = Color.White.copy(alpha = 0.94f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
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
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val focusState = rememberTvLiquidFocusState(
        isFocused = isFocused,
        isPressed = isPressed,
        focusScale = 1.045f,
        maxShiftDp = 4.dp
    )

    // Optical refraction & directional specular highlight for active/focused tab
    Row(
        modifier = Modifier
            .graphicsLayer { focusState.applyToGraphicsLayer(this) }
            .clip(CircleShape)
            .drawBehind {
                if (isActive || isFocused || focusState.deformationEnergy > 0.02f) {
                    val peak = (if (isFocused) 0.22f else 0.14f) + focusState.deformationEnergy * 0.08f
                    val center = focusState.highlightCenterFraction()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = peak.coerceAtMost(0.32f)),
                                Color.White.copy(alpha = peak * 0.42f),
                                Color.White.copy(alpha = peak * 0.14f)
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
            tint = if (isActive || isFocused) Color.White else Color.White.copy(alpha = 0.62f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            color = if (isActive || isFocused) Color.White else Color.White.copy(alpha = 0.66f),
            fontSize = 13.5.sp,
            fontWeight = if (isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
