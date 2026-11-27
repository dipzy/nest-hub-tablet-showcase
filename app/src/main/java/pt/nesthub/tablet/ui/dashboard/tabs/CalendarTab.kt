package pt.nesthub.tablet.ui.dashboard.tabs

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import pt.nesthub.tablet.ui.HubUiState
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.components.NestCard
import pt.nesthub.tablet.ui.util.ExternalIntents
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarTab(state: HubUiState, viewModel: HubViewModel) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var dayOffset by remember { mutableIntStateOf(0) }
    var hour by remember { mutableIntStateOf(12) }
    var minute by remember { mutableIntStateOf(0) }
    var durationMinutes by remember { mutableIntStateOf(60) }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { results ->
            val read = results[Manifest.permission.READ_CALENDAR] == true
            val write = results[Manifest.permission.WRITE_CALENDAR] == true
            viewModel.loadCalendar(read)
            viewModel.setCalendarWriteGranted(write)
        }

    LaunchedEffect(Unit) {
        val read =
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        val write =
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        viewModel.loadCalendar(read)
        viewModel.setCalendarWriteGranted(write)
    }

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NestCard(title = "Próximos eventos", modifier = Modifier.fillMaxWidth()) {
            if (!state.calendarPermissionGranted) {
                Text("Permite ler o calendário para ver a agenda do tablet (Google, etc.).")
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR,
                            ),
                        )
                    },
                ) { Text("Permitir calendário") }
            } else if (state.calendarEvents.isEmpty()) {
                Text("Sem eventos nos próximos dias.")
            } else {
                val fmt = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale("pt", "PT"))
                state.calendarEvents.forEach { event ->
                    val start =
                        Instant.ofEpochMilli(event.startMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(fmt)
                    val loc = event.location?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                    Text("• $start — ${event.title}$loc")
                }
            }
            OutlinedButton(onClick = { ExternalIntents.openCalendarApp(context) }) {
                Text("Abrir app Calendário")
            }
        }

        state.calendarFeedback?.let { msg ->
            Text(msg, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
        }

        NestCard(title = "Adicionar evento", modifier = Modifier.fillMaxWidth()) {
            Text(
                "Cria no calendário do tablet (abre a app oficial para confirmares) ou grava directamente se tiveres permissão.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Local (opcional)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Quando", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-1 to "Ontem", 0 to "Hoje", 1 to "Amanhã").forEach { (off, label) ->
                    OutlinedButton(onClick = { dayOffset = off }) {
                        Text(if (dayOffset == off) "[$label]" else label)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hour.toString(),
                    onValueChange = { hour = it.toIntOrNull()?.coerceIn(0, 23) ?: hour },
                    label = { Text("Hora") },
                )
                OutlinedTextField(
                    value = minute.toString(),
                    onValueChange = { minute = it.toIntOrNull()?.coerceIn(0, 59) ?: minute },
                    label = { Text("Minuto") },
                )
                OutlinedTextField(
                    value = durationMinutes.toString(),
                    onValueChange = { durationMinutes = it.toIntOrNull()?.coerceIn(15, 480) ?: durationMinutes },
                    label = { Text("Duração (min)") },
                )
            }
            val start =
                LocalDateTime.of(LocalDate.now().plusDays(dayOffset.toLong()), java.time.LocalTime.of(hour, minute))
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            val end = start + durationMinutes * 60_000L

            Button(
                onClick = {
                    val eventTitle = title.ifBlank { "Evento" }
                    ExternalIntents.insertCalendarEvent(context, eventTitle, start, end, location)
                },
                enabled = title.isNotBlank(),
            ) { Text("Criar (app Calendário)") }

            Button(
                onClick = {
                    if (!state.calendarWriteGranted) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR,
                            ),
                        )
                        return@Button
                    }
                    viewModel.addCalendarEvent(
                        title.ifBlank { "Evento" },
                        start,
                        end,
                        location.takeIf { it.isNotBlank() },
                    )
                    title = ""
                    location = ""
                },
                enabled = title.isNotBlank(),
            ) { Text("Guardar neste calendário") }
        }
    }
}