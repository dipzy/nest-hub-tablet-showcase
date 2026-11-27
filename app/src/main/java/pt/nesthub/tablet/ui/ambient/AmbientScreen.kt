package pt.nesthub.tablet.ui.ambient

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import pt.nesthub.tablet.domain.model.UserSettings
import pt.nesthub.tablet.domain.model.WeatherSnapshot
import pt.nesthub.tablet.ui.theme.AmbientScrim
import kotlin.math.roundToInt
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AmbientScreen(
    settings: UserSettings,
    weather: WeatherSnapshot?,
    nightDim: Boolean,
    onWake: () -> Unit,
) {
    val slideshow = settings.ambientSlideshowUris
    var slideIndex by remember(slideshow) { mutableIntStateOf(0) }
    val slideMs = settings.ambientSlideSeconds * 1000L
    LaunchedEffect(slideshow, slideMs) {
        if (slideshow.size > 1) {
            while (true) {
                delay(slideMs)
                slideIndex = (slideIndex + 1) % slideshow.size
            }
        }
    }
    val background = resolveAmbientBackground(settings, weather?.current?.weatherCode, nightDim, slideIndex)
    val formatterTime = DateTimeFormatter.ofPattern("HH:mm", Locale("pt", "PT"))
    val formatterDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("pt", "PT"))
    val now = LocalDateTime.now()
    val infinite = rememberInfiniteTransition(label = "burnIn")
    val drift by infinite.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onWake() })
                }
                .clickable(onClick = onWake),
    ) {
        when (background) {
            is AmbientBackground.UserPhoto ->
                AsyncImage(
                    model = background.uri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            is AmbientBackground.GradientBrush ->
                Box(modifier = Modifier.fillMaxSize().background(background.brush))
        }
        Box(modifier = Modifier.fillMaxSize().background(AmbientScrim))
        if (nightDim) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)))
        }
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(32.dp)
                    .offset { IntOffset(drift.roundToInt(), (drift / 2).roundToInt()) },
        ) {
            Text(
                text = now.format(formatterTime),
                color = Color.White,
                fontSize = if (nightDim) 48.sp else 72.sp,
                fontWeight = FontWeight.Light,
            )
            if (!nightDim) {
                Text(
                    text = now.format(formatterDate).replaceFirstChar { it.titlecase(Locale("pt", "PT")) },
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.titleMedium,
                )
                weather?.let {
                    Text(
                        text = "${it.current.temperatureC.toInt()}° · ${it.current.condition}",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}