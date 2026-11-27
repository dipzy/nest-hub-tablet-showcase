package pt.nesthub.tablet.ui.dashboard.tabs

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.ui.HubUiState
import pt.nesthub.tablet.ui.copy.HomeLabels
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.components.NestCard
import pt.nesthub.tablet.ui.util.weatherEmoji
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun OverviewTab(state: HubUiState, viewModel: HubViewModel) {
    val context = LocalContext.current
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.loadCalendar(granted)
        }
    LaunchedEffect(Unit) {
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        viewModel.loadCalendar(granted)
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (state.settings.homeBackend == HomeBackend.DEMO) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                NestCard(title = "Modo exemplo", modifier = Modifier.fillMaxWidth()) {
                    Text(HomeLabels.sourcePickerHelp(HomeBackend.DEMO))
                    Button(onClick = { viewModel.openSettings() }) { Text("Ligar casa real") }
                }
            }
        }
        item {
            NestCard(title = "Meteorologia", modifier = Modifier.fillMaxWidth()) {
                when {
                    state.weatherLoading -> CircularProgressIndicator()
                    state.weather != null -> {
                        val w = state.weather
                        Text(
                            "${weatherEmoji(w.current.weatherCode)} ${w.location.name} · ${w.current.temperatureC.toInt()}°",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(w.current.condition)
                        Text("Máx ${w.current.highC.toInt()}° · Mín ${w.current.lowC.toInt()}°")
                        Text(
                            w.hourly.take(4).joinToString("  ") { "${it.timeLabel} ${it.temperatureC.toInt()}°" },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    else -> Text(state.weatherError ?: "Sem dados meteorológicos")
                }
            }
        }
        item {
            NestCard(title = "Agenda", modifier = Modifier.fillMaxWidth()) {
                if (!state.calendarPermissionGranted) {
                    Text("Permite o acesso ao calendário para ver os próximos eventos.")
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) }) {
                        Text("Permitir calendário")
                    }
                } else if (state.calendarEvents.isEmpty()) {
                    Text("Sem eventos próximos")
                } else {
                    state.calendarEvents.take(5).forEach { event ->
                        val fmt = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale("pt", "PT"))
                        val start =
                            Instant.ofEpochMilli(event.startMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(fmt)
                        Text("• $start — ${event.title}")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.openCalendarTab() }) { Text("Ver agenda") }
                }
            }
        }
        item {
            NestCard(title = "Multimédia", modifier = Modifier.fillMaxWidth()) {
                val np = state.nowPlaying
                if (np == null) {
                    Text("Nenhuma reprodução ativa")
                } else {
                    Text(np.title, style = MaterialTheme.typography.titleLarge)
                    Text(np.artist)
                    Text(if (np.isPlaying) "A reproduzir" else "Em pausa")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.openMediaTab() }) { Text("Abrir multimédia") }
                }
            }
        }
        item {
            NestCard(title = "Lembretes", modifier = Modifier.fillMaxWidth()) {
                if (state.reminders.isEmpty()) {
                    Text("Sem lembretes — abre o separador Relógio para criar.")
                } else {
                    state.reminders.take(5).forEach { r ->
                        val fmt = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale("pt", "PT"))
                        val label =
                            Instant.ofEpochMilli(r.dueAtMillis).atZone(ZoneId.systemDefault()).format(fmt)
                        Text("• $label — ${r.title}")
                    }
                }
            }
        }
        item {
            NestCard(title = "Temporizadores ativos", modifier = Modifier.fillMaxWidth()) {
                if (state.timers.isEmpty()) {
                    Text("Sem temporizadores")
                } else {
                    state.timers.forEach { timer ->
                        Text("${timer.label}: ${formatMillis(timer.remainingMillis)}")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.startTimer(5 * 60_000L, "5 min") }) { Text("+ 5 min") }
                    OutlinedButton(onClick = { viewModel.startTimer(10 * 60_000L, "10 min") }) { Text("+ 10 min") }
                    Button(onClick = { viewModel.openClockTab() }) { Text("Gerir") }
                }
            }
        }
    }
}

private fun formatMillis(ms: Long): String {
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%02d:%02d".format(m, s)
}