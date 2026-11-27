package pt.nesthub.tablet.ui.settings.googlehome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pt.nesthub.tablet.NestHubApplication

/** Botão que abre a autorização da Google (conta + casa) e explica o que fazer antes. */
@Composable
fun GoogleHomeConnectSection() {
    val context = LocalContext.current
    val adapter = (context.applicationContext as NestHubApplication).container.googleHomeAdapter
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Liga a app à tua casa Google Home: vês e controlas as luzes, LEDs e tomadas, sem servidor.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Na primeira vez a Google pede a conta e a casa a partilhar. Se aparecer «acesso bloqueado», " +
                "confirma que a tua conta está como utilizador de teste no Google Cloud (ver docs/GOOGLE_HOME.md).",
            style = MaterialTheme.typography.bodySmall,
        )
        Button(
            enabled = !busy,
            onClick = {
                busy = true
                scope.launch {
                    result = adapter.requestAccess()
                    busy = false
                }
            },
        ) { Text(if (busy) "A abrir a Google…" else "Ligar à Google Home") }
        result?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
    }
}
