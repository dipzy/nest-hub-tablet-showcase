package pt.nesthub.tablet.ui.dashboard.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.font.FontWeight
import pt.nesthub.tablet.ui.dashboard.tabs.home.DeviceTile
import pt.nesthub.tablet.ui.dashboard.tabs.home.HomeTileLogic
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import pt.nesthub.tablet.domain.model.DeviceType
import androidx.compose.ui.platform.LocalContext
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.model.UserSettings
import pt.nesthub.tablet.presentation.home.HomeUiState
import pt.nesthub.tablet.presentation.home.HomeViewModel
import pt.nesthub.tablet.ui.HubViewModel
import pt.nesthub.tablet.ui.components.NestCard
import pt.nesthub.tablet.ui.copy.HomeLabels

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeTab(
    homeState: HomeUiState,
    settings: UserSettings,
    homeViewModel: HomeViewModel,
    hubViewModel: HubViewModel,
) {
    val devices =
        homeState.devices
            .filter { it.type != DeviceType.SCENE }
            .filter { it.type !in settings.hiddenHomeDeviceTypes }
    val isDemo = homeState.activeBackend == HomeBackend.DEMO
    val rooms = HomeTileLogic.rooms(devices)
    var chosenRoom by rememberSaveable { mutableStateOf<String?>(null) }
    // Se a divisão escolhida deixou de existir, volta a «Todas».
    val selectedRoom = chosenRoom?.takeIf { it in rooms }
    val visible = HomeTileLogic.inRoom(devices, selectedRoom)
    val grouped = visible.groupBy { it.room }
    val toSwitchOff = HomeTileLogic.onesToSwitchOff(visible)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            HomeHeader(
                homeState = homeState,
                summary = HomeTileLogic.summary(visible),
                isDemo = isDemo,
                canSwitchOff = toSwitchOff.isNotEmpty(),
                onSwitchOff = {
                    toSwitchOff.forEach { homeViewModel.setPower(it.id, false) }
                    hubViewModel.onUserInteraction()
                },
                onRefresh = { homeViewModel.refresh() },
            )
        }
        if (rooms.size > 1) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RoomChip("Todas", selectedRoom == null) { chosenRoom = null }
                    rooms.forEach { room -> RoomChip(room, selectedRoom == room) { chosenRoom = room } }
                }
            }
        }
        if (homeState.scenes.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(if (isDemo) "Cenas de exemplo" else "As tuas cenas")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        homeState.scenes.forEach { scene ->
                            FilledTonalButton(
                                onClick = {
                                    homeViewModel.activateScene(scene.id)
                                    hubViewModel.onUserInteraction()
                                },
                                modifier = Modifier.height(56.dp),
                            ) { Text(scene.titlePt, style = MaterialTheme.typography.titleSmall) }
                        }
                    }
                }
            }
        }
        if (devices.isEmpty()) {
            item {
                NestCard(title = "Sem dispositivos", modifier = Modifier.fillMaxWidth()) {
                    Text(HomeLabels.emptyDevicesMessage(homeState.activeBackend))
                    if (!isDemo) {
                        OutlinedButton(onClick = { hubViewModel.openSettings() }) {
                            Text("Abrir definições da casa")
                        }
                    }
                }
            }
        }
        items(grouped.keys.sorted()) { room ->
            val roomDevices = grouped[room].orEmpty()
            val tiles = roomDevices.filter(HomeTileLogic::isToggleable)
            val others = roomDevices.filterNot(HomeTileLogic::isToggleable)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(room)
                if (tiles.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        tiles.forEach { device ->
                            DeviceTile(
                                device = device,
                                onToggle = { on ->
                                    homeViewModel.setPower(device.id, on)
                                    hubViewModel.onUserInteraction()
                                },
                                onBrightness = { value ->
                                    homeViewModel.setBrightness(device.id, value)
                                    hubViewModel.onUserInteraction()
                                },
                                onColor = { color ->
                                    homeViewModel.setColor(device.id, color)
                                    hubViewModel.onUserInteraction()
                                },
                            )
                        }
                    }
                }
                if (others.isNotEmpty()) {
                    NestCard(title = "Outros dispositivos", modifier = Modifier.fillMaxWidth()) {
                        others.forEach { device -> DeviceControl(device, settings, homeViewModel, hubViewModel) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    homeState: HomeUiState,
    summary: String,
    isDemo: Boolean,
    canSwitchOff: Boolean,
    onSwitchOff: () -> Unit,
    onRefresh: () -> Unit,
) {
    NestCard(title = HomeLabels.sourceTitle(homeState.activeBackend), modifier = Modifier.fillMaxWidth()) {
        Text(summary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Text(HomeLabels.connectionLine(homeState.connection), style = MaterialTheme.typography.labelLarge)
        homeState.statusMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (isDemo) {
            Text(
                "Isto são exemplos, não a tua casa. Definições → Fonte da casa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (canSwitchOff) {
                Button(onClick = onSwitchOff, modifier = Modifier.height(48.dp)) { Text("Apagar tudo") }
            }
            if (!isDemo) {
                OutlinedButton(onClick = onRefresh, modifier = Modifier.height(48.dp)) { Text("Atualizar") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.titleSmall) },
        modifier = Modifier.height(44.dp),
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun DeviceControl(
    device: SmartDevice,
    settings: UserSettings,
    homeViewModel: HomeViewModel,
    hubViewModel: HubViewModel,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (device.type) {
            DeviceType.THERMOSTAT -> ThermostatRow(device, homeViewModel, hubViewModel)
            DeviceType.COVER -> CoverRow(device, homeViewModel, hubViewModel)
            DeviceType.CAMERA -> CameraRow(device, settings.haAccessToken)
            DeviceType.LIGHT, DeviceType.OUTLET, DeviceType.SCENE -> {}
        }
    }
}

@Composable
private fun ThermostatRow(device: SmartDevice, homeViewModel: HomeViewModel, hubViewModel: HubViewModel) {
    var temp by remember(device.id, device.targetTempC) {
        mutableFloatStateOf(device.targetTempC ?: 20f)
    }
    Text(device.name, style = MaterialTheme.typography.titleMedium)
    Slider(
        value = temp,
        onValueChange = {
            temp = it
            homeViewModel.setTemp(device.id, it)
            hubViewModel.onUserInteraction()
        },
        valueRange = 16f..28f,
    )
    Text("Alvo ${temp.toInt()}°C")
}

@Composable
private fun CoverRow(device: SmartDevice, homeViewModel: HomeViewModel, hubViewModel: HubViewModel) {
    var pos by remember(device.id, device.coverPosition) {
        mutableFloatStateOf((device.coverPosition ?: 0).toFloat())
    }
    Text(device.name, style = MaterialTheme.typography.titleMedium)
    Slider(
        value = pos,
        onValueChange = {
            pos = it
            homeViewModel.setCoverPosition(device.id, it.toInt())
            hubViewModel.onUserInteraction()
        },
        valueRange = 0f..100f,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { homeViewModel.closeCover(device.id) }) { Text("Fechar") }
        OutlinedButton(onClick = { homeViewModel.openCover(device.id) }) { Text("Abrir") }
    }
}

@Composable
private fun CameraRow(device: SmartDevice, haToken: String) {
    Text(device.name, style = MaterialTheme.typography.titleMedium)
    var refreshTick by remember(device.id) { mutableLongStateOf(0L) }
    LaunchedEffect(device.id) {
        while (true) {
            delay(30_000)
            refreshTick++
        }
    }
    val url = device.cameraSnapshotPath
    if (url != null && haToken.isNotBlank()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth().height(160.dp),
        ) {
            AsyncImage(
                model =
                    coil.request.ImageRequest.Builder(LocalContext.current)
                        .data("$url?tick=$refreshTick")
                        .addHeader("Authorization", "Bearer $haToken")
                        .crossfade(true)
                        .build(),
                contentDescription = device.name,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Crop,
            )
        }
    } else {
        AssistChip(onClick = {}, label = { Text("Snapshot indisponível") })
    }
}
