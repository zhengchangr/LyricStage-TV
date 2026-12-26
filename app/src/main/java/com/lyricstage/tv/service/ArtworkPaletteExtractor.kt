package com.lyricstage.tv.service

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArtworkPalette(
    val deepBase: Color,
    val primary: Color,
    val secondary: Color,
    val glow: Color
) {
    companion object {
        val DefaultCinematic = ArtworkPalette(
            deepBase = Color(0xFF0A0D16),
            primary = Color(0xFFFA2D48),
            secondary = Color(0xFF3A5BFF),
            glow = Color(0xFFFF6B86)
        )
    }
}

object ArtworkPaletteExtractor {
    suspend fun extract(context: Context, imageUrl: String): ArtworkPalette = withContext(Dispatchers.IO) {
        if (imageUrl.isBlank()) return@withContext ArtworkPalette.DefaultCinematic
        return@withContext runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .allowHardware(false)
                .size(160)
                .build()
            val result = loader.execute(request) as? SuccessResult
            val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap
                ?: return@withContext ArtworkPalette.DefaultCinematic

            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            val vibrant = palette.getVibrantColor(0xFFFA2D48.toInt())
            val darkMuted = palette.getDarkMutedColor(0xFF0A0D16.toInt())
            val lightVibrant = palette.getLightVibrantColor(vibrant)
            val muted = palette.getMutedColor(0xFF3A5BFF.toInt())

            ArtworkPalette(
                deepBase = blendWithBlack(Color(darkMuted), 0.72f),
                primary = Color(vibrant),
                secondary = Color(muted),
                glow = Color(lightVibrant)
            )
        }.getOrDefault(ArtworkPalette.DefaultCinematic)
    }

    private fun blendWithBlack(color: Color, blackRatio: Float): Color {
        val keep = (1f - blackRatio).coerceIn(0f, 1f)
        return Color(
            red = color.red * keep + 0.03f,
            green = color.green * keep + 0.04f,
            blue = color.blue * keep + 0.06f,
            alpha = 1f
        )
    }
}
