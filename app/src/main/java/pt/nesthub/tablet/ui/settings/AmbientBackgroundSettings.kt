package pt.nesthub.tablet.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pt.nesthub.tablet.domain.model.AmbientWallpapers
import pt.nesthub.tablet.domain.model.UserSettings
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.util.persistGalleryUri

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AmbientBackgroundSettings(settings: UserSettings, viewModel: HubViewModel) {
    val context = LocalContext.current
    var slideMinutes by remember(settings.ambientSlideSeconds) {
        mutableFloatStateOf(settings.ambientSlideSeconds / 60f)
    }
    val singlePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            uri?.toString()?.let {
                persistGalleryUri(context, uri)
                viewModel.setAmbientPhoto(it)
                viewModel.appendAmbientPhoto(it)
            }
        }
    val multiPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
            uris.forEach { uri ->
                persistGalleryUri(context, uri)
                viewModel.appendAmbientPhoto(uri.toString())
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Fundo do ambiente", style = MaterialTheme.typography.titleMedium)
        Text(
            "Aparece no relógio grande. As tuas fotos têm prioridade sobre os temas.",
            style = MaterialTheme.typography.bodySmall,
        )
        Text("Temas incluídos", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmbientWallpapers.builtIn.forEach { wp ->
                WallpaperChip(
                    title = wp.titlePt,
                    selected = settings.ambientWallpaperId == wp.id,
                    colors = wp.colorStops.map { Color(it) },
                    onClick = { viewModel.setAmbientWallpaper(wp.id) },
                )
            }
        }
        Text("As tuas fotos", style = MaterialTheme.typography.labelLarge)
        Button(
            onClick = { singlePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Adicionar uma foto") }
        OutlinedButton(onClick = { multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
            Text("Adicionar várias (slideshow)")
        }
        if (settings.ambientSlideshowUris.isNotEmpty()) {
            Text("${settings.ambientSlideshowUris.size} foto(s) no slideshow")
            settings.ambientSlideshowUris.forEachIndexed { index, uri ->
                SlideshowRow(uri, index + 1, onRemove = { viewModel.removeAmbientPhoto(uri) })
            }
            Text("Troca a cada ${slideMinutes.toInt()} min")
            Slider(
                value = slideMinutes,
                onValueChange = {
                    slideMinutes = it
                    viewModel.setAmbientSlideSeconds((it * 60).toInt())
                },
                valueRange = 0.25f..10f,
            )
            OutlinedButton(onClick = { viewModel.clearAmbientPhotos() }, modifier = Modifier.fillMaxWidth()) {
                Text("Remover todas as fotos")
            }
        }
    }
}

@Composable
private fun WallpaperChip(title: String, selected: Boolean, colors: List<Color>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .clip(shape)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = shape,
                )
                .clickable(onClick = onClick)
                .padding(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = 88.dp, height = 56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (colors.isEmpty()) {
                            Brush.linearGradient(listOf(Color(0xFF1E3C72), Color(0xFF2A5298)))
                        } else {
                            Brush.verticalGradient(colors)
                        },
                    ),
        )
        Text(title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SlideshowRow(uri: String, index: Int, onRemove: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop,
        )
        Text("Foto $index", modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        OutlinedButton(onClick = onRemove) { Text("Remover") }
    }
}