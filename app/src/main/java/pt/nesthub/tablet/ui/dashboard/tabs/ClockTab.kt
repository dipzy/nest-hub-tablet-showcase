package pt.nesthub.tablet.ui.dashboard.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import pt.nesthub.tablet.ui.util.ExternalIntents
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import pt.nesthub.tablet.ui.HubUiState
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.components.NestCard

@Composable
fun ClockTab(state: HubUiState, viewModel: HubViewModel) {
    val context = LocalContext.current
    var customMinutes by remember { mutableIntStateOf(3) }
    var label by remember { mutableStateOf("Despertador") }
    var hour by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(30) }
    var reminderTitle by remember { mutableStateOf("") }
    var reminderHour by remember { mutableIntStateOf(18) }
    var reminderMinute by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        NestCard(title = "Lembretes", modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = reminderTitle, onValueChange = { reminderTitle = it }, label = { Text("Texto") })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = reminderHour.toString(),
                    onValueChange = { reminderHour = it.toIntOrNull()?.coerceIn(0, 23) ?: reminderHour },
                    label = { Text("Hora") },
                )
                OutlinedTextField(
                    value = reminderMinute.toString(),
                    onValueChange = { reminderMinute = it.toIntOrNull()?.coerceIn(0, 59) ?: reminderMinute },
                    label = { Text("Minuto") },
                )
            }
            Button(
                onClick = {
                    val due =
                        LocalDateTime.now()
                            .withHour(reminderHour)
                            .withMinute(reminderMinute)
                            .withSecond(0)
                            .atZone(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    viewModel.addReminder(reminderTitle.ifBlank { "Lembrete" }, due)
                    reminderTitle = ""
                },
            ) { Text("Guardar lembrete") }
            state.reminders.forEach { reminder ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(reminder.title)
                    OutlinedButton(onClick = { viewModel.completeReminder(reminder.id) }) { Text("Feito") }
                }
            }
        }
        NestCard(title = "Temporizadores", modifier = Modifier.fillMaxWidth()) {
            Text(
                "Rápidos na app ou no relógio do Android (útil para alarmes do sistema).",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 10, 15).forEach { minutes ->
                    OutlinedButton(onClick = { viewModel.startTimer(minutes * 60_000L, "${minutes} min") }) {
                        Text("${minutes} min")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customMinutes.toString(),
                    onValueChange = { customMinutes = it.toIntOrNull()?.coerceIn(1, 180) ?: customMinutes },
                    label = { Text("Minutos") },
                )
                Button(
                    onClick = { viewModel.startTimer(customMinutes * 60_000L, "$customMinutes min") },
                ) { Text("Iniciar") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ExternalIntents.openClockTimers(context) }) {
                    Text("Abrir temporizadores do tablet")
                }
                OutlinedButton(
                    onClick = {
                        ExternalIntents.setSystemTimer(context, customMinutes * 60, "$customMinutes min")
                    },
                ) { Text("Criar no relógio") }
            }
            state.timers.forEach { timer ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${timer.label} — ${formatMillis(timer.remainingMillis)}")
                    LinearProgressIndicator(
                        progress = {
                            if (timer.totalMillis == 0L) 0f
                            else 1f - (timer.remainingMillis.toFloat() / timer.totalMillis.toFloat())
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (timer.isRunning) {
                            OutlinedButton(onClick = { viewModel.pauseTimer(timer.id) }) { Text("Pausar") }
                        } else if (timer.isPaused) {
                            OutlinedButton(onClick = { viewModel.resumeTimer(timer.id) }) { Text("Retomar") }
                        }
                        Button(onClick = { viewModel.cancelTimer(timer.id) }) { Text("Cancelar") }
                    }
                }
            }
        }
        NestCard(title = "Alarmes", modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nome") })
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
            }
            Button(onClick = { viewModel.addAlarm(label, hour, minute) }) { Text("Criar alarme") }
            state.alarms.forEach { alarm ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(alarm.label, style = MaterialTheme.typography.titleSmall)
                        Text("%02d:%02d".format(alarm.hour, alarm.minute))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Switch(
                            checked = alarm.enabled,
                            onCheckedChange = { viewModel.toggleAlarm(alarm.id, it) },
                        )
                        OutlinedButton(onClick = { viewModel.deleteAlarm(alarm.id) }) { Text("Apagar") }
                    }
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