package pt.nesthub.tablet.data.adapters.googlehome

import android.content.Context
import android.util.Log
import androidx.activity.ComponentActivity
import com.google.home.FactoryRegistry
import com.google.home.Home
import com.google.home.HomeClient
import com.google.home.HomeConfig
import com.google.home.HomeDevice
import com.google.home.PermissionsResultStatus
import com.google.home.PermissionsState
import com.google.home.Room
import com.google.home.matter.standard.ColorControl
import com.google.home.matter.standard.ColorControlTrait
import com.google.home.matter.standard.ColorTemperatureLightDevice
import com.google.home.matter.standard.DimmableLightDevice
import com.google.home.matter.standard.ExtendedColorLightDevice
import com.google.home.matter.standard.LevelControl
import com.google.home.matter.standard.LevelControlTrait
import com.google.home.matter.standard.OnOff
import com.google.home.matter.standard.OnOffLightDevice
import com.google.home.matter.standard.OnOffPluginUnitDevice
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort

/**
 * Google Home através das Home APIs para Android (`play-services-home`).
 *
 * Não precisa de servidor: a app fala diretamente com a casa Google Home da conta que o
 * utilizador autorizar. Mostra luzes (incluindo fitas LED) e tomadas: ligar/desligar e brilho.
 *
 * Requisitos (ver docs/GOOGLE_HOME.md): projeto no Google Cloud com ecrã de consentimento OAuth,
 * o utilizador como «test user» e um cliente OAuth Android com o package e o SHA-1 da chave que
 * assina o APK.
 */
class GoogleHomeAutomationAdapter(private val appContext: Context) : HomeAutomationPort {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val registry =
        FactoryRegistry(
            types =
                listOf(
                    OnOffLightDevice,
                    DimmableLightDevice,
                    ColorTemperatureLightDevice,
                    ExtendedColorLightDevice,
                    OnOffPluginUnitDevice,
                ),
            traits = listOf(OnOff, LevelControl, ColorControl),
        )

    /** Uma só instância por processo, como pede a documentação da Google. */
    private val client: HomeClient by lazy {
        Home.getClient(appContext, HomeConfig(coroutineContext = Dispatchers.IO, factoryRegistry = registry))
    }

    private val _devices = MutableStateFlow<List<SmartDevice>>(emptyList())
    override val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()
    private val _connection = MutableStateFlow(HomeConnectionState.DISCONNECTED)
    override val connection: StateFlow<HomeConnectionState> = _connection.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    override val statusMessage: StateFlow<String?> = _status.asStateFlow()

    private var watchJob: Job? = null
    private val deviceJobs = ConcurrentHashMap<String, Job>()
    private val snapshot = ConcurrentHashMap<String, SmartDevice>()
    private val onOffTraits = ConcurrentHashMap<String, OnOff>()
    private val levelTraits = ConcurrentHashMap<String, LevelControl>()
    private val colorTraits = ConcurrentHashMap<String, ColorControl>()

    /** Tem de ser chamado no `onCreate` da Activity, antes de ela arrancar. */
    fun registerActivity(activity: ComponentActivity) {
        runCatching { client.registerActivityResultCallerForPermissions(activity) }
            .onFailure { Log.w(TAG, "Não foi possível registar o pedido de autorização", it) }
    }

    /** Abre o ecrã da Google para escolher a conta e a casa. Devolve uma frase para mostrar. */
    suspend fun requestAccess(): String =
        try {
            // Como a app de exemplo Google: ecrã de escolha de conta/casa (sem ConsentScreenOptions inválido).
            val result = client.requestPermissions(forceLaunch = true)
            when (result.status) {
                PermissionsResultStatus.SUCCESS -> "Google Home ligada."
                PermissionsResultStatus.CANCELLED -> "Ligação cancelada."
                else -> "Não foi possível ligar: ${result.errorMessage ?: "erro desconhecido"}"
            }
        } catch (e: Exception) {
            Log.w(TAG, "requestPermissions falhou", e)
            "Não foi possível abrir a autorização da Google: ${e.message}"
        }

    override suspend fun start() {
        watchJob?.cancel()
        _connection.value = HomeConnectionState.CONNECTING
        _status.value = null
        watchJob =
            scope.launch {
                try {
                    client.hasPermissions().collectLatest { state ->
                        when (state) {
                            PermissionsState.GRANTED -> watchHome()
                            PermissionsState.PERMISSIONS_STATE_UNINITIALIZED -> Unit
                            else -> {
                                clearDevices()
                                _connection.value = HomeConnectionState.REQUIRES_SETUP
                                _status.value = "Falta autorizar: Definições → Google Home → Ligar à Google Home."
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Erro na ligação à Google Home", e)
                    _connection.value = HomeConnectionState.ERROR
                    _status.value = "Erro na Google Home: ${e.message}"
                }
            }
    }

    override suspend fun stop() {
        watchJob?.cancel()
        watchJob = null
        clearDevices()
        _connection.value = HomeConnectionState.DISCONNECTED
    }

    override suspend fun refresh() {
        start()
    }

    private suspend fun watchHome() {
        val structure = client.structures().list().firstOrNull()
        if (structure == null) {
            clearDevices()
            _connection.value = HomeConnectionState.REQUIRES_SETUP
            _status.value = "A autorização não inclui nenhuma casa. Volta a ligar e escolhe a tua casa."
            return
        }
        _connection.value = HomeConnectionState.CONNECTED
        _status.value = "Casa: ${structure.name}"
        combine(structure.rooms(), structure.devices()) { rooms, devices -> rooms to devices }
            .collect { (rooms, devices) -> sync(rooms, devices) }
    }

    private suspend fun sync(rooms: Set<Room>, devices: Set<HomeDevice>) {
        val roomNames = rooms.associate { it.id to it.name }
        val seen = mutableSetOf<String>()
        for (device in devices) {
            val isPlug = device.has(OnOffPluginUnitDevice)
            val isLight =
                device.has(OnOffLightDevice) ||
                    device.has(DimmableLightDevice) ||
                    device.has(ColorTemperatureLightDevice) ||
                    device.has(ExtendedColorLightDevice)
            val type = GoogleHomeMapping.deviceType(isPlug, isLight) ?: continue
            val id = device.id.id
            seen += id
            val room = GoogleHomeMapping.roomName(device.roomId?.let { roomNames[it] })
            val previous = snapshot[id]
            snapshot[id] =
                SmartDevice(
                    id = id,
                    room = room,
                    name = device.name,
                    type = type,
                    isOn = previous?.isOn ?: false,
                    brightness = previous?.brightness,
                    targetTempC = null,
                    color = previous?.color,
                    supportsColor = previous?.supportsColor ?: false,
                )
            if (deviceJobs[id] == null) deviceJobs[id] = scope.launch { watchDevice(id, device) }
        }
        (snapshot.keys - seen).forEach { gone ->
            snapshot.remove(gone)
            onOffTraits.remove(gone)
            levelTraits.remove(gone)
            colorTraits.remove(gone)
            deviceJobs.remove(gone)?.cancel()
        }
        publish()
    }

    /** Segue o estado (ligado e brilho) de um dispositivo; cada alteração na casa chega aqui. */
    private suspend fun watchDevice(id: String, device: HomeDevice) {
        try {
            device.types().collect { types ->
                val traits = types.flatMap { it.traits() }
                val onOff = traits.filterIsInstance<OnOff>().firstOrNull()
                val level = traits.filterIsInstance<LevelControl>().firstOrNull()
                val color = traits.filterIsInstance<ColorControl>().firstOrNull()
                if (onOff != null) onOffTraits[id] = onOff else onOffTraits.remove(id)
                if (level != null) levelTraits[id] = level else levelTraits.remove(id)
                // Só conta como luz de cor se aceitar tonalidade/saturação (não só branco quente/frio).
                val hasHueSaturation = color != null && color.colorCapabilities?.hueSaturation != false
                if (hasHueSaturation && color != null) colorTraits[id] = color else colorTraits.remove(id)
                snapshot[id]?.let { current ->
                    snapshot[id] =
                        current.copy(
                            isOn = onOff?.onOff == true,
                            brightness = GoogleHomeMapping.levelToPercent(level?.currentLevel?.toInt()),
                            supportsColor = hasHueSaturation,
                            color =
                                if (hasHueSaturation) {
                                    GoogleHomeMapping.colorOf(color?.currentHue?.toInt(), color?.currentSaturation?.toInt())
                                        ?: current.color
                                } else {
                                    null
                                },
                        )
                }
                publish()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Deixei de seguir o dispositivo $id", e)
        }
    }

    override suspend fun setPower(entityId: String, on: Boolean) {
        val trait = onOffTraits[entityId] ?: return report("Este dispositivo não se deixa ligar nem desligar.")
        updateLocal(entityId) { it.copy(isOn = on) }
        runCommand { if (on) trait.on() else trait.off() }
    }

    override suspend fun setBrightness(entityId: String, brightness: Int) {
        val trait = levelTraits[entityId] ?: return report("Este dispositivo não tem brilho regulável.")
        updateLocal(entityId) { it.copy(isOn = true, brightness = brightness.coerceIn(1, 100)) }
        runCommand {
            trait.moveToLevelWithOnOff(
                level = GoogleHomeMapping.percentToLevel(brightness).toUByte(),
                transitionTime = null,
                optionsMask = LevelControlTrait.OptionsBitmap(),
                optionsOverride = LevelControlTrait.OptionsBitmap(),
            )
        }
    }

    override suspend fun setColor(entityId: String, color: LightColor) {
        val trait = colorTraits[entityId] ?: return report("Esta luz não muda de cor.")
        val wasOff = snapshot[entityId]?.isOn == false
        updateLocal(entityId) { it.copy(isOn = true, color = color) }
        runCommand {
            if (wasOff) onOffTraits[entityId]?.on()
            trait.moveToHueAndSaturation(
                GoogleHomeMapping.hueToMatter(color.hue).toUByte(),
                GoogleHomeMapping.saturationToMatter(color.saturation).toUByte(),
                COLOR_TRANSITION.toUShort(),
                ColorControlTrait.OptionsBitmap(),
                ColorControlTrait.OptionsBitmap(),
            )
        }
    }

    override suspend fun setTargetTemp(entityId: String, tempC: Float) = report(UNSUPPORTED)
    override suspend fun setCoverPosition(entityId: String, position: Int) = report(UNSUPPORTED)
    override suspend fun openCover(entityId: String) = report(UNSUPPORTED)
    override suspend fun closeCover(entityId: String) = report(UNSUPPORTED)
    override suspend fun activateScene(sceneId: String) = report(UNSUPPORTED)

    private suspend fun runCommand(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.w(TAG, "Comando falhou", e)
            report("O dispositivo não respondeu: ${e.message}")
        }
    }

    private fun updateLocal(id: String, change: (SmartDevice) -> SmartDevice) {
        snapshot[id]?.let { snapshot[id] = change(it) }
        publish()
    }

    private fun report(message: String) {
        _status.value = message
    }

    private fun publish() {
        _devices.value = snapshot.values.sortedWith(compareBy({ it.room }, { it.name }))
    }

    private fun clearDevices() {
        deviceJobs.values.forEach { it.cancel() }
        deviceJobs.clear()
        snapshot.clear()
        onOffTraits.clear()
        levelTraits.clear()
        colorTraits.clear()
        _devices.value = emptyList()
    }

    private companion object {
        const val TAG = "GoogleHome"
        /** Transição da cor em décimas de segundo (0,4 s). */
        const val COLOR_TRANSITION = 4
        const val UNSUPPORTED = "Por agora a Google Home só controla luzes e tomadas nesta app."
    }
}
