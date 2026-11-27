package pt.nesthub.tablet.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.ui.copy.HomeLabels

@Composable
fun WelcomeOnboardingScreen(
    onChooseDemo: () -> Unit,
    onChooseHomeAssistant: () -> Unit,
    onOpenSettings: () -> Unit,
    onFinish: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("Bem-vindo ao painel", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Este tablet mostra hora, tempo e a tua casa inteligente. Escolhe como começar:",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item {
            OnboardingStep(
                number = "1",
                title = "Experimentar ou ligar a casa de verdade",
                body =
                    "«Experimentar» mostra luzes de exemplo.\n" +
                        "«Casa real» liga ao Home Assistant — o servidor na tua rede que controla os dispositivos.",
            )
        }
        item {
            RowChoices(onChooseDemo, onChooseHomeAssistant)
        }
        item {
            OnboardingStep(
                number = "2",
                title = "Configurar a casa (se já tens Home Assistant)",
                body =
                    "Definições → Fonte da casa → Casa real.\n" +
                        "Endereço (ex. http://192.168.1.10:8123) e código de acesso criado no perfil do Home Assistant.",
            )
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Abrir definições da casa")
            }
        }
        item {
            OnboardingStep(
                number = "3",
                title = "Imagens de fundo",
                body = "Definições → Fundo do ambiente: temas incluídos ou as tuas fotos (slideshow no relógio).",
            )
            OnboardingStep(
                number = "4",
                title = "Modo parede",
                body = "Definições → Definir como ecrã inicial. Activa também «Manter ecrã ligado».",
            )
        }
        item {
            OnboardingStep(
                number = "5",
                title = "Modo escuro",
                body = "Definições → Modo escuro — ou o ícone da lua no painel.",
            )
        }
        item {
            OnboardingStep(
                number = "6",
                title = "Multimédia (opcional)",
                body = "Para play/pause da música, permite «acesso a notificações» (pode pedir definições restringidas).",
            )
        }
        item {
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text("Começar a usar")
            }
        }
    }
}

@Composable
private fun RowChoices(onDemo: () -> Unit, onHa: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onClick = onDemo, modifier = Modifier.fillMaxWidth()) {
            Text("Experimentar (exemplos)")
        }
        OutlinedButton(onClick = onHa, modifier = Modifier.fillMaxWidth()) {
            Text("Preparar casa real (Home Assistant)")
        }
        Text(HomeLabels.sourcePickerHelp(HomeBackend.DEMO), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun OnboardingStep(number: String, title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$number. $title", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}