package pt.nesthub.tablet.ui.dashboard.tabs.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice

/** Cores «acesas»: âmbar para luzes e LEDs, verde-água para tomadas. Iguais no tema claro e escuro. */
private val LightOn = Color(0xFFFFC857)
private val LedOn = Color(0xFFB39DFF)
private val OutletOn = Color(0xFF7FD8BE)
private val OnContent = Color(0xFF1F1A10)

val TileWidth = 228.dp

/** Cor de ecrã de uma cor de luz, viva (amostra) ou suave (fundo do cartão, para o texto se ler). */
private fun LightColor.toUiColor(soft: Boolean = false): Color =
    Color.hsv(
        hue = hue.coerceIn(0, 359).toFloat(),
        saturation = (saturation.coerceIn(0, 100) / 100f) * (if (soft) 0.55f else 1f),
        value = 1f,
    )

/**
 * Cartão grande de uma luz, fita LED ou tomada, ao estilo Nest Hub: tocar liga/desliga,
 * e quando uma luz está ligada aparece o brilho. O brilho só é enviado quando se larga o dedo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceTile(
    device: SmartDevice,
    onToggle: (Boolean) -> Unit,
    onBrightness: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onColor: (LightColor) -> Unit = {},
) {
    val kind = HomeTileLogic.kindOf(device)
    val lightColor = device.color?.takeIf { device.supportsColor }
    val accent =
        when {
            lightColor != null -> lightColor.toUiColor(soft = true)
            kind == TileKind.LIGHT -> LightOn
            kind == TileKind.LED -> LedOn
            else -> OutletOn
        }
    val container by animateColorAsState(
        targetValue = if (device.isOn) accent else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(250),
        label = "tile",
    )
    val content = if (device.isOn) OnContent else MaterialTheme.colorScheme.onSurfaceVariant
    val icon: ImageVector =
        when (kind) {
            TileKind.LIGHT -> Icons.Rounded.Lightbulb
            TileKind.LED -> Icons.Rounded.AutoAwesome
            TileKind.OUTLET -> Icons.Rounded.Power
        }
    val showSlider = device.type == DeviceType.LIGHT && device.isOn && device.brightness != null

    Card(
        onClick = { onToggle(!device.isOn) },
        modifier = modifier.width(TileWidth),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (device.isOn) Color.White.copy(alpha = 0.45f) else content.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        device.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(HomeTileLogic.statusLine(device), style = MaterialTheme.typography.labelLarge)
                }
            }
            if (showSlider) {
                var value by remember(device.id, device.brightness) {
                    mutableFloatStateOf((device.brightness ?: 50).toFloat())
                }
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    onValueChangeFinished = { onBrightness(value.toInt().coerceIn(1, 100)) },
                    valueRange = 1f..100f,
                    colors =
                        SliderDefaults.colors(
                            thumbColor = OnContent,
                            activeTrackColor = OnContent,
                            inactiveTrackColor = OnContent.copy(alpha = 0.2f),
                        ),
                    modifier = Modifier.fillMaxWidth().height(36.dp),
                )
            }
            if (HomeTileLogic.showsPalette(device)) {
                val selected = HomeTileLogic.selectedChoice(device.color)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeTileLogic.palette.forEach { choice ->
                        val isSelected = choice == selected
                        Box(
                            modifier =
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(choice.color.toUiColor())
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) OnContent else OnContent.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    )
                                    .clickable { onColor(choice.color) }
                                    .semantics { contentDescription = choice.name },
                        )
                    }
                }
            }
        }
    }
}
