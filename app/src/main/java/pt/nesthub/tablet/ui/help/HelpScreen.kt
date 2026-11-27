package pt.nesthub.tablet.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.ui.copy.HomeLabels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Ajuda") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                }
            },
        )
        LazyColumn(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HelpBlock(
                    title = "Experimentar ou casa real",
                    body =
                        HomeLabels.sourcePickerHelp(HomeBackend.DEMO) + "\n\n" +
                            HomeLabels.sourcePickerHelp(HomeBackend.HOME_ASSISTANT),
                )
            }
            item {
                HelpBlock(
                    title = "Home Assistant (em português)",
                    body =
                        "É o programa na tua rede que liga as luzes e tomadas. " +
                            "Na app: Definições → Fonte da casa → Casa real. " +
                            "Precisas do endereço (ex. http://192.168.1.10:8123) e de um código criado no perfil do Home Assistant.",
                )
            }
            item {
                HelpBlock(
                    title = "Imagens de fundo",
                    body =
                        "Definições → Fundo do ambiente: escolhe um tema ou adiciona fotos tuas. " +
                            "Várias fotos rodam em slideshow no relógio grande.",
                )
            }
            item {
                HelpBlock(
                    title = "Modo parede e escuro",
                    body =
                        "Definições → Definir como ecrã inicial. " +
                            "Modo escuro escurece o painel e o relógio.",
                )
            }
            item {
                HelpBlock(
                    title = "Voz, música e agenda",
                    body =
                        "No painel, o ícone do microfone abre o Assistente Google (precisas da app Google no tablet). " +
                            "Multimédia → Spotify/YouTube abre a app ou o site. " +
                            "Agenda → adiciona eventos; Relógio → temporizadores na app ou no relógio do sistema.",
                )
            }
        }
    }
}

@Composable
private fun HelpBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}