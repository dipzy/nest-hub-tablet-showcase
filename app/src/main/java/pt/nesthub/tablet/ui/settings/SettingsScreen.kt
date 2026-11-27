package pt.nesthub.tablet.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import pt.nesthub.tablet.domain.model.GeocodingResult
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.ui.copy.deviceTypeLabelPt
import pt.nesthub.tablet.ui.copy.homeFilterableTypes
import pt.nesthub.tablet.ui.HubUiState
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.util.AppSettingsIntents
import pt.nesthub.tablet.ui.copy.HomeLabels
import pt.nesthub.tablet.ui.util.HomeLauncher
import pt.nesthub.tablet.ui.settings.googlehome.GoogleHomeConnectSection

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: HubUiState, viewModel: HubViewModel) {
    val context = LocalContext.current
    var timeoutMinutes by remember(state.settings.ambientTimeoutSeconds) {
        mutableFloatStateOf(state.settings.ambientTimeoutSeconds / 60f)
    }
    var haUrl by remember(state.settings.haBaseUrl) { androidx.compose.runtime.mutableStateOf(state.settings.haBaseUrl) }
    var haToken by remember(state.settings.haAccessToken) { androidx.compose.runtime.mutableStateOf(state.settings.haAccessToken) }
    var mqttUrl by remember(state.settings.mqttBrokerUrl) { androidx.compose.runtime.mutableStateOf(state.settings.mqttBrokerUrl) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Definições") },
            navigationIcon = {
                IconButton(onClick = { viewModel.wakeDashboard() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                }
            },
            actions = {
                IconButton(onClick = { viewModel.openHelp() }) {
                    Icon(Icons.AutoMirrored.Filled.Help, contentDescription = "Ajuda")
                }
            },
        )
        LazyColumn(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (!state.settings.onboardingCompleted) {
                item {
                    NestOnboardingBanner(viewModel::finishOnboarding)
                }
            }
            item {
                Text("Meteorologia", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.citySearchQuery,
                    onValueChange = { viewModel.searchCities(it) },
                    label = { Text("Pesquisar cidade") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Atual: ${state.settings.weatherLocation.name}")
            }
            items(state.citySearchResults) { city ->
                CityRow(city) { viewModel.selectCity(it) }
            }
            item {
                AmbientBackgroundSettings(state.settings, viewModel)
            }
            item {
                Text("Modo ambiente", style = MaterialTheme.typography.titleMedium)
                Text("Volta ao relógio grande após inatividade: ${timeoutMinutes.toInt()} min")
                Slider(
                    value = timeoutMinutes,
                    onValueChange = {
                        timeoutMinutes = it
                        viewModel.setAmbientTimeout((it * 60).toInt())
                    },
                    valueRange = 1f..30f,
                )
            }
            item {
                Text("Ecrã", style = MaterialTheme.typography.titleMedium)
                SettingSwitch(
                    label = "Manter ecrã ligado",
                    checked = state.settings.keepScreenOn,
                    onChange = viewModel::setKeepScreenOn,
                )
                SettingSwitch(
                    label = "Modo escuro (painel + ambiente)",
                    checked = state.settings.nightModeDimEnabled,
                    onChange = viewModel::setNightModeDim,
                )
                Text(
                    "Escurece o painel, definições e o relógio grande no modo ambiente.",
                    style = MaterialTheme.typography.bodySmall,
                )
                val homeReady = remember { HomeLauncher.isHomeRoleEnabled(context) }
                if (!homeReady) {
                    Text(
                        "Depois de instalar, activa o modo parede para aparecer no botão Home.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = {
                            HomeLauncher.enableHomeRole(context)
                            HomeLauncher.promptChooseHome(context)
                        },
                    ) { Text("Definir como ecrã inicial") }
                } else {
                    Text("Ecrã inicial (Home): activo", style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                Text("Fonte da casa", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Escolhe de onde vêm as luzes e tomadas. Tudo gratuito na tua rede — sem subscrições.",
                    style = MaterialTheme.typography.bodySmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeBackend.entries.forEach { backend ->
                        FilterChip(
                            selected = state.settings.homeBackend == backend,
                            onClick = { viewModel.setHomeBackend(backend) },
                            label = { Text(HomeLabels.sourcePickerLabel(backend)) },
                        )
                    }
                }
                Text(
                    HomeLabels.sourcePickerHelp(state.settings.homeBackend),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (state.settings.homeBackend == HomeBackend.MQTT) {
                    OutlinedTextField(
                        value = mqttUrl,
                        onValueChange = { mqttUrl = it },
                        label = { Text("Servidor na rede (ex. tcp://192.168.1.10:1883)") },
                        supportingText = { Text("Mosquitto + Zigbee2MQTT — utilizadores avançados") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = { viewModel.setMqttBroker(mqttUrl) }) { Text("Guardar servidor Zigbee") }
                }
                if (state.settings.homeBackend == HomeBackend.GOOGLE_HOME) {
                    GoogleHomeConnectSection()
                }
                if (state.settings.homeBackend == HomeBackend.HOME_ASSISTANT ||
                    state.settings.homeBackend == HomeBackend.DEMO
                ) {
                    OutlinedTextField(
                        value = haUrl,
                        onValueChange = { haUrl = it },
                        label = { Text("Endereço do Home Assistant") },
                        supportingText = { Text("Ex.: http://192.168.1.10:8123 (rede de casa)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = haToken,
                        onValueChange = { haToken = it },
                        label = { Text("Código de acesso") },
                        supportingText = { Text("Criado no Home Assistant → Perfil → tokens de longa duração") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SettingSwitch(
                        label = "Permitir ligação HTTP na rede de casa",
                        checked = state.settings.allowHaCleartext,
                        onChange = { viewModel.setHaConfig(haUrl, haToken, it) },
                    )
                    Button(onClick = { viewModel.setHaConfig(haUrl, haToken, state.settings.allowHaCleartext) }) {
                        Text("Guardar ligação à casa")
                    }
                }
            }
            item {
                Text("O que mostrar na aba Casa", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Esconde tipos que não tens (ex. estores). Só afecta a lista, não o Home Assistant.",
                    style = MaterialTheme.typography.bodySmall,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    homeFilterableTypes.forEach { type ->
                        val hidden = state.settings.hiddenHomeDeviceTypes.contains(type)
                        FilterChip(
                            selected = !hidden,
                            onClick = { viewModel.toggleHomeDeviceTypeVisible(type, hidden) },
                            label = { Text(deviceTypeLabelPt(type)) },
                        )
                    }
                }
            }
            item {
                Text("Permissões", style = MaterialTheme.typography.titleMedium)
                val calGranted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                        PackageManager.PERMISSION_GRANTED
                Text("Calendário: ${if (calGranted) "Concedido" else "Não concedido"}")
                Text(
                    "Multimédia (notificações): ${if (state.notificationAccessGranted) "Ativo" else "Inativo"}",
                )
                if (!state.notificationAccessGranted) {
                    Text(
                        "«Restricted setting»? Menu ⋮ na ficha da app → Permitir definições restringidas.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Button(onClick = { AppSettingsIntents.openAppDetails(context) }) {
                    Text("Informações da app (restringidas)")
                }
                Button(onClick = { AppSettingsIntents.openNotificationListenerSettings(context) }) {
                    Text("Acesso a notificações (multimédia)")
                }
            }
        }
    }
}

@Composable
private fun NestOnboardingBanner(onFinish: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Configuração inicial", style = MaterialTheme.typography.titleMedium)
        Text("Preenche o endereço e o código do Home Assistant se quiseres a casa real.")
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
            Text("Concluir e abrir o painel")
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CityRow(city: GeocodingResult, onSelect: (GeocodingResult) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onSelect(city) }.padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(city.name)
        Text(listOfNotNull(city.admin1, city.country).joinToString(", "))
    }
}