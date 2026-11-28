package pt.nesthub.tablet.data.smarthome

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import pt.nesthub.tablet.data.adapters.demo.DemoHomeAutomationAdapter
import pt.nesthub.tablet.data.adapters.googlehome.GoogleHomeAutomationAdapter
import pt.nesthub.tablet.data.adapters.homeassistant.HomeAssistantAdapter
import pt.nesthub.tablet.data.adapters.mqtt.MqttHomeAutomationAdapter
import pt.nesthub.tablet.data.settings.SettingsRepository
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.HomeBackend
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.HomeScene
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort
import pt.nesthub.tablet.domain.scene.BuiltInScenes
import pt.nesthub.tablet.domain.scene.SceneExecutor

interface SmartHomeRepository {
    val devices: Flow<List<SmartDevice>>
    val connection: StateFlow<HomeConnectionState>
    val statusMessage: StateFlow<String?>
    val scenes: Flow<List<HomeScene>>
    val activeBackend: StateFlow<HomeBackend>
    suspend fun refresh()
    suspend fun setPower(id: String, on: Boolean)
    suspend fun setBrightness(id: String, brightness: Int)
    suspend fun setColor(id: String, color: LightColor)
    suspend fun setTargetTemp(id: String, tempC: Float)
    suspend fun setCoverPosition(id: String, position: Int)
    suspend fun openCover(id: String)
    suspend fun closeCover(id: String)
    suspend fun activateScene(sceneId: String)
}

class RoutedSmartHomeRepository(
    private val settingsRepository: SettingsRepository,
    private val demo: DemoHomeAutomationAdapter,
    private val homeAssistant: HomeAssistantAdapter,
    private val googleHome: GoogleHomeAutomationAdapter,
    private val mqtt: MqttHomeAutomationAdapter,
) : SmartHomeRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var active: HomeAutomationPort = demo
    private var bindJob: Job? = null
    private var currentBackend: HomeBackend = HomeBackend.DEMO

    private val _devices = MutableStateFlow(demo.devices.value)
    override val devices: Flow<List<SmartDevice>> = _devices
    private val _scenes = MutableStateFlow<List<HomeScene>>(BuiltInScenes.all)
    override val scenes: Flow<List<HomeScene>> = _scenes
    private val _activeBackend = MutableStateFlow(HomeBackend.DEMO)
    override val activeBackend: StateFlow<HomeBackend> = _activeBackend.asStateFlow()

    private val _connection = MutableStateFlow(HomeConnectionState.DISCONNECTED)
    override val connection: StateFlow<HomeConnectionState> = _connection.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    override val statusMessage: StateFlow<String?> = _status.asStateFlow()

    init {
        scope.launch {
            settingsRepository.settings
                .map {
                    BackendConfig(
                        it.homeBackend,
                        it.haBaseUrl,
                        it.haAccessToken,
                        it.mqttBrokerUrl,
                    )
                }
                .distinctUntilChanged()
                .collect { cfg -> applyBackend(cfg) }
        }
    }

    private data class BackendConfig(
        val backend: HomeBackend,
        val haUrl: String,
        val haToken: String,
        val mqttUrl: String,
    )

    private suspend fun applyBackend(cfg: BackendConfig) {
        if (active is HomeAssistantAdapter) {
            homeAssistant.clearCacheAndDevices()
        }
        active.stop()
        currentBackend = cfg.backend
        _activeBackend.value = cfg.backend
        active =
            when (cfg.backend) {
                HomeBackend.DEMO -> demo
                HomeBackend.HOME_ASSISTANT -> {
                    homeAssistant.configure(cfg.haUrl, cfg.haToken)
                    homeAssistant
                }
                HomeBackend.GOOGLE_HOME -> googleHome
                HomeBackend.MQTT -> {
                    mqtt.configure(cfg.mqttUrl)
                    mqtt
                }
            }
        active.start()
        bindJob?.cancel()
        bindJob =
            scope.launch {
                launch {
                    active.devices.collect { list ->
                        _devices.value = list
                        _scenes.value = scenesFor(list, currentBackend)
                    }
                }
                launch { active.connection.collect { _connection.value = it } }
                launch { active.statusMessage.collect { _status.value = it } }
            }
        if (currentBackend == HomeBackend.DEMO) {
            _scenes.value = BuiltInScenes.all
        }
    }

    private fun scenesFor(devices: List<SmartDevice>, backend: HomeBackend): List<HomeScene> =
        when (backend) {
            HomeBackend.DEMO -> BuiltInScenes.all
            else ->
                devices
                    .filter { it.type == DeviceType.SCENE }
                    .map { HomeScene(it.id, it.name, "ha") }
        }

    override suspend fun refresh() {
        active.refresh()
    }

    override suspend fun setPower(id: String, on: Boolean) = active.setPower(id, on)
  override suspend fun setBrightness(id: String, brightness: Int) = active.setBrightness(id, brightness)
  override suspend fun setColor(id: String, color: LightColor) = active.setColor(id, color)
  override suspend fun setTargetTemp(id: String, tempC: Float) = active.setTargetTemp(id, tempC)
  override suspend fun setCoverPosition(id: String, position: Int) = active.setCoverPosition(id, position)
  override suspend fun openCover(id: String) = active.openCover(id)
  override suspend fun closeCover(id: String) = active.closeCover(id)
  override suspend fun activateScene(sceneId: String) = SceneExecutor(active).run(sceneId)
}