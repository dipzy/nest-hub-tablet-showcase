package pt.nesthub.tablet.ui.ambient

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import pt.nesthub.tablet.domain.model.AmbientWallpaper
import pt.nesthub.tablet.domain.model.AmbientWallpapers
import pt.nesthub.tablet.domain.model.UserSettings
import pt.nesthub.tablet.ui.theme.ambientGradientColors

sealed class AmbientBackground {
    data class UserPhoto(val uri: String) : AmbientBackground()

    data class GradientBrush(val brush: Brush) : AmbientBackground()
}

fun resolveAmbientBackground(
    settings: UserSettings,
    weatherCode: Int?,
    nightDim: Boolean,
    slideIndex: Int,
): AmbientBackground {
    val slideshow = settings.ambientSlideshowUris
    val fromSlide = slideshow.getOrNull(slideIndex)
    val fromSingle = settings.ambientPhotoUri
    val userUri = fromSlide ?: fromSingle
    if (userUri != null) return AmbientBackground.UserPhoto(userUri)

    val wallpaperId = settings.ambientWallpaperId
    if (wallpaperId != AmbientWallpapers.AUTO) {
        val preset = AmbientWallpapers.byId(wallpaperId)
        if (preset != null && preset.colorStops.isNotEmpty()) {
            val colors = preset.colorStops.map { Color(it) }
            return AmbientBackground.GradientBrush(Brush.verticalGradient(colors))
        }
    }

    val auto = ambientGradientColors(weatherCode, nightDim)
    return AmbientBackground.GradientBrush(Brush.linearGradient(auto))
}