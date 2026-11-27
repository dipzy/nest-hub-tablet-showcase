package pt.nesthub.tablet.ui.dashboard.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import pt.nesthub.tablet.ui.HubUiState
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.components.NestCard
import pt.nesthub.tablet.ui.util.AppSettingsIntents
import pt.nesthub.tablet.ui.util.ExternalIntents

@Composable
fun MediaTab(state: HubUiState, viewModel: HubViewModel) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { viewModel.refreshMedia() }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        NestCard(title = "A reproduzir", modifier = Modifier.fillMaxWidth()) {
            if (!state.notificationAccessGranted) {
                Text(
                    "Para play/pause da música, o Android exige «acesso a notificações». " +
                        "Como a app foi instalada fora da Play Store, primeiro tens de permitir " +
                        "«definições restringidas».",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "1. Abre informações da app\n" +
                        "2. Menu ⋮ (canto) → Permitir definições restringidas\n" +
                        "3. Volta aqui e abre acesso a notificações\n" +
                        "4. Activa Nest Hub Tablet",
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = { AppSettingsIntents.openAppDetails(context) }) {
                    Text("1. Informações da app")
                }
                Button(onClick = { AppSettingsIntents.openNotificationListenerSettings(context) }) {
                    Text("3. Acesso a notificações")
                }
            } else {
                val np = state.nowPlaying
                if (np == null) {
                    Text("Nenhuma reprodução ativa")
                } else {
                    Text(np.title, style = MaterialTheme.typography.headlineSmall)
                    Text(np.artist)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { viewModel.mediaPrevious() }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior")
                        }
                        IconButton(onClick = { viewModel.mediaPlayPause() }) {
                            Icon(
                                if (np.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pausa",
                            )
                        }
                        IconButton(onClick = { viewModel.mediaNext() }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Seguinte")
                        }
                    }
                }
            }
        }
        NestCard(title = "Atalhos", modifier = Modifier.fillMaxWidth()) {
            Text(
                "Abre a app instalada ou, se não existir, o site no browser.",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { ExternalIntents.launchSpotify(context) }) { Text("Spotify") }
                OutlinedButton(onClick = { ExternalIntents.launchYouTube(context) }) { Text("YouTube") }
                OutlinedButton(onClick = { ExternalIntents.launchYouTubeMusic(context) }) {
                    Text("YouTube Music")
                }
            }
        }
    }
}