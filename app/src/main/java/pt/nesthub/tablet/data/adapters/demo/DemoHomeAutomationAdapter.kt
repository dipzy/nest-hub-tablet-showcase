package pt.nesthub.tablet.data.adapters.demo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pt.nesthub.tablet.domain.model.DeviceType
import pt.nesthub.tablet.domain.model.HomeConnectionState
import pt.nesthub.tablet.domain.model.LightColor
import pt.nesthub.tablet.domain.model.SmartDevice
import pt.nesthub.tablet.domain.ports.HomeAutomationPort

class DemoHomeAutomationAdapter : HomeAutomationPort {
    private val _devices = MutableStateFlow(demoDevicesList())
    override val devices: StateFlow<List<SmartDevice>> = _devices.asStateFlow()
    private val _connection = MutableStateFlow(HomeConnectionState.CONNECTED)
    override val connection: StateFlow<HomeConnectionState> = _connection.asStateFlow()
    private val _status = MutableStateFlow<String?>("Dispositivos de exemplo. Definições → Fonte da casa → Casa real.")
    override val statusMessage: StateFlow<String?> = _status.asStateFlow()

    override suspend fun start() {
        _connection.value = HomeConnectionState.CONNECTED
    }

    override suspend fun stop() {
        _connection.value = HomeConnectionState.DISCONNECTED
    }

    override suspend fun refresh() {}

    override suspend fun setPower(entityId: String, on: Boolean) {
        _devices.value = _devices.value.map { if (it.id == entityId) it.copy(isOn = on) else it }
    }

    override suspend fun setBrightness(entityId: String, brightness: Int) {
        _devices.value =
            _devices.value.map {
                if (it.id == entityId) it.copy(brightness = brightness.coerceIn(0, 100), isOn = brightness > 0) else it
            }
    }

    override suspend fun setColor(entityId: String, color: LightColor) {
        _devices.value =
            _devices.value.map {
                if (it.id == entityId && it.supportsColor) it.copy(color = color, isOn = true) else it
            }
    }

    override suspend fun setTargetTemp(entityId: String, tempC: Float) {
        _devices.value = _devices.value.map { if (it.id == entityId) it.copy(targetTempC = tempC) else it }
    }

    override suspend fun setCoverPosition(entityId: String, position: Int) {
        _devices.value =
            _devices.value.map {
                if (it.id == entityId) {
                    val p = position.coerceIn(0, 100)
                    it.copy(coverPosition = p, isOn = p > 0)
                } else {
                    it
                }
            }
    }

    override suspend fun openCover(entityId: String) = setCoverPosition(entityId, 100)
    override suspend fun closeCover(entityId: String) = setCoverPosition(entityId, 0)

    override suspend fun activateScene(sceneId: String) {
        pt.nesthub.tablet.domain.scene.BuiltInScenes.actionsFor(sceneId).forEach { action ->
            action.powerOn?.let { setPower(action.deviceId, it) }
            action.brightness?.let { setBrightness(action.deviceId, it) }
            action.targetTempC?.let { setTargetTemp(action.deviceId, it) }
            action.coverPosition?.let { setCoverPosition(action.deviceId, it) }
        }
    }

    fun demoDevices() = demoDevicesList()

    companion object {
        fun demoDevicesList(): List<SmartDevice> =
            listOf(
                SmartDevice("light_sala", "Sala", "Candeeiro da sala", DeviceType.LIGHT, true, 70, null),
                SmartDevice(
                    "led_tv", "Sala", "LEDs da TV", DeviceType.LIGHT, false, 80, null,
                    color = LightColor(230, 100), supportsColor = true,
                ),
                SmartDevice("outlet_tv", "Sala", "Tomada da TV", DeviceType.OUTLET, true, null, null),
                SmartDevice("thermo_sala", "Sala", "Termóstato", DeviceType.THERMOSTAT, true, null, 21f),
                SmartDevice("light_quarto", "Quarto", "Luz do teto", DeviceType.LIGHT, false, 40, null),
                SmartDevice(
                    "led_quarto", "Quarto", "Fita LED da cama", DeviceType.LIGHT, true, 60, null,
                    color = LightColor(275, 100), supportsColor = true,
                ),
                SmartDevice("outlet_quarto", "Quarto", "Tomada da secretária", DeviceType.OUTLET, false, null, null),
            )
    }
}